import { Injectable, Logger, type OnModuleInit } from '@nestjs/common';
import { assertStaffPermission } from '../access/assert-staff.js';
import { ApiError } from '../common/api-error.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { HADITH_PROVIDER } from './hadith-sync.js';
import {
  translationSourceFor,
  canApproveTranslation,
  hashPlain,
  runTranslationBatch,
  selectCandidates,
  type TranslationCandidate,
  type TranslationLanguages,
} from './hadith-translation.js';
import { googleTranslator, readTranslationConfig, translationConfigError } from './hadith-translation-google.js';
import {
  PrismaTranslationJobStore,
  TranslationSyncBusyError,
  type TranslationJobView,
} from './hadith-translation-job.js';

const batchSizes = new Set([10, 25, 50, 100]);

@Injectable()
export class HadithTranslationService implements OnModuleInit {
  private readonly logger = new Logger(HadithTranslationService.name);
  private readonly jobs: PrismaTranslationJobStore;
  private running = false;

  constructor(private readonly prisma: PrismaService) {
    this.jobs = new PrismaTranslationJobStore(prisma);
  }

  onModuleInit(): void {
    void this.recover();
  }

  async status(actorId: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.view');
    const config = readTranslationConfig(process.env);
    const [job, groups] = await Promise.all([
      this.jobs.findLatest().catch(() => null),
      this.prisma.spiritMeta.groupBy({
        by: ['turkishTranslationStatus'],
        where: { provider: HADITH_PROVIDER, content: { type: 'hadis' } },
        _count: { _all: true },
      }).catch(() => []),
    ]);
    const counts = Object.fromEntries(groups.map((row) => [row.turkishTranslationStatus, row._count._all]));
    const total = Object.values(counts).reduce((sum, value) => sum + value, 0);
    return {
      enabled: translationConfigError(config) === null,
      sourceLanguage: config.sourceLanguage,
      targetLanguage: config.targetLanguage,
      running: job?.status === 'QUEUED' || job?.status === 'RUNNING',
      status: job?.status ?? 'IDLE',
      jobId: job?.id ?? null,
      total: job?.total ?? 0,
      processed: job?.processed ?? 0,
      translated: job?.translated ?? 0,
      fallback: job?.fallback ?? 0,
      skipped: job?.skipped ?? 0,
      failed: job?.failed ?? 0,
      remaining: Math.max(0, (job?.total ?? 0) - (job?.processed ?? 0)),
      pending: counts.NONE ?? 0,
      approved: counts.APPROVED ?? 0,
      retryCount: job?.retryCount ?? 0,
      batchSize: job?.batchSize ?? 50,
      concurrency: job?.concurrency ?? 1,
      totalInputTokens: job?.totalInputTokens ?? 0,
      totalOutputTokens: job?.totalOutputTokens ?? 0,
      estimatedCost: job?.estimatedCost ?? 0,
      startedAt: job?.startedAt?.toISOString() ?? null,
      finishedAt: job?.finishedAt?.toISOString() ?? null,
      lastError: job?.lastError ?? null,
      summary: {
        total,
        missing: counts.NONE ?? 0,
        translating: (counts.QUEUED ?? 0) + (counts.TRANSLATING ?? 0),
        review: (counts.REVIEW_REQUIRED ?? 0) + (counts.TRANSLATED ?? 0),
        approved: counts.APPROVED ?? 0,
        failed: counts.FAILED ?? 0,
      },
    };
  }

  async sync(actorId: string, input: { batchSize?: number; concurrency?: number; limit?: number; force?: boolean; confirm?: boolean }) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    const problem = translationConfigError(readTranslationConfig(process.env));
    if (problem) {
      throw new ApiError(503, 'translation_not_configured', problem);
    }
    const batchSize = input.batchSize ?? 50;
    const concurrency = input.concurrency ?? 1;
    const limit = input.limit ?? 500;
    if (!batchSizes.has(batchSize) || (concurrency !== 1 && concurrency !== 2) || !Number.isInteger(limit) || limit < 1 || limit > 1000) {
      throw new ApiError(400, 'validation_error', 'Parti boyutu 10, 25, 50 veya 100; eşzamanlılık 1 veya 2; limit 1 ile 1000 olmalı.');
    }
    try {
      const job = await this.jobs.create({ actorId, batchSize, concurrency: 1, itemLimit: limit });
      this.execute(job.id, { retranslate: false });
      return { success: true as const, jobId: job.id, status: 'QUEUED' as const };
    } catch (error) {
      if (error instanceof TranslationSyncBusyError) {
        throw new ApiError(409, 'translation_sync_already_running', 'Çeviri işi zaten çalışıyor.');
      }
      throw error;
    }
  }

  async retryFailed(actorId: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    const reset = await this.prisma.spiritMeta.updateMany({
      where: {
        provider: HADITH_PROVIDER,
        content: { type: 'hadis' },
        turkishTranslationStatus: 'FAILED',
      },
      data: { turkishTranslationStatus: 'NONE', turkishTranslationWarnings: null },
    });
    return { success: true as const, reset: reset.count };
  }

  async cancel(actorId: string, jobId: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    const job = await this.jobs.read(jobId);
    if (!job || (job.status !== 'QUEUED' && job.status !== 'RUNNING')) {
      throw new ApiError(404, 'translation_job_not_found', 'Durdurulacak çeviri işi yok.');
    }
    await this.jobs.save(jobId, { status: 'CANCELLED', finishedAt: new Date() });
    return { success: true, jobId, status: 'CANCELLED' as const };
  }

  async approve(actorId: string, id: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.approve');
    const meta = await this.meta(id);
    if (!canApproveTranslation(meta.turkishTranslationStatus)) {
      throw new ApiError(400, 'validation_error', 'Onay için incelenmeyi bekleyen çeviri gerekli.');
    }
    if (meta.textLanguage !== 'tr' || !meta.content.body.trim()) {
      throw new ApiError(400, 'validation_error', 'Türkçe çeviri yok.');
    }
    await this.prisma.spiritMeta.update({
      where: { contentId: id },
      data: { turkishTranslationStatus: 'APPROVED', turkishReviewedAt: new Date(), turkishReviewedBy: actorId },
    });
    return { id, turkishTranslationStatus: 'APPROVED' };
  }

  async approveAll(actorId: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.approve');
    const approved = await this.prisma.spiritMeta.updateMany({
      where: {
        provider: HADITH_PROVIDER,
        textLanguage: 'tr',
        turkishTranslationStatus: { in: ['REVIEW_REQUIRED', 'TRANSLATED'] },
        content: { type: 'hadis', body: { not: '' } },
      },
      data: {
        turkishTranslationStatus: 'APPROVED',
        turkishReviewedAt: new Date(),
        turkishReviewedBy: actorId,
      },
    });
    return { approved: approved.count };
  }

  async reject(actorId: string, id: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.approve');
    await this.meta(id);
    await this.prisma.spiritMeta.update({
      where: { contentId: id },
      data: { turkishTranslationStatus: 'REJECTED', turkishReviewedAt: new Date(), turkishReviewedBy: actorId },
    });
    return { id, turkishTranslationStatus: 'REJECTED' };
  }

  async retranslate(actorId: string, id: string, confirm: boolean) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    const problem = translationConfigError(readTranslationConfig(process.env));
    if (problem) {
      throw new ApiError(503, 'translation_not_configured', problem);
    }
    const meta = await this.meta(id);
    void confirm;
    if (meta.turkishTranslationStatus === 'APPROVED') {
      throw new ApiError(400, 'validation_error', 'Onaylı çeviri yeniden yazılmaz.');
    }
    const retranslatable = new Set(['NONE', 'QUEUED', 'FAILED', 'REJECTED', 'REVIEW_REQUIRED', 'TRANSLATED']);
    if (!retranslatable.has(meta.turkishTranslationStatus)) {
      throw new ApiError(400, 'validation_error', 'Bu çeviri yeniden kuyruğa alınamaz.');
    }
    const active = await this.jobs.findActive();
    if (active) {
      throw new ApiError(409, 'translation_sync_already_running', 'Çeviri işi zaten çalışıyor.');
    }
    await this.prisma.spiritMeta.update({
      where: { contentId: id },
      data: {
        turkishTranslationStatus: 'QUEUED',
        previousTurkishText: meta.turkishTranslationStatus === 'APPROVED' ? meta.content.body : meta.previousTurkishText,
      },
    });
    const job = await this.jobs.create({
      actorId,
      batchSize: 10,
      concurrency: 1,
      itemLimit: 1,
      targetId: id,
    });
    this.execute(job.id, { retranslate: true });
    return { success: true as const, jobId: job.id, status: 'QUEUED' as const };
  }

  private async recover(): Promise<void> {
    try {
      await this.jobs.failStale(new Date());
      await this.jobs.abandonRunning(new Date());
      const active = await this.jobs.findActive();
      await this.releaseClaims(active?.status === 'QUEUED' ? active.targetId : null);
      if (active?.status === 'QUEUED') {
        this.execute(active.id, { retranslate: active.targetId !== null });
      }
    } catch {
      this.logger.error('Hadith translation recovery skipped');
    }
  }

  private async releaseClaims(exceptId: string | null): Promise<void> {
    await this.prisma.spiritMeta.updateMany({
      where: {
        provider: HADITH_PROVIDER,
        turkishTranslationStatus: { in: ['TRANSLATING', 'QUEUED'] },
        ...(exceptId ? { contentId: { not: exceptId } } : {}),
      },
      data: { turkishTranslationStatus: 'NONE' },
    });
  }

  private execute(jobId: string, options: { retranslate: boolean }): void {
    if (this.running) {
      return;
    }
    this.running = true;
    void this.finish(jobId, options).finally(() => {
      this.running = false;
    });
  }

  private async finish(jobId: string, options: { retranslate: boolean }): Promise<void> {
    const job = await this.jobs.read(jobId);
    if (!job) {
      return;
    }
    const claimed = await this.jobs.claim(jobId, new Date());
    if (!claimed) {
      return;
    }
    const config = readTranslationConfig(process.env);
    const languages = languagesFrom(config);
    try {
      const pool = (await this.candidates(options.retranslate)).filter((item) => !job.targetId || item.id === job.targetId);
      const items = selectCandidates(pool, { limit: job.itemLimit, retranslate: options.retranslate, languages });
      await this.jobs.save(jobId, { total: items.length });
      const provider = googleTranslator({ projectId: config.projectId, location: config.location });
      const claimFrom = options.retranslate
        ? ['QUEUED', 'NONE', 'FAILED', 'REJECTED', 'REVIEW_REQUIRED', 'TRANSLATED']
        : ['NONE'];
      const stats = await runTranslationBatch({
        items,
        provider,
        batchSize: job.batchSize,
        concurrency: job.concurrency,
        shouldStop: async () => (await this.jobs.read(jobId))?.status === 'CANCELLED',
        claim: (item) => this.claimRow(item.id, claimFrom),
        onProgress: (progress) => this.jobs.save(jobId, progress),
        onItem: (event) => {
          if (event.status === 'translating') {
            this.logger.log(`[HadithTranslation] ${event.index}/${event.total} translating id=${event.id}`);
          } else if (event.status === 'translated') {
            this.logger.log(`[HadithTranslation] ${event.index}/${event.total} translated id=${event.id}`);
          } else if (event.status === 'failed') {
            this.logger.log(`[HadithTranslation] ${event.index}/${event.total} FAILED\nid=${event.id}\nhttpStatus=${event.httpStatus}\nerrorType=${event.errorType}\nmessage=${event.message}`);
          }
        },
        save: (item, translation) => this.storeTranslation(item, translation),
        fail: async (item, message) => {
          await this.prisma.spiritMeta.updateMany({
            where: { contentId: item.id, turkishTranslationStatus: 'TRANSLATING' },
            data: { turkishTranslationStatus: 'FAILED', turkishTranslationWarnings: message },
          });
        },
        skip: async () => undefined,
      });
      const latest = await this.jobs.read(jobId);
      if (latest?.status === 'CANCELLED') {
        return;
      }
      await this.jobs.save(jobId, {
        ...stats,
        status: stats.failed > 0 ? 'COMPLETED_WITH_ERRORS' : 'COMPLETED',
        finishedAt: new Date(),
      });
    } catch {
      const current = await this.jobs.read(jobId);
      if (current?.status !== 'CANCELLED') {
        await this.jobs.save(jobId, { status: 'FAILED', finishedAt: new Date(), lastError: 'Çeviri işi tamamlanamadı.' });
      }
      this.logger.error(`Hadith translation failed jobId=${jobId}`);
    }
  }

  private async claimRow(id: string, from: string[]): Promise<boolean> {
    const claimed = await this.prisma.spiritMeta.updateMany({
      where: { contentId: id, turkishTranslationStatus: { in: from } },
      data: { turkishTranslationStatus: 'TRANSLATING' },
    });
    return claimed.count === 1;
  }

  private async storeTranslation(item: TranslationCandidate, translation: string): Promise<void> {
    const replacingApproved = item.status === 'APPROVED';
    await this.prisma.$transaction(async (tx) => {
      const saved = await tx.spiritMeta.updateMany({
        where: { contentId: item.id, turkishTranslationStatus: 'TRANSLATING' },
        data: {
          textLanguage: 'tr',
          turkishTranslationStatus: 'REVIEW_REQUIRED',
          turkishTranslatedAt: new Date(),
          turkishTranslationModel: null,
          translationSource: translationSourceFor(item.fallback),
          translationSourceLanguage: item.sourceLanguage,
          translationTargetLanguage: item.targetLanguage,
          turkishTranslator: null,
          sourceHash: hashPlain(item.sourceText),
          translationVersion: { increment: 1 },
          turkishTranslationWarnings: null,
          previousTurkishText: replacingApproved ? item.body : undefined,
        },
      });
      if (saved.count !== 1) {
        throw new Error('Çeviri kaydedilemedi.');
      }
      await tx.content.update({ where: { id: item.id }, data: { body: translation } });
    });
  }

  private async candidates(retranslate: boolean): Promise<Array<Omit<TranslationCandidate, 'sourceText' | 'sourceLanguage' | 'targetLanguage' | 'fallback'>>> {
    const rows = await this.prisma.spiritMeta.findMany({
      where: {
        provider: HADITH_PROVIDER,
        content: { type: 'hadis' },
        turkishTranslationStatus: { in: retranslate ? ['QUEUED', 'FAILED', 'REJECTED', 'REVIEW_REQUIRED', 'TRANSLATED'] : ['NONE'] },
        OR: [{ englishText: { not: null } }, { arabicText: { not: null } }],
      },
      orderBy: [{ surahNumber: 'asc' }, { ayahNumber: 'asc' }, { contentId: 'asc' }],
      select: {
        contentId: true,
        arabicText: true,
        englishText: true,
        turkishTranslationStatus: true,
        sourceHash: true,
        translationSource: true,
        translationVersion: true,
        surahNumber: true,
        ayahNumber: true,
        verifiedAt: true,
        content: { select: { status: true, body: true } },
      },
    });
    return rows.flatMap((row) => (row.arabicText || row.englishText) ? [{
      id: row.contentId,
      arabicText: row.arabicText ?? '',
      englishText: row.englishText,
      status: row.turkishTranslationStatus,
      contentStatus: row.content.status,
      verified: row.verifiedAt !== null,
      sourceHash: row.sourceHash,
      translationSource: row.translationSource,
      translationVersion: row.translationVersion,
      surahNumber: row.surahNumber,
      ayahNumber: row.ayahNumber,
      body: row.content.body,
    }] : []);
  }

  private async meta(id: string) {
    const row = await this.prisma.spiritMeta.findFirst({
      where: { contentId: id, provider: HADITH_PROVIDER, content: { type: 'hadis' } },
      include: { content: { select: { body: true } } },
    });
    if (!row) {
      throw new ApiError(404, 'content_not_found', 'Hadis yok.');
    }
    return row;
  }
}

function languagesFrom(config: { sourceLanguage: string; targetLanguage: string; fallbackLanguage: string }): TranslationLanguages {
  return {
    sourceLanguage: config.sourceLanguage,
    targetLanguage: config.targetLanguage,
    fallbackLanguage: config.fallbackLanguage,
  };
}

export type { TranslationJobView };
