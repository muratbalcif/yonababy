import { randomUUID } from 'node:crypto';
import { Injectable, Logger } from '@nestjs/common';
import { Prisma } from '../generated/prisma/client.js';
import { assertStaffPermission } from '../access/assert-staff.js';
import { ApiError } from '../common/api-error.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { QuranConfigError, QuranFoundationClient, QuranFoundationError } from './quran-foundation.client.js';
import { importQuran, QuranSyncError, type QuranVerseRecord, type QuranVerseStore } from './quran-sync.js';

@Injectable()
export class QuranService {
  private readonly logger = new Logger(QuranService.name);

  constructor(private readonly prisma: PrismaService) {}

  async sync(actorId: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    try {
      const client = QuranFoundationClient.fromEnv(process.env, fetchTransport);
      return await importQuran(client, new PrismaVerseStore(this.prisma), readTranslationOptions(), (message) => {
        this.logger.log(message);
      });
    } catch (error) {
      if (error instanceof QuranSyncError) {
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

  async search(actorId: string, query: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.view');
    const q = query.trim().slice(0, 80);
    if (!q) {
      return { items: [] };
    }
    const chapter = /^\d+$/.test(q) ? Number(q) : null;
    const rows = await this.prisma.quranVerse.findMany({
      where: {
        OR: [
          { verseKey: { contains: q } },
          { chapterName: { contains: q, mode: 'insensitive' } },
          { translationText: { contains: q, mode: 'insensitive' } },
          ...(chapter ? [{ chapterNumber: chapter }] : []),
        ],
      },
      orderBy: [{ chapterNumber: 'asc' }, { verseNumber: 'asc' }],
      take: 20,
      select: {
        id: true,
        verseKey: true,
        chapterNumber: true,
        verseNumber: true,
        chapterName: true,
        arabicText: true,
        translationText: true,
        translationName: true,
      },
    });
    return { items: rows };
  }
}

class PrismaVerseStore implements QuranVerseStore {
  constructor(private readonly prisma: PrismaService) {}

  async save(record: QuranVerseRecord): Promise<'created' | 'updated'> {
    const existing = await this.prisma.quranVerse.findUnique({
      where: { verseKey: record.verseKey },
      select: { id: true },
    });
    const data = {
      chapterNumber: record.chapterNumber,
      verseNumber: record.verseNumber,
      chapterName: record.chapterName,
      arabicText: record.arabicText,
      translationText: record.translationText,
      translationId: record.translationId,
      translationName: record.translationName,
      source: record.source,
      sourceVersion: record.sourceVersion,
      rawPayload: record.rawPayload as Prisma.InputJsonValue,
    };
    if (existing) {
      await this.prisma.quranVerse.update({ where: { id: existing.id }, data });
      return 'updated';
    }
    await this.prisma.quranVerse.create({ data: { id: randomUUID(), verseKey: record.verseKey, ...data } });
    return 'created';
  }
}

function readTranslationOptions(): { translationId: number | null; language: string } {
  const raw = process.env.QF_TRANSLATION_ID?.trim() ?? '';
  const translationId = raw ? Number(raw) : null;
  if (raw && (!Number.isInteger(translationId) || (translationId ?? 0) < 1)) {
    throw new QuranSyncError('QF_TRANSLATION_ID sayı olmalı.');
  }
  return { translationId, language: process.env.QF_TRANSLATION_LANGUAGE?.trim() || 'tr' };
}

async function fetchTransport(request: { url: string; method: 'GET' | 'POST'; headers: Record<string, string>; body?: string }) {
  const response = await fetch(request.url, { method: request.method, headers: request.headers, body: request.body });
  const body: unknown = await response.json().catch(() => null);
  return { status: response.status, body };
}
