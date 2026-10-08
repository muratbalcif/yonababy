import { randomUUID } from 'node:crypto';
import { Injectable, Logger } from '@nestjs/common';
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
} from './hadith-admin.js';
import { QuranConfigError, QuranFoundationClient, QuranFoundationError } from './quran-foundation.client.js';
import {
  HADITH_PROVIDER,
  HadithSyncError,
  contentProviderUpdate,
  metaProviderUpdate,
  syncHadiths,
  syncOneHadith,
  type HadithRecord,
  type HadithStore,
  type HadithSyncStats,
  type HadithWrite,
} from './hadith-sync.js';

const uuidPattern = /^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;

@Injectable()
export class HadithService {
  private readonly logger = new Logger(HadithService.name);

  constructor(private readonly prisma: PrismaService) {}

  async list(actorId: string, page?: number, limit?: number, query = '') {
    await assertStaffPermission(this.prisma, actorId, 'content.view');
    const window = hadithPage(page, limit);
    const where = hadithListWhere(query);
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
    return hadithDetail(toDetailSource(await this.row(id)));
  }

  async status(actorId: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.view');
    const [total, latest, success] = await Promise.all([
      this.prisma.content.count({ where: hadithListWhere('') }),
      this.prisma.auditLog.findFirst({
        where: { action: { in: ['quran.hadith_sync', 'quran.hadith_sync_failed'] } },
        orderBy: { createdAt: 'desc' },
      }),
      this.prisma.auditLog.findFirst({
        where: { action: 'quran.hadith_sync' },
        orderBy: { createdAt: 'desc' },
      }),
    ]);
    const counts = parseStats(latest?.note);
    return {
      provider: HADITH_PROVIDER,
      source: 'Hadiths by Ayah',
      state: latest ? (latest.action === 'quran.hadith_sync' ? 'ok' : 'failed') : 'idle',
      lastSuccessAt: success?.createdAt.toISOString() ?? null,
      lastAttemptAt: latest?.createdAt.toISOString() ?? null,
      total,
      created: counts?.created ?? null,
      updated: counts?.updated ?? null,
      unchanged: counts?.unchanged ?? null,
      failed: counts?.failed ?? null,
    };
  }

  async sync(actorId: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    return this.run(actorId, (client, store, language) => syncHadiths(client, store, language));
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
      body: row.body,
      textLanguage: meta.textLanguage,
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
      body: meta.content.body,
      textLanguage: meta.textLanguage,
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
      data: { ...metaProviderUpdate(write), providerSyncedAt: new Date() },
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
}

function parseStats(note: string | null | undefined): HadithSyncStats | null {
  if (!note) {
    return null;
  }
  try {
    const parsed = JSON.parse(note) as Partial<HadithSyncStats>;
    if (typeof parsed.created !== 'number' || typeof parsed.failed !== 'number') {
      return null;
    }
    return {
      created: parsed.created,
      updated: parsed.updated ?? 0,
      unchanged: parsed.unchanged ?? 0,
      failed: parsed.failed,
      ayahs: parsed.ayahs ?? 0,
    };
  } catch {
    return null;
  }
}

async function fetchTransport(request: { url: string; method: 'GET' | 'POST'; headers: Record<string, string>; body?: string }) {
  const response = await fetch(request.url, { method: request.method, headers: request.headers, body: request.body });
  const body: unknown = await response.json().catch(() => null);
  return { status: response.status, body };
}
