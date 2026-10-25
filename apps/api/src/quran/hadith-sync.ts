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
  englishText: string | null;
  body: string;
  textLanguage: string | null;
  chapterNumber: string | null;
  grade: string | null;
  gradeDetails: Array<{ gradedBy: string; grade: string }>;
  providerTurkish: boolean;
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
  turkishTranslator: string | null;
  translationSource: string | null;
  translationNote: string | null;
};

export type HadithStore = {
  verseKeys(): Promise<string[]>;
  find(providerId: string): Promise<HadithRecord | null>;
  create(write: HadithWrite): Promise<HadithRecord>;
  updateProvider(id: string, write: HadithWrite): Promise<HadithRecord>;
  link?(providerId: string, ayahKey: string): Promise<void>;
};

export type HadithClient = {
  hadithPages(ayahKey: string, language: string): Promise<unknown[]>;
};

export type HadithErrorSummary = {
  invalid_access_token: number;
  rate_limited: number;
  provider_error: number;
  parse_error: number;
  database_error: number;
};

export type HadithSyncStats = {
  created: number;
  updated: number;
  unchanged: number;
  failed: number;
  ayahs: number;
  processed: number;
  lastError: string | null;
  errorSummary: HadithErrorSummary;
  arabicSuccess: number;
  translationSuccess: number;
  translationMissing: number;
};

export type HadithSyncProgress = HadithSyncStats & { currentAyah: string };

export type HadithSyncOptions = {
  concurrency?: number;
  chunkSize?: number;
  onProgress?: (progress: HadithSyncProgress) => Promise<void>;
  log?: (line: string) => void;
};

export const HADITH_TRANSLATION_SOURCE = 'Quran Foundation';
export const HADITH_SYNC_CONCURRENCY = 3;
export const HADITH_SYNC_CHUNK = 50;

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
    hasMore: record.has_more === true || record.hasMore === true,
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
  englishText: string | null;
  textLanguage: string | null;
  collection: string | null;
  bookNumber: string | null;
  chapterId: string | null;
  chapterTitle: string | null;
  hadithNumber: string | null;
  chapterNumber: string | null;
  grade: string | null;
  gradeDetails: Array<{ gradedBy: string; grade: string }>;
} {
  return {
    arabicText: write.arabicText,
    englishText: write.englishText,
    textLanguage: write.textLanguage,
    collection: write.collection,
    bookNumber: write.bookNumber,
    chapterId: write.chapterId,
    chapterTitle: write.chapterTitle,
    hadithNumber: write.hadithNumber,
    chapterNumber: write.chapterNumber,
    grade: write.grade,
    gradeDetails: write.gradeDetails,
  };
}

export function sameProvider(current: HadithRecord, write: HadithWrite): boolean {
  return current.title === write.title
    && current.body === write.body
    && current.arabicText === write.arabicText
    && current.englishText === write.englishText
    && current.textLanguage === write.textLanguage
    && current.collection === write.collection
    && current.bookNumber === write.bookNumber
    && current.chapterId === write.chapterId
    && current.chapterTitle === write.chapterTitle
    && current.hadithNumber === write.hadithNumber
    && current.chapterNumber === write.chapterNumber
    && current.grade === write.grade
    && current.name === write.name;
}

export async function syncHadiths(
  client: HadithClient,
  store: HadithStore,
  language: string,
  options: HadithSyncOptions = {},
): Promise<HadithSyncStats> {
  const stats = emptyStats();
  const keys = [...new Set(await store.verseKeys())];
  stats.ayahs = keys.length;
  const concurrency = options.concurrency ?? HADITH_SYNC_CONCURRENCY;
  const chunkSize = options.chunkSize ?? HADITH_SYNC_CHUNK;
  const logged = new Set<string>();
  let stopped = false;
  await options.onProgress?.(snapshot(stats, ''));
  for (let offset = 0; offset < keys.length && !stopped; offset += chunkSize) {
    const chunk = keys.slice(offset, offset + chunkSize);
    const currentAyah = chunk[chunk.length - 1] ?? '';
    try {
      await mapPool(chunk, concurrency, async (ayahKey) => {
        if (stopped) {
          return;
        }
        try {
          await syncAyah(client, store, ayahKey, language, stats, options.log, logged);
        } catch (error) {
          stopped = true;
          throw error;
        }
      });
    } catch (error) {
      await options.onProgress?.(snapshot(stats, currentAyah));
      throw error;
    }
    await options.onProgress?.(snapshot(stats, currentAyah));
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
    pages = await client.hadithPages(ayahKey, 'tr');
    void language;
  } catch (error) {
    if (error instanceof QuranFoundationError) {
      throw error;
    }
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
  log: ((line: string) => void) | undefined,
  logged: Set<string>,
): Promise<void> {
  let pages: unknown[];
  try {
    pages = await client.hadithPages(ayahKey, 'tr');
  } catch (error) {
    noteFailure(stats, ayahKey, error, log, logged);
    stats.processed += 1;
    if (isAuthFailure(error)) {
      throw error;
    }
    return;
  }
  void language;
  const merged = new Map<string, HadithWrite>();
  for (const payload of pages) {
    const page = parseHadithPage(payload);
    if (!page) {
      noteFailure(stats, ayahKey, parseFailure(payload), log, logged);
      continue;
    }
    if (page.rejected > 0) {
      noteFailure(stats, ayahKey, parseFailure(payload, 'invalid_hadith_item'), log, logged, page.rejected);
    }
    for (const parsed of page.hadiths) {
      const write = hadithWrite(parsed, ayahKey);
      if (!write) {
        noteFailure(stats, ayahKey, parseFailure(payload), log, logged);
        continue;
      }
      const previous = merged.get(write.providerId);
      merged.set(write.providerId, previous ? mergeHadithWrite(previous, write) : write);
    }
  }
  for (const write of merged.values()) {
    try {
      await applyWrite(store, write, stats);
    } catch {
      noteFailure(stats, ayahKey, databaseFailure(), log, logged);
    }
  }
  stats.processed += 1;
}

function mergeHadithWrite(left: HadithWrite, right: HadithWrite): HadithWrite {
  const turkish = left.textLanguage === 'tr' ? left : right.textLanguage === 'tr' ? right : null;
  const english = left.textLanguage === 'en' ? left : right.textLanguage === 'en' ? right : null;
  const chosen = turkish ?? english ?? right;
  return {
    ...left,
    arabicText: right.arabicText ?? left.arabicText,
    englishText: right.englishText ?? left.englishText,
    body: chosen.body,
    textLanguage: chosen.textLanguage,
    title: chosen.title,
    grade: right.grade ?? left.grade,
    gradeDetails: right.gradeDetails.length > 0 ? right.gradeDetails : left.gradeDetails,
    chapterNumber: right.chapterNumber ?? left.chapterNumber,
    chapterTitle: right.chapterTitle ?? left.chapterTitle,
    collection: right.collection ?? left.collection,
    bookNumber: right.bookNumber ?? left.bookNumber,
    chapterId: right.chapterId ?? left.chapterId,
    hadithNumber: right.hadithNumber ?? left.hadithNumber,
    name: right.name ?? left.name,
    sourceTitle: right.sourceTitle || left.sourceTitle,
    sourceReference: right.sourceReference || left.sourceReference,
    sourceOrganization: right.sourceOrganization ?? left.sourceOrganization,
    surahNumber: left.surahNumber,
    ayahNumber: left.ayahNumber,
    providerTurkish: left.providerTurkish || right.providerTurkish,
  };
}

async function applyWrite(store: HadithStore, write: HadithWrite, stats: HadithSyncStats): Promise<void> {
  const existing = await store.find(write.providerId);
  const next = existing && manualTurkish(existing) ? keepManualTurkish(existing, write) : write;
  noteTranslation(stats, write);
  if (!existing) {
    await store.create(next);
    stats.created += 1;
  } else if (sameProvider(existing, next)) {
    stats.unchanged += 1;
  } else {
    await store.updateProvider(existing.id, next);
    stats.updated += 1;
  }
  await store.link?.(next.providerId, `${next.surahNumber}:${next.ayahNumber}`);
}

function noteTranslation(stats: HadithSyncStats, write: HadithWrite): void {
  if (write.arabicText) {
    stats.arabicSuccess += 1;
  }
  if (write.providerTurkish) {
    stats.translationSuccess += 1;
  } else if (write.arabicText) {
    stats.translationMissing += 1;
  }
}

function manualTurkish(existing: HadithRecord): boolean {
  const providerOwned = existing.translationSource === HADITH_TRANSLATION_SOURCE
    && !existing.turkishTranslator
    && !existing.translationNote;
  if (providerOwned) {
    return false;
  }
  return existing.textLanguage === 'tr' || Boolean(existing.turkishTranslator || existing.translationSource || existing.translationNote);
}

function keepManualTurkish(existing: HadithRecord, write: HadithWrite): HadithWrite {
  return {
    ...write,
    title: existing.title,
    body: existing.body,
    textLanguage: existing.textLanguage,
    providerTurkish: false,
  };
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
  const providerId = record ? hadithProviderId(record) : null;
  if (!record || providerId === null) {
    return null;
  }
  const parts = Array.isArray(record.hadith) ? record.hadith : [];
  const texts = parts.flatMap((part) => {
    const row = asRecord(part);
    const body = text(row?.body);
    const lang = text(row?.lang);
    const chapterTitle = text(row?.chapterTitle) ?? text(row?.chapter_title);
    const chapterNumber = text(row?.chapterNumber) ?? text(row?.chapter_number);
    return body ? [{ body, lang, chapterTitle, chapterNumber }] : [];
  });
  const gradeDetails = parts.flatMap((part) => {
    const grades = asRecord(part)?.grades;
    if (!Array.isArray(grades)) {
      return [];
    }
    return grades.flatMap((item) => {
      const gradeRow = asRecord(item);
      const grade = text(gradeRow?.grade);
      if (!grade) {
        return [];
      }
      return [{ gradedBy: text(gradeRow?.graded_by) ?? text(gradeRow?.gradedBy) ?? '', grade }];
    });
  });
  const arabic = texts.find((part) => part.lang === 'ar') ?? null;
  const english = texts.find((part) => part.lang === 'en') ?? null;
  const turkish = texts.find((part) => part.lang === 'tr') ?? null;
  const preferred = turkish ?? english ?? texts.find((part) => responseLanguage !== null && part.lang === responseLanguage) ?? texts[0];
  if (!preferred) {
    return null;
  }
  const chapterTitle = preferred.chapterTitle || texts.find((part) => part.chapterTitle)?.chapterTitle || null;
  return {
    providerId,
    collection: text(record.collection),
    bookNumber: text(record.bookNumber ?? record.book_number),
    chapterId: text(record.chapterId ?? record.chapter_id),
    chapterTitle,
    hadithNumber: text(record.hadithNumber ?? record.hadith_number),
    name: text(record.name),
    arabicText: arabic?.body ?? null,
    englishText: english?.body ?? null,
    body: preferred.body,
    textLanguage: preferred.lang,
    chapterNumber: texts.find((part) => part.chapterNumber)?.chapterNumber ?? null,
    grade: gradeDetails[0]?.grade ?? null,
    gradeDetails,
    providerTurkish: turkish !== null,
  };
}

function emptyStats(): HadithSyncStats {
  return {
    created: 0,
    updated: 0,
    unchanged: 0,
    failed: 0,
    ayahs: 0,
    processed: 0,
    lastError: null,
    errorSummary: emptyErrorSummary(),
    arabicSuccess: 0,
    translationSuccess: 0,
    translationMissing: 0,
  };
}

export function emptyErrorSummary(): HadithErrorSummary {
  return {
    invalid_access_token: 0,
    rate_limited: 0,
    provider_error: 0,
    parse_error: 0,
    database_error: 0,
  };
}

function snapshot(stats: HadithSyncStats, currentAyah: string): HadithSyncProgress {
  return { ...stats, errorSummary: { ...stats.errorSummary }, currentAyah };
}

async function mapPool<T>(items: T[], limit: number, worker: (item: T) => Promise<void>): Promise<void> {
  if (items.length === 0) {
    return;
  }
  let index = 0;
  const workers = Array.from({ length: Math.min(Math.max(limit, 1), items.length) }, async () => {
    while (index < items.length) {
      const current = index;
      index += 1;
      const item = items[current];
      if (item !== undefined) {
        await worker(item);
      }
    }
  });
  await Promise.all(workers);
}

function noteFailure(
  stats: HadithSyncStats,
  ayahKey: string,
  error: unknown,
  log: ((line: string) => void) | undefined,
  logged: Set<string>,
  count = 1,
): void {
  const kind = failureKind(error);
  stats.failed += count;
  stats.errorSummary[kind] += count;
  stats.lastError = failureMessage(error);
  const status = error instanceof QuranFoundationError ? error.status : error instanceof HadithParseError ? 200 : 0;
  const code = error instanceof HadithParseError ? error.reason : error instanceof QuranFoundationError ? error.code || kind : kind;
  const requestId = error instanceof QuranFoundationError ? error.requestId : '';
  const key = `${kind}:${status}:${code}`;
  if (!log || logged.has(key)) {
    return;
  }
  logged.add(key);
  const keys = error instanceof HadithParseError && error.keys ? ` keys=${error.keys}` : '';
  log(`[HadithSync] ayah=${ayahKey} provider=${HADITH_PROVIDER} status=${status || '-'} code=${code} requestId=${requestId || '-'} message=${stats.lastError ?? '-'}${keys}`);
}

function failureKind(error: unknown): keyof HadithErrorSummary {
  if (error instanceof HadithParseError) {
    return 'parse_error';
  }
  if (error instanceof HadithDatabaseError) {
    return 'database_error';
  }
  if (error instanceof QuranFoundationError) {
    if (error.status === 401 || error.code === 'invalid_access_token' || error.code === 'invalid_token') {
      return 'invalid_access_token';
    }
    if (error.status === 429 || error.code === 'rate_limit_exceeded') {
      return 'rate_limited';
    }
  }
  return 'provider_error';
}

function isAuthFailure(error: unknown): boolean {
  return error instanceof QuranFoundationError && failureKind(error) === 'invalid_access_token';
}

function failureMessage(error: unknown): string {
  if (error instanceof HadithDatabaseError || error instanceof HadithParseError || error instanceof QuranFoundationError) {
    return error.message;
  }
  if (error instanceof Error && error.message && !/bearer|access_token|client_secret|authorization/i.test(error.message)) {
    return error.message.slice(0, 180);
  }
  return 'Quran Foundation isteği başarısız oldu.';
}

function parseFailure(payload: unknown, reason?: ParseReason): HadithParseError {
  return new HadithParseError(reason ?? parseReason(payload), payloadKeys(payload));
}

type ParseReason = 'invalid_response' | 'empty_response' | 'unexpected_schema' | 'missing_hadith_array' | 'invalid_hadith_item';

function parseReason(payload: unknown): ParseReason {
  if (payload === null || payload === undefined) {
    return 'empty_response';
  }
  const record = asRecord(payload);
  if (!record) {
    return 'invalid_response';
  }
  if (!Object.hasOwn(record, 'hadiths')) {
    return 'unexpected_schema';
  }
  if (!Array.isArray(record.hadiths)) {
    return 'missing_hadith_array';
  }
  return 'invalid_hadith_item';
}

export function hadithProviderId(record: Record<string, unknown>): string | null {
  const urn = identifier(record.urn);
  if (urn) {
    return urn;
  }
  const collection = text(record.collection);
  const hadithNumber = text(record.hadithNumber ?? record.hadith_number);
  if (collection && hadithNumber) {
    return `${collection}:${text(record.bookNumber ?? record.book_number) ?? ''}:${hadithNumber}`;
  }
  const parts = Array.isArray(record.hadith) ? record.hadith : [];
  for (const part of parts) {
    const partUrn = identifier(asRecord(part)?.urn);
    if (partUrn) {
      return partUrn;
    }
  }
  return null;
}

function databaseFailure(): HadithDatabaseError {
  return new HadithDatabaseError();
}

class HadithParseError extends Error {
  constructor(readonly reason: ParseReason, readonly keys: string) {
    super('Hadis cevabı okunamadı.');
  }
}

class HadithDatabaseError extends Error {
  constructor() {
    super('Hadis kaydı yazılamadı.');
  }
}

function payloadKeys(payload: unknown): string {
  const record = asRecord(payload);
  if (!record) {
    return Array.isArray(payload) ? 'array' : typeof payload;
  }
  return Object.keys(record).filter((key) => /^[A-Za-z0-9_]{1,40}$/.test(key)).slice(0, 8).join(',');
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

function identifier(value: unknown): string | null {
  if (typeof value === 'number' && Number.isInteger(value) && value > 0) {
    return String(value);
  }
  return typeof value === 'string' && /^[1-9]\d{0,17}$/.test(value) ? value : null;
}
