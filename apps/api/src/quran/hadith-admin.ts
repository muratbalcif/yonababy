import type { Prisma } from '../generated/prisma/client.js';
import { HADITH_PROVIDER } from './hadith-sync.js';

export type HadithListQuery = {
  page?: number;
  limit?: number;
  q?: string;
};

export function hadithPage(page?: number, limit?: number): { page: number; limit: number; skip: number; take: number } {
  const size = Math.min(50, Math.max(1, Number.isInteger(limit) ? limit! : 20));
  const index = Math.max(1, Number.isInteger(page) && (page ?? 0) > 0 ? page! : 1);
  return { page: index, limit: size, skip: (index - 1) * size, take: size };
}

export type HadithListFilters = {
  collection?: string;
  themeId?: string;
  grade?: string;
  verified?: boolean;
  published?: boolean;
  translationStatus?: string;
};

export function hadithListWhere(query: string, filters?: HadithListFilters): Prisma.ContentWhereInput {
  const q = query.trim();
  const meta: Prisma.SpiritMetaWhereInput = { provider: HADITH_PROVIDER };
  if (filters?.collection) {
    meta.collection = filters.collection;
  }
  if (filters?.themeId) {
    meta.themeId = filters.themeId;
  }
  if (filters?.grade) {
    meta.grade = filters.grade;
  }
  if (filters?.verified === true) {
    meta.verifiedAt = { not: null };
  }
  if (filters?.verified === false) {
    meta.verifiedAt = null;
  }
  if (filters?.translationStatus) {
    meta.turkishTranslationStatus = filters.translationStatus;
  }
  const provider: Prisma.ContentWhereInput = { type: 'hadis', spiritMeta: { is: meta } };
  if (filters?.published === true) {
    provider.status = 'published';
  }
  if (filters?.published === false) {
    provider.status = { not: 'published' };
  }
  if (!q) {
    return provider;
  }
  return {
    AND: [
      provider,
      {
        OR: [
          { body: { contains: q, mode: 'insensitive' } },
          { title: { contains: q, mode: 'insensitive' } },
          { spiritMeta: { is: { arabicText: { contains: q, mode: 'insensitive' } } } },
          { spiritMeta: { is: { hadithNumber: { contains: q, mode: 'insensitive' } } } },
          { spiritMeta: { is: { collection: { contains: q, mode: 'insensitive' } } } },
          { spiritMeta: { is: { bookNumber: { contains: q, mode: 'insensitive' } } } },
          { spiritMeta: { is: { providerId: { contains: q, mode: 'insensitive' } } } },
        ],
      },
    ],
  };
}

export type HadithEditorialInput = {
  themeId?: string | null;
  weekStart?: number | null;
  weekEnd?: number | null;
  priority?: number;
  turkishText?: string;
  turkishTranslator?: string | null;
  translationSource?: string | null;
  translationNote?: string | null;
};

export function editorialPatch(input: HadithEditorialInput): {
  themeId?: string | null;
  weekStart?: number | null;
  weekEnd?: number | null;
  priority?: number;
  turkishTranslator?: string | null;
  translationSource?: string | null;
  translationNote?: string | null;
} {
  const patch: ReturnType<typeof editorialPatch> = {};
  if ('turkishTranslator' in input) {
    patch.turkishTranslator = input.turkishTranslator ?? null;
  }
  if ('translationSource' in input) {
    patch.translationSource = input.translationSource ?? null;
  }
  if ('translationNote' in input) {
    patch.translationNote = input.translationNote ?? null;
  }
  if ('themeId' in input) {
    patch.themeId = input.themeId ?? null;
  }
  if ('weekStart' in input || 'weekEnd' in input) {
    const start = input.weekStart ?? null;
    const end = input.weekEnd ?? null;
    if ((start === null) !== (end === null) || (start !== null && end !== null && start > end)) {
      throw new Error('Hafta aralığı birlikte ve küçükten büyüğe yazılmalı.');
    }
    patch.weekStart = start;
    patch.weekEnd = end;
  }
  if ('priority' in input && input.priority !== undefined) {
    patch.priority = input.priority;
  }
  return patch;
}

export type HadithDetailSource = {
  id: string;
  title: string;
  body: string;
  status: string;
  publishedAt: Date | null;
  updatedAt: Date;
  arabicText: string | null;
  englishText?: string | null;
  turkishText?: string | null;
  textLanguage: string | null;
  collection: string | null;
  bookNumber: string | null;
  chapterId: string | null;
  chapterTitle: string | null;
  hadithNumber: string | null;
  surahNumber: number | null;
  ayahNumber: number | null;
  surahName: string | null;
  themeId: string | null;
  theme: string | null;
  weekStart: number | null;
  weekEnd: number | null;
  priority: number;
  provider: string | null;
  providerId: string | null;
  providerSyncedAt: Date | null;
  sourceTitle: string | null;
  sourceReference: string | null;
  chapterNumber?: string | null;
  narrator?: string | null;
  grade?: string | null;
  turkishTranslator?: string | null;
  translationSource?: string | null;
  translationSourceLanguage?: string | null;
  translationTargetLanguage?: string | null;
  translationNote?: string | null;
  turkishTranslationStatus?: string | null;
  turkishTranslatedAt?: Date | null;
  turkishReviewedAt?: Date | null;
  translationVersion?: number | null;
  turkishTranslationModel?: string | null;
  turkishTranslationWarnings?: string | null;
  previousTurkishText?: string | null;
  verifiedAt?: Date | null;
  verificationNote?: string | null;
  createdAt?: Date;
  ayahLinks?: Array<{ ayahKey: string; source: string | null }>;
};

export function hadithDetail(row: HadithDetailSource) {
  const turkish = row.textLanguage === 'tr' ? row.body : null;
  return {
    id: row.id,
    type: 'hadis',
    title: row.title,
    body: row.body,
    arabicText: row.arabicText,
    englishText: row.englishText ?? null,
    turkishText: turkish,
    textLanguage: row.textLanguage,
    source: row.sourceTitle,
    reference: row.sourceReference,
    collection: row.collection,
    book: row.bookNumber,
    chapter: row.chapterId,
    chapterTitle: row.chapterTitle,
    hadithNumber: row.hadithNumber,
    narrator: row.narrator ?? null,
    grade: row.grade ?? null,
    verified: Boolean(row.verifiedAt),
    verifiedAt: row.verifiedAt?.toISOString() ?? null,
    verificationNote: row.verificationNote ?? null,
    turkishTranslator: row.turkishTranslator ?? null,
    translationSource: row.translationSource ?? null,
    translationSourceLanguage: row.translationSourceLanguage ?? null,
    translationTargetLanguage: row.translationTargetLanguage ?? null,
    translationNote: row.translationNote ?? null,
    turkishTranslationStatus: row.turkishTranslationStatus ?? 'NONE',
    turkishTranslatedAt: row.turkishTranslatedAt?.toISOString() ?? null,
    turkishReviewedAt: row.turkishReviewedAt?.toISOString() ?? null,
    translationVersion: row.translationVersion ?? 0,
    turkishTranslationModel: row.turkishTranslationModel ?? null,
    turkishTranslationWarnings: row.turkishTranslationWarnings ?? null,
    previousTurkishText: row.previousTurkishText ?? null,
    chapterNumber: row.chapterNumber ?? null,
    createdAt: row.createdAt?.toISOString() ?? null,
    ayahLinks: row.ayahLinks ?? [],
    surahNumber: row.surahNumber,
    surahName: row.surahName,
    ayahNumber: row.ayahNumber,
    themeId: row.themeId,
    theme: row.theme,
    pregnancyWeek: row.weekStart,
    weekEnd: row.weekEnd,
    priority: row.priority,
    tags: null,
    pregnancyDay: null,
    status: row.status,
    published: row.status === 'published',
    publishDate: row.publishedAt?.toISOString() ?? null,
    provider: row.provider,
    providerId: row.providerId,
    syncedAt: row.providerSyncedAt?.toISOString() ?? null,
    updatedAt: row.updatedAt.toISOString(),
  };
}

export function hadithListItem(row: HadithDetailSource) {
  const detail = hadithDetail(row);
  return {
    id: detail.id,
    type: detail.type,
    title: detail.title,
    body: detail.body,
    source: detail.source,
    collection: detail.collection,
    book: detail.book,
    hadithNumber: detail.hadithNumber,
    arabicText: detail.arabicText,
    englishText: detail.englishText,
    turkishText: detail.turkishText,
    translationSource: detail.translationSource,
    translationSourceLanguage: detail.translationSourceLanguage,
    grade: detail.grade,
    verified: detail.verified,
    turkishTranslationStatus: detail.turkishTranslationStatus,
    chapter: detail.chapter,
    chapterTitle: detail.chapterTitle,
    createdAt: detail.createdAt,
    updatedAt: detail.updatedAt,
    surahNumber: detail.surahNumber,
    ayahNumber: detail.ayahNumber,
    theme: detail.theme,
    pregnancyWeek: detail.pregnancyWeek,
    status: detail.status,
    published: detail.published,
    syncedAt: detail.syncedAt,
  };
}
