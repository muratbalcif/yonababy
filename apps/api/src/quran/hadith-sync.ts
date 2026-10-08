import { QuranFoundationError } from './quran-foundation.client.js';

export const HADITH_PROVIDER = 'QURAN_FOUNDATION';

export type ParsedHadith = {
  providerId: string;
  collection: string | null;
  bookNumber: string | null;
  chapterId: string | null;
  chapterTitle: string | null;
  hadithNumber: string | null;
  name: string | null;
  arabicText: string | null;
  body: string;
  textLanguage: string | null;
};

export type HadithPage = {
  hadiths: ParsedHadith[];
  rejected: number;
  page: number | null;
  limit: number | null;
  hasMore: boolean;
  language: string | null;
};

export type HadithWrite = ParsedHadith & {
  title: string;
  surahNumber: number;
  ayahNumber: number;
  sourceTitle: string;
  sourceReference: string;
  sourceOrganization: string | null;
};

export type HadithRecord = HadithWrite & {
  id: string;
  status: string;
  themeId: string | null;
  weekStart: number | null;
  weekEnd: number | null;
  priority: number;
  publishedAt: string | null;
  purpose: string | null;
};

export type HadithStore = {
  verseKeys(): Promise<string[]>;
  find(providerId: string): Promise<HadithRecord | null>;
  create(write: HadithWrite): Promise<HadithRecord>;
  updateProvider(id: string, write: HadithWrite): Promise<HadithRecord>;
};

export type HadithClient = {
  hadithPages(ayahKey: string, language: string): Promise<unknown[]>;
};

export type HadithSyncStats = {
  created: number;
  updated: number;
  unchanged: number;
  failed: number;
  ayahs: number;
};

export class HadithSyncError extends Error {
  constructor(message: string) {
    super(message);
  }
}

export function parseHadithPage(payload: unknown): HadithPage | null {
  const record = asRecord(payload);
  if (!record || !Array.isArray(record.hadiths)) {
    return null;
  }
  let rejected = 0;
  const hadiths: ParsedHadith[] = [];
  const language = text(record.language);
  for (const row of record.hadiths) {
    const parsed = parseHadith(row, language);
    if (parsed) {
      hadiths.push(parsed);
    } else {
      rejected += 1;
    }
  }
  return {
    hadiths,
    rejected,
    page: integer(record.page),
    limit: integer(record.limit),
    hasMore: record.has_more === true,
    language,
  };
}

export function hadithWrite(parsed: ParsedHadith, ayahKey: string): HadithWrite | null {
  const parts = ayahKey.split(':');
  const surahNumber = Number(parts[0]);
  const ayahNumber = Number(parts[1]);
  if (!Number.isInteger(surahNumber) || !Number.isInteger(ayahNumber) || surahNumber < 1 || ayahNumber < 1) {
    return null;
  }
  const title = parsed.name || (parsed.hadithNumber ? `Hadis ${parsed.hadithNumber}` : `Hadis ${parsed.providerId}`);
  const sourceTitle = parsed.name || parsed.collection || parsed.providerId;
  const sourceReference = parsed.hadithNumber || parsed.providerId;
  return {
    ...parsed,
    title,
    surahNumber,
    ayahNumber,
    sourceTitle,
    sourceReference,
    sourceOrganization: parsed.collection,
  };
}

export function contentProviderUpdate(write: HadithWrite): { title: string; body: string } {
  return { title: write.title, body: write.body };
}

export function metaProviderUpdate(write: HadithWrite): {
  arabicText: string | null;
  textLanguage: string | null;
  collection: string | null;
  bookNumber: string | null;
  chapterId: string | null;
  chapterTitle: string | null;
  hadithNumber: string | null;
} {
  return {
    arabicText: write.arabicText,
    textLanguage: write.textLanguage,
    collection: write.collection,
    bookNumber: write.bookNumber,
    chapterId: write.chapterId,
    chapterTitle: write.chapterTitle,
    hadithNumber: write.hadithNumber,
  };
}

export function sameProvider(current: HadithRecord, write: HadithWrite): boolean {
  return current.title === write.title
    && current.body === write.body
    && current.arabicText === write.arabicText
    && current.textLanguage === write.textLanguage
    && current.collection === write.collection
    && current.bookNumber === write.bookNumber
    && current.chapterId === write.chapterId
    && current.chapterTitle === write.chapterTitle
    && current.hadithNumber === write.hadithNumber
    && current.name === write.name;
}

export async function syncHadiths(client: HadithClient, store: HadithStore, language: string): Promise<HadithSyncStats> {
  const stats = emptyStats();
  const seen = new Set<string>();
  for (const ayahKey of await store.verseKeys()) {
    if (seen.has(ayahKey)) {
      continue;
    }
    seen.add(ayahKey);
    stats.ayahs += 1;
    await syncAyah(client, store, ayahKey, language, stats);
  }
  return stats;
}

export async function syncOneHadith(
  client: HadithClient,
  store: HadithStore,
  current: HadithRecord,
  language: string,
): Promise<HadithSyncStats> {
  if (!current.surahNumber || !current.ayahNumber) {
    throw new HadithSyncError('Bu hadisin ayet anahtarı yok.');
  }
  const ayahKey = `${current.surahNumber}:${current.ayahNumber}`;
  const stats = emptyStats();
  stats.ayahs = 1;
  let pages: unknown[];
  try {
    pages = await client.hadithPages(ayahKey, language);
  } catch {
    throw new HadithSyncError('Quran Foundation isteği tamamlanamadı.');
  }
  const match = findProvider(pages, current.providerId, ayahKey);
  if (!match) {
    throw new HadithSyncError('Kaynakta bu hadis bulunamadı.');
  }
  await applyWrite(store, match, stats);
  return stats;
}

async function syncAyah(
  client: HadithClient,
  store: HadithStore,
  ayahKey: string,
  language: string,
  stats: HadithSyncStats,
): Promise<void> {
  let pages: unknown[];
  try {
    pages = await client.hadithPages(ayahKey, language);
  } catch (error) {
    if (error instanceof QuranFoundationError) {
      throw error;
    }
    stats.failed += 1;
    return;
  }
  for (const payload of pages) {
    const page = parseHadithPage(payload);
    if (!page) {
      stats.failed += 1;
      continue;
    }
    stats.failed += page.rejected;
    for (const parsed of page.hadiths) {
      const write = hadithWrite(parsed, ayahKey);
      if (!write) {
        stats.failed += 1;
        continue;
      }
      try {
        await applyWrite(store, write, stats);
      } catch {
        stats.failed += 1;
      }
    }
  }
}

async function applyWrite(store: HadithStore, write: HadithWrite, stats: HadithSyncStats): Promise<void> {
  const existing = await store.find(write.providerId);
  if (!existing) {
    await store.create(write);
    stats.created += 1;
    return;
  }
  if (sameProvider(existing, write)) {
    stats.unchanged += 1;
    return;
  }
  await store.updateProvider(existing.id, write);
  stats.updated += 1;
}

function findProvider(pages: unknown[], providerId: string, ayahKey: string): HadithWrite | null {
  for (const payload of pages) {
    const page = parseHadithPage(payload);
    const parsed = page?.hadiths.find((row) => row.providerId === providerId);
    if (parsed) {
      return hadithWrite(parsed, ayahKey);
    }
  }
  return null;
}

function parseHadith(raw: unknown, responseLanguage: string | null): ParsedHadith | null {
  const record = asRecord(raw);
  const urn = integer(record?.urn);
  if (!record || urn === null) {
    return null;
  }
  const parts = Array.isArray(record.hadith) ? record.hadith : [];
  const texts = parts.flatMap((part) => {
    const row = asRecord(part);
    const body = text(row?.body);
    const lang = text(row?.lang);
    return body ? [{ body, lang, chapterTitle: text(row?.chapterTitle) }] : [];
  });
  const arabic = texts.find((part) => part.lang === 'ar') ?? null;
  const preferred = texts.find((part) => responseLanguage !== null && part.lang === responseLanguage)
    ?? texts.find((part) => part.lang === 'tr')
    ?? texts.find((part) => part.lang !== 'ar')
    ?? texts[0];
  if (!preferred) {
    return null;
  }
  const chapterTitle = preferred.chapterTitle || texts.find((part) => part.chapterTitle)?.chapterTitle || null;
  return {
    providerId: String(urn),
    collection: text(record.collection),
    bookNumber: text(record.bookNumber),
    chapterId: text(record.chapterId),
    chapterTitle,
    hadithNumber: text(record.hadithNumber),
    name: text(record.name),
    arabicText: arabic?.body ?? null,
    body: preferred.body,
    textLanguage: preferred.lang,
  };
}

function emptyStats(): HadithSyncStats {
  return { created: 0, updated: 0, unchanged: 0, failed: 0, ayahs: 0 };
}

function asRecord(value: unknown): Record<string, unknown> | null {
  return value !== null && typeof value === 'object' && !Array.isArray(value) ? value as Record<string, unknown> : null;
}

function text(value: unknown): string | null {
  if (typeof value !== 'string') {
    return null;
  }
  const trimmed = value.trim();
  return trimmed || null;
}

function integer(value: unknown): number | null {
  return typeof value === 'number' && Number.isInteger(value) && value > 0 ? value : null;
}
