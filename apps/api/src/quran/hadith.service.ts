import { randomUUID } from 'node:crypto';
import { Injectable, Logger, type OnModuleInit } from '@nestjs/common';
import { Prisma } from '../generated/prisma/client.js';
import { assertStaffPermission } from '../access/assert-staff.js';
import { ApiError } from '../common/api-error.js';
import { PrismaService } from '../prisma/prisma.service.js';
import {
  editorialPatch,
  hadithDetail,
  hadithListItem,
  hadithListWhere,
  hadithPage,
  type HadithDetailSource,
  type HadithEditorialInput,
  type HadithListFilters,
} from './hadith-admin.js';
import {
  HadithSyncBusyError,
  PrismaHadithJobStore,
  enqueueHadithSync,
  runHadithSyncJob,
  safeJobMessage,
  summaryOf,
  type HadithJobView,
} from './hadith-sync-job.js';
import { QuranConfigError, QuranFoundationClient, QuranFoundationError } from './quran-foundation.client.js';
import { manualTurkishMeta } from './hadith-translation.js';
import {
  HADITH_PROVIDER,
  HADITH_TRANSLATION_SOURCE,
  HadithSyncError,
  contentProviderUpdate,
  metaProviderUpdate,
  syncOneHadith,
  type HadithRecord,
  type HadithStore,
  type HadithSyncStats,
  type HadithWrite,
} from './hadith-sync.js';

const uuidPattern = /^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;

@Injectable()
export class HadithService implements OnModuleInit {
  private readonly logger = new Logger(HadithService.name);
  private readonly jobs: PrismaHadithJobStore;
  private running = false;

  constructor(private readonly prisma: PrismaService) {
    this.jobs = new PrismaHadithJobStore(prisma);
  }

  onModuleInit(): void {
    void this.recover();
  }

  private async recover(): Promise<void> {
    try {
      await this.jobs.failStale(new Date());
      const active = await this.jobs.findActive();
      if (active?.status === 'QUEUED') {
        this.execute(active.id);
      }
    } catch {
      this.logger.error('Hadith sync recovery skipped');
    }
  }

  private execute(jobId: string): void {
    if (this.running) {
      return;
    }
    this.running = true;
    void this.finish(jobId).finally(() => {
      this.running = false;
    });
  }

  private async finish(jobId: string): Promise<void> {
    const job = await this.jobs.read(jobId);
    const actorId = job?.createdBy ?? '';
    try {
      const client = QuranFoundationClient.fromEnv(process.env, fetchTransport);
      const language = process.env.QF_TRANSLATION_LANGUAGE?.trim() || 'tr';
      await runHadithSyncJob({
        jobs: this.jobs,
        jobId,
        store: new PrismaHadithStore(this.prisma, actorId),
        client,
        language,
        log: (line) => this.logger.log(line),
      });
      const done = await this.jobs.read(jobId);
      if (actorId && done?.status === 'COMPLETED') {
        await this.audit(actorId, 'quran.hadith_sync', {
          created: done.inserted,
          updated: done.updated,
          unchanged: done.unchanged,
          failed: done.failed,
          ayahs: done.total,
          processed: done.processed,
          lastError: done.lastError,
          errorSummary: done.errorSummary,
          arabicSuccess: done.arabicSuccess ?? 0,
          translationSuccess: done.translationSuccess ?? 0,
          translationMissing: done.translationMissing ?? 0,
        });
      }
    } catch (error) {
      const message = safeJobMessage(error);
      const current = await this.jobs.read(jobId).catch(() => null);
      if (current?.status !== 'COMPLETED') {
        await this.jobs.save(jobId, { status: 'FAILED', finishedAt: new Date(), lastError: message }).catch(() => undefined);
        if (actorId) {
          await this.audit(actorId, 'quran.hadith_sync_failed', null).catch(() => undefined);
        }
      }
      this.logger.error(`Hadith sync failed ${message}`);
    }
  }

  async list(actorId: string, page?: number, limit?: number, query = '', filters?: HadithListFilters) {
    await assertStaffPermission(this.prisma, actorId, 'content.view');
    const window = hadithPage(page, limit);
    const where = hadithListWhere(query, filters);
    const [rows, total] = await Promise.all([
      this.prisma.content.findMany({
        where,
        include: hadithInclude,
        orderBy: [{ updatedAt: 'desc' }, { id: 'asc' }],
        skip: window.skip,
        take: window.take,
      }),
      this.prisma.content.count({ where }),
    ]);
    return {
      items: rows.map((row) => hadithListItem(toDetailSource(row))),
      page: window.page,
      limit: window.limit,
      total,
    };
  }

  async read(actorId: string, id: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.view');
    return hadithDetail(toDetailSource(await this.row(id)));
  }

  async saveEditorial(actorId: string, id: string, input: HadithEditorialInput) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    await this.row(id);
    let patch: ReturnType<typeof editorialPatch>;
    try {
      patch = editorialPatch(input);
    } catch (error) {
      throw new ApiError(400, 'validation_error', error instanceof Error ? error.message : 'Hafta aralığı geçersiz.');
    }
    if (patch.themeId) {
      const theme = await this.prisma.spiritTheme.findUnique({ where: { id: patch.themeId }, select: { id: true } });
      if (!theme) {
        throw new ApiError(400, 'validation_error', 'Tema yok.');
      }
    }
    await this.prisma.spiritMeta.update({ where: { contentId: id }, data: patch });
    const turkish = input.turkishText?.trim();
    if (turkish) {
      await this.prisma.content.update({ where: { id }, data: { body: turkish } });
      await this.prisma.spiritMeta.update({
        where: { contentId: id },
        data: {
          textLanguage: 'tr',
          ...manualTurkishMeta({ translator: input.turkishTranslator, source: input.translationSource }),
          translationVersion: { increment: 1 },
        },
      });
    }
    return hadithDetail(toDetailSource(await this.row(id)));
  }

  async verify(actorId: string, id: string, note?: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.approve');
    const row = await this.row(id);
    if (row.sources.length === 0) {
      throw new ApiError(400, 'validation_error', 'Kaynağı olmayan hadis doğrulanamaz.');
    }
    await this.prisma.spiritMeta.update({
      where: { contentId: id },
      data: { verifiedAt: new Date(), verificationNote: note?.trim() || null },
    });
    return hadithDetail(toDetailSource(await this.row(id)));
  }

  async publishAll(actorId: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.publish');
    const published = await this.prisma.content.updateMany({
      where: {
        type: 'hadis',
        status: 'approved',
        sources: { some: {} },
        spiritMeta: { is: { turkishTranslationStatus: 'APPROVED', verifiedAt: { not: null } } },
      },
      data: { status: 'published', publishedAt: new Date() },
    });
    return { published: published.count };
  }

  async setPublication(actorId: string, id: string, published: boolean) {
    await assertStaffPermission(this.prisma, actorId, 'content.publish');
    const row = await this.row(id);
    if (published && row.spiritMeta?.turkishTranslationStatus !== 'APPROVED') {
      throw new ApiError(400, 'validation_error', 'Türkçe çeviri onaylanmadan yayımlanamaz.');
    }
    if (published && !row.spiritMeta?.verifiedAt) {
      throw new ApiError(400, 'validation_error', 'Hadis doğrulanmadan yayımlanamaz.');
    }
    if (published && row.sources.length === 0) {
      throw new ApiError(400, 'validation_error', 'Kaynağı olmayan hadis yayımlanamaz.');
    }
    if (published && row.status !== 'approved') {
      throw new ApiError(400, 'validation_error', 'Hadis yayından önce onaylanmalı.');
    }
    await this.prisma.content.update({
      where: { id },
      data: published
        ? { status: 'published', publishedAt: row.publishedAt ?? new Date() }
        : { status: 'approved', publishedAt: null },
    });
    return hadithDetail(toDetailSource(await this.row(id)));
  }

  async status(actorId: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.view');
    const contentTotal = await this.prisma.content.count({ where: hadithListWhere('') });
    const [job, success] = await Promise.all([
      this.jobs.findLatest().catch(() => null),
      this.jobs.findCompleted().catch(() => null),
    ]);
    return jobStatus(job, success, contentTotal);
  }

  async sync(actorId: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    try {
      return await enqueueHadithSync(this.jobs, actorId, (jobId) => this.execute(jobId));
    } catch (error) {
      if (error instanceof HadithSyncBusyError) {
        throw new ApiError(409, 'sync_already_running', 'Yeni sync zaten çalışıyor.');
      }
      throw error;
    }
  }

  async syncOne(actorId: string, id: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    const current = await this.record(id);
    return this.run(actorId, (client, store, language) => syncOneHadith(client, store, current, language), id);
  }

  private async run(
    actorId: string,
    work: (client: QuranFoundationClient, store: HadithStore, language: string) => Promise<HadithSyncStats>,
    targetId?: string,
  ) {
    try {
      const client = QuranFoundationClient.fromEnv(process.env, fetchTransport);
      const language = process.env.QF_TRANSLATION_LANGUAGE?.trim() || 'tr';
      const stats = await work(client, new PrismaHadithStore(this.prisma, actorId), language);
      await this.audit(actorId, 'quran.hadith_sync', stats, targetId);
      this.logger.log(`Hadis eşitlemesi: ${stats.created} yeni, ${stats.updated} güncellenen, ${stats.failed} hatalı.`);
      return stats;
    } catch (error) {
      await this.audit(actorId, 'quran.hadith_sync_failed', null, targetId);
      if (error instanceof HadithSyncError) {
        throw new ApiError(400, 'validation_error', error.message);
      }
      if (error instanceof QuranConfigError) {
        throw new ApiError(503, 'quran_not_configured', 'Quran Foundation kimliği yapılandırılmadı.');
      }
      if (error instanceof QuranFoundationError) {
        throw new ApiError(502, 'quran_upstream', 'Quran Foundation isteği tamamlanamadı.');
      }
      throw error;
    }
  }

  private async row(id: string) {
    if (!uuidPattern.test(id)) {
      throw new ApiError(404, 'content_not_found', 'Hadis yok.');
    }
    const row = await this.prisma.content.findFirst({
      where: { id, type: 'hadis', spiritMeta: { is: { provider: HADITH_PROVIDER } } },
      include: hadithInclude,
    });
    if (!row) {
      throw new ApiError(404, 'content_not_found', 'Hadis yok.');
    }
    return row;
  }

  private async record(id: string): Promise<HadithRecord> {
    const row = await this.row(id);
    const meta = row.spiritMeta;
    if (!meta?.providerId) {
      throw new ApiError(400, 'validation_error', 'Hadisin kaynak kimliği yok.');
    }
    return {
      id: row.id,
      providerId: meta.providerId,
      collection: meta.collection,
      bookNumber: meta.bookNumber,
      chapterId: meta.chapterId,
      chapterTitle: meta.chapterTitle,
      hadithNumber: meta.hadithNumber,
      name: row.sources[0]?.title ?? null,
      arabicText: meta.arabicText,
      englishText: meta.englishText,
      body: row.body,
      textLanguage: meta.textLanguage,
      chapterNumber: meta.chapterNumber,
      grade: meta.grade,
      gradeDetails: gradeList(meta.gradeDetails),
      title: row.title,
      surahNumber: meta.surahNumber ?? 0,
      ayahNumber: meta.ayahNumber ?? 0,
      sourceTitle: row.sources[0]?.title ?? meta.providerId,
      sourceReference: row.sources[0]?.reference ?? meta.providerId,
      sourceOrganization: row.sources[0]?.organization ?? null,
      status: row.status,
      themeId: meta.themeId,
      weekStart: meta.weekStart,
      weekEnd: meta.weekEnd,
      priority: meta.priority,
      publishedAt: row.publishedAt?.toISOString() ?? null,
      purpose: meta.purpose,
      turkishTranslator: meta.turkishTranslator,
      translationSource: meta.translationSource,
      translationNote: meta.translationNote,
      providerTurkish: meta.textLanguage === 'tr' && meta.translationSource === HADITH_TRANSLATION_SOURCE,
    };
  }

  private async audit(actorId: string, action: string, stats: HadithSyncStats | null, targetId?: string) {
    await this.prisma.auditLog.create({
      data: {
        id: randomUUID(),
        actorId,
        action,
        targetType: 'content',
        targetId: targetId ?? null,
        note: stats ? JSON.stringify(stats) : null,
      },
    });
  }
}

const hadithInclude = {
  sources: true,
  hadithAyahLinks: { orderBy: { createdAt: 'asc' as const }, select: { ayahKey: true, source: true } },
  spiritMeta: { include: { theme: true } },
} as const;

type HadithRow = Prisma.ContentGetPayload<{ include: typeof hadithInclude }>;

function toDetailSource(row: HadithRow): HadithDetailSource {
  const source = row.sources.find((item) => item.sourceType === 'quran-foundation') ?? row.sources[0];
  return {
    id: row.id,
    title: row.title,
    body: row.body,
    status: row.status,
    publishedAt: row.publishedAt,
    updatedAt: row.updatedAt,
    arabicText: row.spiritMeta?.arabicText ?? null,
    englishText: row.spiritMeta?.englishText ?? null,
    textLanguage: row.spiritMeta?.textLanguage ?? null,
    collection: row.spiritMeta?.collection ?? null,
    bookNumber: row.spiritMeta?.bookNumber ?? null,
    chapterId: row.spiritMeta?.chapterId ?? null,
    chapterTitle: row.spiritMeta?.chapterTitle ?? null,
    hadithNumber: row.spiritMeta?.hadithNumber ?? null,
    surahNumber: row.spiritMeta?.surahNumber ?? null,
    ayahNumber: row.spiritMeta?.ayahNumber ?? null,
    surahName: row.spiritMeta?.surahName ?? null,
    themeId: row.spiritMeta?.themeId ?? null,
    theme: row.spiritMeta?.theme?.label ?? null,
    weekStart: row.spiritMeta?.weekStart ?? null,
    weekEnd: row.spiritMeta?.weekEnd ?? null,
    priority: row.spiritMeta?.priority ?? 0,
    provider: row.spiritMeta?.provider ?? null,
    providerId: row.spiritMeta?.providerId ?? null,
    providerSyncedAt: row.spiritMeta?.providerSyncedAt ?? null,
    sourceTitle: source?.title ?? null,
    sourceReference: source?.reference ?? null,
    chapterNumber: row.spiritMeta?.chapterNumber ?? null,
    narrator: row.spiritMeta?.narrator ?? null,
    grade: row.spiritMeta?.grade ?? null,
    turkishTranslator: row.spiritMeta?.turkishTranslator ?? null,
    translationSource: row.spiritMeta?.translationSource ?? null,
    translationSourceLanguage: row.spiritMeta?.translationSourceLanguage ?? null,
    translationTargetLanguage: row.spiritMeta?.translationTargetLanguage ?? null,
    translationNote: row.spiritMeta?.translationNote ?? null,
    turkishTranslationStatus: row.spiritMeta?.turkishTranslationStatus ?? 'NONE',
    turkishTranslatedAt: row.spiritMeta?.turkishTranslatedAt ?? null,
    turkishReviewedAt: row.spiritMeta?.turkishReviewedAt ?? null,
    translationVersion: row.spiritMeta?.translationVersion ?? 0,
    turkishTranslationModel: row.spiritMeta?.turkishTranslationModel ?? null,
    turkishTranslationWarnings: row.spiritMeta?.turkishTranslationWarnings ?? null,
    previousTurkishText: row.spiritMeta?.previousTurkishText ?? null,
    verifiedAt: row.spiritMeta?.verifiedAt ?? null,
    verificationNote: row.spiritMeta?.verificationNote ?? null,
    createdAt: row.spiritMeta?.createdAt,
    ayahLinks: row.hadithAyahLinks.map((link) => ({ ayahKey: link.ayahKey, source: link.source })),
  };
}

class PrismaHadithStore implements HadithStore {
  constructor(
    private readonly prisma: PrismaService,
    private readonly actorId: string,
  ) {}

  async verseKeys(): Promise<string[]> {
    const rows = await this.prisma.quranVerse.findMany({
      select: { verseKey: true },
      orderBy: [{ chapterNumber: 'asc' }, { verseNumber: 'asc' }],
    });
    return rows.map((row) => row.verseKey);
  }

  async find(providerId: string): Promise<HadithRecord | null> {
    const meta = await this.prisma.spiritMeta.findUnique({
      where: { provider_providerId: { provider: HADITH_PROVIDER, providerId } },
      include: { content: { include: { sources: true } } },
    });
    if (!meta) {
      return null;
    }
    const source = meta.content.sources[0];
    return {
      id: meta.contentId,
      providerId,
      collection: meta.collection,
      bookNumber: meta.bookNumber,
      chapterId: meta.chapterId,
      chapterTitle: meta.chapterTitle,
      hadithNumber: meta.hadithNumber,
      name: source?.title ?? null,
      arabicText: meta.arabicText,
      englishText: meta.englishText,
      body: meta.content.body,
      textLanguage: meta.textLanguage,
      chapterNumber: meta.chapterNumber,
      grade: meta.grade,
      gradeDetails: gradeList(meta.gradeDetails),
      title: meta.content.title,
      surahNumber: meta.surahNumber ?? 0,
      ayahNumber: meta.ayahNumber ?? 0,
      sourceTitle: source?.title ?? providerId,
      sourceReference: source?.reference ?? providerId,
      sourceOrganization: source?.organization ?? null,
      status: meta.content.status,
      themeId: meta.themeId,
      weekStart: meta.weekStart,
      weekEnd: meta.weekEnd,
      priority: meta.priority,
      publishedAt: meta.content.publishedAt?.toISOString() ?? null,
      purpose: meta.purpose,
      turkishTranslator: meta.turkishTranslator,
      translationSource: meta.translationSource,
      translationNote: meta.translationNote,
      providerTurkish: meta.textLanguage === 'tr' && meta.translationSource === HADITH_TRANSLATION_SOURCE,
    };
  }

  async create(write: HadithWrite): Promise<HadithRecord> {
    const id = randomUUID();
    await this.prisma.content.create({
      data: {
        id,
        type: 'hadis',
        status: 'draft',
        title: write.title,
        body: write.body,
        authorId: this.actorId,
        sources: {
          create: {
            id: randomUUID(),
            sourceType: 'quran-foundation',
            title: write.sourceTitle,
            reference: write.sourceReference,
            organization: write.sourceOrganization,
          },
        },
        spiritMeta: {
          create: {
            lineageId: id,
            provider: HADITH_PROVIDER,
            providerId: write.providerId,
            surahNumber: write.surahNumber,
            ayahNumber: write.ayahNumber,
            providerSyncedAt: new Date(),
            ...metaProviderUpdate(write),
            ...(write.providerTurkish ? { translationSource: HADITH_TRANSLATION_SOURCE } : {}),
          },
        },
      },
    });
    const created = await this.find(write.providerId);
    if (!created) {
      throw new HadithSyncError('Hadis yazılamadı.');
    }
    return created;
  }

  async updateProvider(id: string, write: HadithWrite): Promise<HadithRecord> {
    await this.prisma.content.update({
      where: { id },
      data: contentProviderUpdate(write),
    });
    await this.prisma.spiritMeta.update({
      where: { contentId: id },
      data: {
        ...metaProviderUpdate(write),
        providerSyncedAt: new Date(),
        ...(write.providerTurkish ? { translationSource: HADITH_TRANSLATION_SOURCE } : {}),
      },
    });
    const source = await this.prisma.contentSource.findFirst({
      where: { contentId: id, sourceType: 'quran-foundation' },
      select: { id: true },
    });
    if (source) {
      await this.prisma.contentSource.update({
        where: { id: source.id },
        data: {
          title: write.sourceTitle,
          reference: write.sourceReference,
          organization: write.sourceOrganization,
        },
      });
    }
    const updated = await this.find(write.providerId);
    if (!updated) {
      throw new HadithSyncError('Hadis güncellenemedi.');
    }
    return updated;
  }

  async link(providerId: string, ayahKey: string): Promise<void> {
    const meta = await this.prisma.spiritMeta.findUnique({
      where: { provider_providerId: { provider: HADITH_PROVIDER, providerId } },
      select: { contentId: true },
    });
    if (!meta) {
      return;
    }
    const verse = await this.prisma.quranVerse.findUnique({ where: { verseKey: ayahKey }, select: { id: true } });
    await this.prisma.hadithAyahLink.upsert({
      where: { contentId_ayahKey: { contentId: meta.contentId, ayahKey } },
      create: {
        id: randomUUID(),
        contentId: meta.contentId,
        ayahKey,
        source: HADITH_PROVIDER,
        sourceRef: ayahKey,
        quranVerseId: verse?.id ?? null,
      },
      update: { quranVerseId: verse?.id ?? null },
    });
  }
}

function gradeList(value: unknown): Array<{ gradedBy: string; grade: string }> {
  if (!Array.isArray(value)) {
    return [];
  }
  return value.flatMap((item) => {
    if (!item || typeof item !== 'object') {
      return [];
    }
    const row = item as { gradedBy?: unknown; grade?: unknown };
    return typeof row.grade === 'string' ? [{ gradedBy: typeof row.gradedBy === 'string' ? row.gradedBy : '', grade: row.grade }] : [];
  });
}

function jobStatus(job: HadithJobView | null, success: HadithJobView | null, contentTotal: number) {
  const summary = summaryOf(job?.errorSummary ?? null);
  return {
    provider: HADITH_PROVIDER,
    source: 'Hadiths by Ayah',
    running: job?.status === 'QUEUED' || job?.status === 'RUNNING',
    status: job?.status ?? 'IDLE',
    jobId: job?.id ?? null,
    state: job?.status === 'COMPLETED' ? 'ok' : job?.status === 'FAILED' ? 'failed' : job ? job.status.toLowerCase() : 'idle',
    lastSuccessAt: success?.finishedAt?.toISOString() ?? null,
    lastAttemptAt: job?.updatedAt.toISOString() ?? null,
    total: job ? job.total : contentTotal,
    contentTotal,
    processed: job?.processed ?? 0,
    inserted: job?.inserted ?? 0,
    created: job ? job.inserted : null,
    updated: job ? job.updated : null,
    unchanged: job ? job.unchanged : null,
    skipped: job ? job.unchanged : 0,
    failed: job ? job.failed : null,
    startedAt: job?.startedAt?.toISOString() ?? null,
    finishedAt: job?.finishedAt?.toISOString() ?? null,
    updatedAt: job?.updatedAt.toISOString() ?? null,
    currentAyah: job?.currentAyah ?? null,
    lastError: job?.lastError ?? null,
    arabicSuccess: job?.arabicSuccess ?? null,
    translationSuccess: job?.translationSuccess ?? null,
    translationMissing: job?.translationMissing ?? null,
    errorSummary: summary,
  };
}

async function fetchTransport(request: { url: string; method: 'GET' | 'POST'; headers: Record<string, string>; body?: string }) {
  const response = await fetch(request.url, { method: request.method, headers: request.headers, body: request.body });
  const body: unknown = await response.json().catch(() => null);
  return { status: response.status, body };
}
