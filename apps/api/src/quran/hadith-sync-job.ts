import { randomUUID } from 'node:crypto';
import { Prisma } from '../generated/prisma/client.js';
import { PrismaService } from '../prisma/prisma.service.js';
import {
  emptyErrorSummary,
  syncHadiths,
  type HadithClient,
  type HadithErrorSummary,
  type HadithStore,
  type HadithSyncProgress,
} from './hadith-sync.js';

export const HADITH_SYNC_STALE_MS = 3 * 60 * 1000;

export class HadithSyncBusyError extends Error {
  constructor() {
    super('Yeni sync zaten çalışıyor.');
  }
}

export type HadithJobStatus = 'QUEUED' | 'RUNNING' | 'COMPLETED' | 'FAILED';

export type HadithJobView = {
  id: string;
  status: HadithJobStatus;
  startedAt: Date | null;
  finishedAt: Date | null;
  total: number;
  processed: number;
  inserted: number;
  updated: number;
  unchanged: number;
  failed: number;
  currentAyah: string | null;
  lastError: string | null;
  errorSummary: HadithErrorSummary;
  arabicSuccess: number | null;
  translationSuccess: number | null;
  translationMissing: number | null;
  createdBy: string;
  createdAt: Date;
  updatedAt: Date;
};

export type HadithJobPatch = Partial<Pick<
  HadithJobView,
  'status' | 'startedAt' | 'finishedAt' | 'total' | 'processed' | 'inserted' | 'updated' | 'unchanged' | 'failed' | 'currentAyah' | 'lastError' | 'errorSummary' | 'arabicSuccess' | 'translationSuccess' | 'translationMissing'
>>;

export type HadithJobStore = {
  create(actorId: string): Promise<HadithJobView>;
  read(id: string): Promise<HadithJobView | null>;
  findActive(): Promise<HadithJobView | null>;
  findLatest(): Promise<HadithJobView | null>;
  findCompleted(): Promise<HadithJobView | null>;
  claim(id: string, now: Date): Promise<boolean>;
  save(id: string, patch: HadithJobPatch): Promise<void>;
  failStale(now: Date): Promise<void>;
};

export async function enqueueHadithSync(
  jobs: HadithJobStore,
  actorId: string,
  start: (jobId: string) => void,
  now = new Date(),
): Promise<{ success: true; jobId: string; status: 'QUEUED' }> {
  await jobs.failStale(now);
  const job = await jobs.create(actorId);
  start(job.id);
  return { success: true, jobId: job.id, status: 'QUEUED' as const };
}

export async function runHadithSyncJob(input: {
  jobs: HadithJobStore;
  jobId: string;
  store: HadithStore;
  client: HadithClient;
  language: string;
  log?: (line: string) => void;
  now?: () => Date;
}): Promise<void> {
  const now = input.now ?? (() => new Date());
  const claimed = await input.jobs.claim(input.jobId, now());
  if (!claimed) {
    return;
  }
  let announced = false;
  try {
    const stats = await syncHadiths(input.client, input.store, input.language, {
      onProgress: async (progress) => {
        if (!announced) {
          announced = true;
          input.log?.(`Hadith sync job started total=${progress.ayahs}`);
        } else {
          input.log?.(`Hadith sync progress processed=${progress.processed} inserted=${progress.created} updated=${progress.updated} unchanged=${progress.unchanged} failed=${progress.failed}`);
        }
        await input.jobs.save(input.jobId, progressPatch(progress));
      },
      log: input.log,
    });
    input.log?.(`Hadith sync completed total=${stats.ayahs} inserted=${stats.created} updated=${stats.updated} unchanged=${stats.unchanged} failed=${stats.failed}`);
    input.log?.(`[HadithSync] summary invalid_access_token=${stats.errorSummary.invalid_access_token} rate_limited=${stats.errorSummary.rate_limited} provider_error=${stats.errorSummary.provider_error} parse_error=${stats.errorSummary.parse_error} database_error=${stats.errorSummary.database_error} arabicSuccess=${stats.arabicSuccess} translationSuccess=${stats.translationSuccess} translationMissing=${stats.translationMissing}`);
    await input.jobs.save(input.jobId, {
      ...progressPatch({ ...stats, currentAyah: '' }),
      status: 'COMPLETED',
      finishedAt: now(),
    });
  } catch (error) {
    const message = safeJobMessage(error);
    input.log?.(`Hadith sync failed ${message}`);
    await input.jobs.save(input.jobId, { status: 'FAILED', finishedAt: now(), lastError: message });
    throw error;
  }
}

export function safeJobMessage(error: unknown): string {
  if (error instanceof Error && error.message && !/bearer|access_token|client_secret|authorization/i.test(error.message)) {
    return error.message.slice(0, 180);
  }
  return 'Quran Foundation isteği tamamlanamadı.';
}

function progressPatch(progress: HadithSyncProgress): HadithJobPatch {
  return {
    total: progress.ayahs,
    processed: progress.processed,
    inserted: progress.created,
    updated: progress.updated,
    unchanged: progress.unchanged,
    failed: progress.failed,
    currentAyah: progress.currentAyah || null,
    lastError: progress.lastError,
    arabicSuccess: progress.arabicSuccess,
    translationSuccess: progress.translationSuccess,
    translationMissing: progress.translationMissing,
    errorSummary: storedSummary(progress),
  };
}

function storedSummary(progress: HadithSyncProgress): HadithErrorSummary {
  return {
    ...progress.errorSummary,
    arabicSuccess: progress.arabicSuccess,
    translationSuccess: progress.translationSuccess,
    translationMissing: progress.translationMissing,
  } as HadithErrorSummary;
}

type JobRow = {
  id: string;
  status: string;
  startedAt: Date | null;
  finishedAt: Date | null;
  total: number;
  processed: number;
  inserted: number;
  updated: number;
  unchanged: number;
  failed: number;
  currentAyah: string | null;
  lastError: string | null;
  errorSummary: Prisma.JsonValue | null;
  createdBy: string;
  createdAt: Date;
  updatedAt: Date;
};

export class PrismaHadithJobStore implements HadithJobStore {
  constructor(private readonly prisma: PrismaService) {}

  async create(actorId: string): Promise<HadithJobView> {
    try {
      const row = await this.prisma.$transaction(async (tx) => {
        const active = await tx.hadithSyncJob.findFirst({
          where: { status: { in: ['QUEUED', 'RUNNING'] } },
        });
        if (active) {
          throw new HadithSyncBusyError();
        }
        return tx.hadithSyncJob.create({
          data: {
            id: randomUUID(),
            status: 'QUEUED',
            createdBy: actorId,
            errorSummary: emptyErrorSummary(),
          },
        });
      });
      return toView(row);
    } catch (error) {
      if (error instanceof HadithSyncBusyError || isUniqueConflict(error)) {
        throw new HadithSyncBusyError();
      }
      throw error;
    }
  }

  async read(id: string): Promise<HadithJobView | null> {
    const row = await this.prisma.hadithSyncJob.findUnique({ where: { id } });
    return row ? toView(row) : null;
  }

  async findActive(): Promise<HadithJobView | null> {
    const row = await this.prisma.hadithSyncJob.findFirst({
      where: { status: { in: ['QUEUED', 'RUNNING'] } },
      orderBy: { createdAt: 'asc' },
    });
    return row ? toView(row) : null;
  }

  async findLatest(): Promise<HadithJobView | null> {
    const row = await this.prisma.hadithSyncJob.findFirst({ orderBy: { createdAt: 'desc' } });
    return row ? toView(row) : null;
  }

  async findCompleted(): Promise<HadithJobView | null> {
    const row = await this.prisma.hadithSyncJob.findFirst({
      where: { status: 'COMPLETED' },
      orderBy: { finishedAt: 'desc' },
    });
    return row ? toView(row) : null;
  }

  async claim(id: string, now: Date): Promise<boolean> {
    const result = await this.prisma.hadithSyncJob.updateMany({
      where: { id, status: 'QUEUED' },
      data: { status: 'RUNNING', startedAt: now },
    });
    return result.count === 1;
  }

  async save(id: string, patch: HadithJobPatch): Promise<void> {
    await this.prisma.hadithSyncJob.update({
      where: { id },
      data: {
        status: patch.status,
        startedAt: patch.startedAt,
        finishedAt: patch.finishedAt,
        total: patch.total,
        processed: patch.processed,
        inserted: patch.inserted,
        updated: patch.updated,
        unchanged: patch.unchanged,
        failed: patch.failed,
        currentAyah: patch.currentAyah,
        lastError: patch.lastError,
        errorSummary: patch.errorSummary === undefined ? undefined : patch.errorSummary,
      },
    });
  }

  async failStale(now: Date): Promise<void> {
    const cutoff = new Date(now.getTime() - HADITH_SYNC_STALE_MS);
    await this.prisma.hadithSyncJob.updateMany({
      where: { status: 'RUNNING', updatedAt: { lt: cutoff } },
      data: { status: 'FAILED', finishedAt: now, lastError: 'Eşitleme yarıda kaldı.' },
    });
  }
}

function toView(row: JobRow): HadithJobView {
  return {
    id: row.id,
    status: jobStatus(row.status),
    startedAt: row.startedAt,
    finishedAt: row.finishedAt,
    total: row.total,
    processed: row.processed,
    inserted: row.inserted,
    updated: row.updated,
    unchanged: row.unchanged,
    failed: row.failed,
    currentAyah: row.currentAyah,
    lastError: row.lastError,
    errorSummary: summaryOf(row.errorSummary),
    ...translationCountsOf(row.errorSummary),
    createdBy: row.createdBy,
    createdAt: row.createdAt,
    updatedAt: row.updatedAt,
  };
}

function jobStatus(value: string): HadithJobStatus {
  if (value === 'QUEUED' || value === 'RUNNING' || value === 'COMPLETED' || value === 'FAILED') {
    return value;
  }
  return 'FAILED';
}

export function summaryOf(value: unknown): HadithErrorSummary {
  const summary = emptyErrorSummary();
  const record = summaryRecord(value);
  for (const key of Object.keys(summary) as Array<keyof HadithErrorSummary>) {
    const count = record?.[key];
    if (typeof count === 'number' && Number.isFinite(count) && count >= 0) {
      summary[key] = count;
    }
  }
  return summary;
}

export function translationCountsOf(value: unknown): {
  arabicSuccess: number | null;
  translationSuccess: number | null;
  translationMissing: number | null;
} {
  const record = summaryRecord(value);
  if (!record || !Object.hasOwn(record, 'translationMissing')) {
    return { arabicSuccess: null, translationSuccess: null, translationMissing: null };
  }
  return {
    arabicSuccess: countOf(record.arabicSuccess),
    translationSuccess: countOf(record.translationSuccess),
    translationMissing: countOf(record.translationMissing),
  };
}

function summaryRecord(value: unknown): Record<string, unknown> | null {
  return value !== null && typeof value === 'object' && !Array.isArray(value)
    ? value as Record<string, unknown>
    : null;
}

function countOf(value: unknown): number {
  return typeof value === 'number' && Number.isFinite(value) && value >= 0 ? value : 0;
}

function isUniqueConflict(error: unknown): boolean {
  return error instanceof Prisma.PrismaClientKnownRequestError && error.code === 'P2002';
}
