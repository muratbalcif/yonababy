import { arabicScriptIssues } from '@yonababy/shared';
import {
  QuranFoundationClient,
  QuranFoundationError,
  type QuranTranslationResource,
} from './quran-foundation.client.js';

export type QuranVerseRecord = {
  verseKey: string;
  chapterNumber: number;
  verseNumber: number;
  chapterName: string | null;
  arabicText: string;
  translationText: string;
  translationId: number;
  translationName: string;
  source: 'quran-foundation';
  sourceVersion: string;
  rawPayload: Record<string, unknown>;
};

export type QuranVerseStore = {
  save(record: QuranVerseRecord): Promise<'created' | 'updated'>;
};

export type QuranSyncStats = {
  chaptersProcessed: number;
  versesProcessed: number;
  created: number;
  updated: number;
  failed: number;
};

export class QuranSyncError extends Error {
  constructor(message: string) {
    super(message);
  }
}

export function selectTranslation(
  resources: QuranTranslationResource[],
  configuredId: number | null,
  language: string,
): QuranTranslationResource {
  if (configuredId !== null) {
    const chosen = resources.find((resource) => resource.id === configuredId);
    if (!chosen) {
      throw new QuranSyncError('QF_TRANSLATION_ID listelenen mealler arasında yok.');
    }
    return chosen;
  }
  const matches = resources.filter((resource) => languageMatches(resource.languageName, language));
  const only = matches[0];
  if (matches.length === 1 && only) {
    return only;
  }
  if (matches.length === 0) {
    throw new QuranSyncError('Seçilen dilde meal bulunamadı. QF_TRANSLATION_ID yazın.');
  }
  const listed = matches.map((resource) => `${resource.id} ${resource.name}`).join(', ');
  throw new QuranSyncError(`Birden fazla meal var. QF_TRANSLATION_ID seçin: ${listed}`);
}

export function parseVerse(
  raw: unknown,
  chapterName: string | null,
  translation: QuranTranslationResource,
  sourceVersion: string,
): QuranVerseRecord {
  const record = asRecord(raw);
  const verseKey = text(record?.verse_key);
  const parts = verseKey.split(':');
  const chapterNumber = Number(parts[0]);
  const verseNumber = Number(parts[1]);
  const arabicText = text(record?.text_uthmani);
  const translationRow = translationOf(record?.translations, translation.id);
  const translationText = stripMarkup(translationRow?.text ?? '');
  if (!/^\d+:\d+$/.test(verseKey) || chapterNumber < 1 || verseNumber < 1 || arabicScriptIssues(arabicText) || !translationText) {
    throw new QuranSyncError(`Ayet doğrulanamadı: ${verseKey || 'anahtar yok'}`);
  }
  return {
    verseKey,
    chapterNumber,
    verseNumber,
    chapterName,
    arabicText,
    translationText,
    translationId: translation.id,
    translationName: translation.name,
    source: 'quran-foundation',
    sourceVersion,
    rawPayload: {
      verse_key: verseKey,
      chapter_id: record?.chapter_id ?? chapterNumber,
      verse_number: verseNumber,
      text_uthmani: arabicText,
      translation: { id: translation.id, name: translation.name, text: translationText },
    },
  };
}

export async function importQuran(
  client: QuranFoundationClient,
  store: QuranVerseStore,
  options: { translationId: number | null; language: string },
  log: (message: string) => void,
): Promise<QuranSyncStats> {
  const stats: QuranSyncStats = { chaptersProcessed: 0, versesProcessed: 0, created: 0, updated: 0, failed: 0 };
  log('Quran sync started');
  log('Fetching chapters');
  const chapters = await client.chapters();
  const translation = selectTranslation(await client.translations(), options.translationId, options.language);
  log('Fetching verses');
  for (const chapter of chapters) {
    log(`Processing chapter ${chapter.number}`);
    try {
      const verses = await client.versesByChapter(chapter.number, translation.id);
      stats.chaptersProcessed += 1;
      for (const verse of verses) {
        stats.versesProcessed += 1;
        try {
          const record = parseVerse(verse, chapter.name, translation, client.sourceVersion());
          const result = await store.save(record);
          stats[result] += 1;
        } catch (error) {
          stats.failed += 1;
          log(error instanceof QuranSyncError ? error.message : `Ayet yazılamadı: ${chapter.number}`);
        }
      }
    } catch (error) {
      if (error instanceof QuranFoundationError) {
        throw error;
      }
      stats.failed += 1;
      log(`Chapter failed ${chapter.number}`);
    }
  }
  log('Quran sync completed');
  log(`Created: ${stats.created}`);
  log(`Updated: ${stats.updated}`);
  log(`Failed: ${stats.failed}`);
  return stats;
}

function languageMatches(name: string, language: string): boolean {
  const value = name.trim().toLocaleLowerCase('tr');
  const wanted = language.trim().toLocaleLowerCase('tr');
  if (wanted === 'tr') {
    return value === 'tr' || value === 'turkish' || value === 'türkçe';
  }
  return value === wanted;
}

function translationOf(value: unknown, translationId: number): { text: string } | null {
  if (!Array.isArray(value)) {
    return null;
  }
  const match = value.find((item) => {
    const row = asRecord(item);
    return row?.resource_id === translationId || row?.id === translationId;
  }) ?? value[0];
  const textValue = text(asRecord(match)?.text);
  return textValue ? { text: textValue } : null;
}

function stripMarkup(value: string): string {
  return value
    .replace(/<[^>]+>/g, '')
    .replace(/&quot;/g, '"')
    .replace(/&#39;/g, "'")
    .replace(/&amp;/g, '&')
    .replace(/\s+/g, ' ')
    .trim();
}

function asRecord(value: unknown): Record<string, unknown> | null {
  return value !== null && typeof value === 'object' && !Array.isArray(value) ? value as Record<string, unknown> : null;
}

function text(value: unknown): string {
  return typeof value === 'string' ? value.trim() : '';
}
