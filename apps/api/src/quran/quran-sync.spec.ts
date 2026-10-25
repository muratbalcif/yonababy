import { describe, expect, it } from 'vitest';
import type { QuranFoundationClient } from './quran-foundation.client.js';
import { QuranFoundationError } from './quran-foundation.client.js';
import { importQuran, parseVerse, type QuranVerseRecord, type QuranVerseStore } from './quran-sync.js';

const translation = { id: 52, name: 'Elmalılı Hamdi Yazır', languageName: 'turkish' };
const arabic = 'فَإِنَّ مَعَ الْعُسْرِ يُسْرًا';

function verse(key: string, text = arabic) {
  return {
    verse_key: key,
    chapter_id: 94,
    verse_number: Number(key.split(':')[1]),
    text_uthmani: text,
    translations: [{ resource_id: 52, text: 'Şüphesiz güçlükle beraber bir kolaylık vardır.' }],
  };
}

function memoryStore() {
  const rows = new Map<string, QuranVerseRecord>();
  const store: QuranVerseStore = {
    async save(record) {
      const existed = rows.has(record.verseKey);
      rows.set(record.verseKey, record);
      return existed ? 'updated' : 'created';
    },
  };
  return { rows, store };
}

function source(verses: unknown[], failChapter = false) {
  return {
    chapters: async () => [{ number: 94, name: 'İnşirah' }],
    translations: async () => [translation],
    versesByChapter: async () => {
      if (failChapter) {
        throw new Error('upstream');
      }
      return verses;
    },
    sourceVersion: () => 'content-api-v4',
  } as unknown as QuranFoundationClient;
}

describe('Quran sync', () => {
  it('inserts a verse and updates it on the second run', async () => {
    const { rows, store } = memoryStore();
    const first = await importQuran(source([verse('94:5')]), store, { translationId: null, language: 'tr' }, () => undefined);
    expect(first).toMatchObject({ chaptersProcessed: 1, versesProcessed: 1, created: 1, updated: 0, failed: 0 });
    const second = await importQuran(source([verse('94:5')]), store, { translationId: 52, language: 'tr' }, () => undefined);
    expect(second).toMatchObject({ created: 0, updated: 1, failed: 0 });
    expect(rows.size).toBe(1);
    expect(rows.get('94:5')?.translationId).toBe(52);
  });

  it('rejects an invalid verse and keeps a valid one', async () => {
    const { rows, store } = memoryStore();
    const stats = await importQuran(
      source([verse('94:5'), verse('94:6', 'latin')]),
      store,
      { translationId: null, language: 'tr' },
      () => undefined,
    );
    expect(stats).toMatchObject({ versesProcessed: 2, created: 1, failed: 1 });
    expect(rows.has('94:5')).toBe(true);
    expect(rows.has('94:6')).toBe(false);
    expect(() => parseVerse({ verse_key: '' }, 'İnşirah', translation, 'content-api-v4')).toThrow(/doğrulanamadı/);
  });

  it('keeps saved verses when a later chapter request fails', async () => {
    const { rows, store } = memoryStore();
    await importQuran(source([verse('94:5')]), store, { translationId: null, language: 'tr' }, () => undefined);
    const failed = await importQuran(source([], true), store, { translationId: null, language: 'tr' }, () => undefined);
    expect(failed.failed).toBe(1);
    expect(failed.created).toBe(0);
    expect(rows.get('94:5')?.arabicText).toBe(arabic);
  });

  it('stops when access token renewal fails and keeps the saved verse', async () => {
    const { rows, store } = memoryStore();
    await importQuran(source([verse('94:5')]), store, { translationId: null, language: 'tr' }, () => undefined);
    const failing = {
      chapters: async () => {
        throw new QuranFoundationError(401);
      },
      translations: async () => [translation],
      versesByChapter: async () => [],
      sourceVersion: () => 'content-api-v4',
    } as unknown as QuranFoundationClient;
    await expect(importQuran(failing, store, { translationId: null, language: 'tr' }, () => undefined)).rejects.toBeInstanceOf(QuranFoundationError);
    expect(rows.size).toBe(1);
    expect(rows.get('94:5')?.arabicText).toBe(arabic);
  });
});
