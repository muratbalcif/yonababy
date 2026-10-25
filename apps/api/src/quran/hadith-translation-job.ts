import { randomUUID } from 'node:crypto';
import { Prisma } from '../generated/prisma/client.js';
import { PrismaService } from '../prisma/prisma.service.js';

export const TRANSLATION_STALE_MS = 3 * 60 * 1000;

export class TranslationSyncBusyError extends Error {
  constructor() {
    super('Çeviri işi zaten çalışıyor.');
  }
}

export type TranslationJobStatus = 'QUEUED' | 'RUNNING' | 'COMPLETED' | 'COMPLETED_WITH_ERRORS' | 'FAILED' | 'CANCELLED';

export type TranslationJobView = {
  id: string;
  status: TranslationJobStatus;
  total: number;
  processed: number;
  translated: number;
  fallback: number;
  skipped: number;
  failed: number;
  retryCount: number;
  batchSize: number;
  concurrency: number;
  itemLimit: number;
  totalInputTokens: number;
  totalOutputTokens: number;
  estimatedCost: number;
  startedAt: Date | null;
  finishedAt: Date | null;
  lastError: string | null;
  targetId: string | null;
  createdBy: string;
  createdAt: Date;
  updatedAt: Date;
};

export type TranslationJobPatch = Partial<Omit<TranslationJobView, 'id' | 'createdBy' | 'createdAt' | 'updatedAt'>>;

export type TranslationJobStore = {
  create(input: { actorId: string; batchSize: number; concurrency: number; itemLimit: number; targetId?: string | null }): Promise<TranslationJobView>;
  read(id: string): Promise<TranslationJobView | null>;
  findActive(): Promise<TranslationJobView | null>;
  findLatest(): Promise<TranslationJobView | null>;
  claim(id: string, now: Date): Promise<boolean>;
  save(id: string, patch: TranslationJobPatch): Promise<void>;
  failStale(now: Date): Promise<void>;
  abandonRunning(now: Date): Promise<void>;
};

export class PrismaTranslationJobStore implements TranslationJobStore {
  constructor(private readonly prisma: PrismaService) {}

  async create(input: { actorId: string; batchSize: number; concurrency: number; itemLimit: number; targetId?: string | null }): Promise<TranslationJobView> {
    try {
      const row = await this.prisma.$transaction(async (tx) => {
        const active = await tx.hadithTranslationJob.findFirst({ where: { status: { in: ['QUEUED', 'RUNNING'] } } });
        if (active) {
          throw new TranslationSyncBusyError();
        }
        return tx.hadithTranslationJob.create({
          data: {
            id: randomUUID(),
            status: 'QUEUED',
            createdBy: input.actorId,
            batchSize: input.batchSize,
            concurrency: input.concurrency,
            itemLimit: input.itemLimit,
            targetId: input.targetId ?? null,
          },
        });
      });
      return toView(row);
    } catch (error) {
      if (error instanceof TranslationSyncBusyError || (error instanceof Prisma.PrismaClientKnownRequestError && error.code === 'P2002')) {
        throw new TranslationSyncBusyError();
      }
      throw error;
    }
  }

  async read(id: string): Promise<TranslationJobView | null> {
    const row = await this.prisma.hadithTranslationJob.findUnique({ where: { id } });
    return row ? toView(row) : null;
  }

  async findActive(): Promise<TranslationJobView | null> {
    const row = await this.prisma.hadithTranslationJob.findFirst({
      where: { status: { in: ['QUEUED', 'RUNNING'] } },
      orderBy: { createdAt: 'desc' },
    });
    return row ? toView(row) : null;
  }

  async findLatest(): Promise<TranslationJobView | null> {
    const row = await this.prisma.hadithTranslationJob.findFirst({ orderBy: { createdAt: 'desc' } });
    return row ? toView(row) : null;
  }

  async claim(id: string, now: Date): Promise<boolean> {
    const result = await this.prisma.hadithTranslationJob.updateMany({
      where: { id, status: 'QUEUED' },
      data: { status: 'RUNNING', startedAt: now },
    });
    return result.count === 1;
  }

  async save(id: string, patch: TranslationJobPatch): Promise<void> {
    await this.prisma.hadithTranslationJob.update({
      where: { id },
      data: {
        status: patch.status,
        total: patch.total,
        processed: patch.processed,
        translated: patch.translated,
        fallback: patch.fallback,
        skipped: patch.skipped,
        failed: patch.failed,
        retryCount: patch.retryCount,
        totalInputTokens: patch.totalInputTokens,
        totalOutputTokens: patch.totalOutputTokens,
        estimatedCost: patch.estimatedCost,
        startedAt: patch.startedAt,
        finishedAt: patch.finishedAt,
        lastError: patch.lastError,
      },
    });
  }

  async failStale(now: Date): Promise<void> {
    const cutoff = new Date(now.getTime() - TRANSLATION_STALE_MS);
    await this.prisma.hadithTranslationJob.updateMany({
      where: { status: 'RUNNING', updatedAt: { lt: cutoff } },
      data: { status: 'FAILED', finishedAt: now, lastError: 'Çeviri yarıda kaldı.' },
    });
  }

  async abandonRunning(now: Date): Promise<void> {
    await this.prisma.hadithTranslationJob.updateMany({
      where: { status: 'RUNNING' },
      data: { status: 'FAILED', finishedAt: now, lastError: 'Çeviri yarıda kaldı.' },
    });
  }
}

function toView(row: {
  id: string;
  status: string;
  total: number;
  processed: number;
  translated: number;
  fallback: number;
  skipped: number;
  failed: number;
  retryCount: number;
  batchSize: number;
  concurrency: number;
  itemLimit: number;
  totalInputTokens: number;
  totalOutputTokens: number;
  estimatedCost: number;
  startedAt: Date | null;
  finishedAt: Date | null;
  lastError: string | null;
  targetId: string | null;
  createdBy: string;
  createdAt: Date;
  updatedAt: Date;
}): TranslationJobView {
  return {
    ...row,
    status: jobStatus(row.status),
    estimatedCost: row.estimatedCost,
  };
}

function jobStatus(value: string): TranslationJobStatus {
  if (value === 'QUEUED' || value === 'RUNNING' || value === 'COMPLETED' || value === 'COMPLETED_WITH_ERRORS' || value === 'FAILED' || value === 'CANCELLED') {
    return value;
  }
  return 'FAILED';
}
