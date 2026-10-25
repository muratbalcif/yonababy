import { describe, expect, it } from 'vitest';
import { publicSpiritItem, type SpiritCatalogRow } from '@yonababy/shared';
import { editorialPatch, hadithDetail, hadithListWhere, hadithPage, type HadithDetailSource } from './hadith-admin.js';
import { QuranFoundationError } from './quran-foundation.client.js';
import {
  HADITH_SYNC_STALE_MS,
  HadithSyncBusyError,
  enqueueHadithSync,
  runHadithSyncJob,
  type HadithJobStore,
  type HadithJobView,
} from './hadith-sync-job.js';
import {
  contentProviderUpdate,
  emptyErrorSummary,
  hadithWrite,
  metaProviderUpdate,
  hadithProviderId,
  parseHadithPage,
  syncHadiths,
  syncOneHadith,
  type HadithRecord,
  type HadithStore,
  type HadithWrite,
} from './hadith-sync.js';

const documented = {
  hadiths: [
    {
      urn: 201,
      collection: 'bukhari',
      bookNumber: '1',
      chapterId: '1',
      hadithNumber: '1',
      name: 'Sahih al-Bukhari',
      hadith: [
        {
          lang: 'en',
          chapterNumber: '1',
          chapterTitle: 'Revelation',
          body: 'Narrated Umar bin Al-Khattab:...',
          urn: 31,
          grades: [{ graded_by: 'Ahmad Muhammad Shakir', grade: 'Sahih' }],
        },
      ],
    },
  ],
  page: 1,
  limit: 4,
  has_more: false,
  language: 'en',
  direction: 'ltr',
};

function memory(keys: string[]) {
  const rows = new Map<string, HadithRecord>();
  const updates: string[] = [];
  const links: string[] = [];
  const store: HadithStore = {
    verseKeys: async () => keys,
    find: async (providerId) => rows.get(providerId) ?? null,
    create: async (write) => {
      const row = record(write, `id-${write.providerId}`);
      rows.set(write.providerId, row);
      return row;
    },
    updateProvider: async (id, write) => {
      const current = [...rows.values()].find((row) => row.id === id);
      if (!current) {
        throw new Error('missing');
      }
      updates.push(id);
      const next: HadithRecord = {
        ...current,
        title: write.title,
        body: write.body,
        arabicText: write.arabicText,
        englishText: write.englishText,
        textLanguage: write.textLanguage,
        chapterNumber: write.chapterNumber,
        grade: write.grade,
        gradeDetails: write.gradeDetails,
        collection: write.collection,
        bookNumber: write.bookNumber,
        chapterId: write.chapterId,
        chapterTitle: write.chapterTitle,
        hadithNumber: write.hadithNumber,
        name: write.name,
        sourceTitle: write.sourceTitle,
        sourceReference: write.sourceReference,
        sourceOrganization: write.sourceOrganization,
      };
      rows.set(current.providerId, next);
      return next;
    },
    link: async (providerId, ayahKey) => {
      links.push(`${providerId}@${ayahKey}`);
    },
  };
  return { rows, updates, links, store };
}

function record(write: HadithWrite, id: string, extra: Partial<HadithRecord> = {}): HadithRecord {
  return {
    ...write,
    id,
    status: 'draft',
    themeId: null,
    weekStart: null,
    weekEnd: null,
    priority: 0,
    publishedAt: null,
    purpose: null,
    turkishTranslator: null,
    translationSource: null,
    translationNote: null,
    ...extra,
  };
}

function client(pages: Record<string, unknown[]>, fail: string[] = []) {
  const calls: string[] = [];
  return {
    calls,
    hadithPages: async (ayahKey: string) => {
      calls.push(ayahKey);
      if (fail.includes(ayahKey)) {
        throw new Error('upstream');
      }
      return pages[ayahKey] ?? [{ hadiths: [], page: 1, limit: 10, has_more: false, language: 'en' }];
    },
  };
}

describe('Hadiths by Ayah', () => {
  it('parses the documented response and leaves missing narrator data out', () => {
    const page = parseHadithPage(documented);
    expect(page?.hasMore).toBe(false);
    expect(page?.language).toBe('en');
    expect(page?.hadiths[0]).toMatchObject({
      providerId: '201',
      collection: 'bukhari',
      bookNumber: '1',
      chapterId: '1',
      chapterTitle: 'Revelation',
      hadithNumber: '1',
      name: 'Sahih al-Bukhari',
      arabicText: null,
      textLanguage: 'en',
      body: 'Narrated Umar bin Al-Khattab:...',
      chapterNumber: '1',
      grade: 'Sahih',
      gradeDetails: [{ gradedBy: 'Ahmad Muhammad Shakir', grade: 'Sahih' }],
    });
    expect(parseHadithPage({ hadiths: [] })?.hadiths).toEqual([]);
    expect(parseHadithPage({ page: 1 })).toBeNull();
    const snake = parseHadithPage({
      hadiths: [{
        urn: '201',
        collection: 'bukhari',
        book_number: '1',
        chapter_id: '1',
        hadith_number: '1',
        name: 'Sahih al-Bukhari',
        hadith: [{ lang: 'en', chapter_title: 'Revelation', body: 'Narrated Umar bin Al-Khattab:...' }],
      }],
      has_more: false,
    });
    expect(snake?.hadiths[0]).toMatchObject({ providerId: '201', bookNumber: '1', chapterTitle: 'Revelation' });
  });

  it('reads a live hadith that keeps its urn on the language part', async () => {
    const live = {
      hadiths: [{
        collection: 'bukhari',
        bookNumber: '1',
        chapterId: '10010',
        hadithNumber: '12345',
        name: 'Bukhari',
        hadith: [
          { lang: 'en', chapterNumber: '1', chapterTitle: 'Revelation', urn: 11, body: 'english-body', grades: [{ graded_by: null, grade: 'Sahih' }] },
          { lang: 'ar', chapterNumber: '1', chapterTitle: 'arabic-title', urn: 22, body: 'arabic-body', grades: [{ graded_by: '', grade: 'grade-ar' }] },
        ],
      }],
      page: 1,
      limit: 5,
      has_more: false,
      language: 'ar',
      direction: 'rtl',
      navigation: { previous_verse: { verse_key: '1:1' } },
    };
    const page = parseHadithPage(live);
    expect(page?.rejected).toBe(0);
    expect(page?.hadiths[0]).toMatchObject({
      providerId: 'bukhari:1:12345',
      collection: 'bukhari',
      bookNumber: '1',
      chapterId: '10010',
      hadithNumber: '12345',
      arabicText: 'arabic-body',
      englishText: 'english-body',
      chapterNumber: '1',
      grade: 'Sahih',
    });
    expect(hadithProviderId(live.hadiths[0])).toBe('bukhari:1:12345');
    const box = memory(['1:1']);
    const stats = await syncHadiths(client({ '1:1': [live] }), box.store, 'tr');
    expect(stats).toMatchObject({ arabicSuccess: 1, translationSuccess: 0, translationMissing: 1, created: 1 });
    expect(box.rows.get('bukhari:1:12345')?.textLanguage).not.toBe('tr');
  });

  it('keeps a manual Turkish body when the provider response has no Turkish part', async () => {
    const box = memory(['1:1']);
    const live = {
      hadiths: [{
        collection: 'bukhari',
        bookNumber: '1',
        chapterId: '10010',
        hadithNumber: '12345',
        name: 'Bukhari',
        hadith: [
          { lang: 'en', body: 'english-body', grades: [] },
          { lang: 'ar', body: 'arabic-body', grades: [] },
        ],
      }],
      has_more: false,
      language: 'ar',
    };
    await syncHadiths(client({ '1:1': [live] }), box.store, 'ar');
    const current = box.rows.get('bukhari:1:12345');
    if (!current) {
      throw new Error('missing');
    }
    box.rows.set('bukhari:1:12345', {
      ...current,
      body: 'Elle yazılmış Türkçe.',
      textLanguage: 'tr',
      turkishTranslator: 'Editör',
      translationSource: 'Editör kaynağı',
    });
    const again = await syncHadiths(client({ '1:1': [live] }), box.store, 'ar');
    expect(again.translationMissing).toBe(1);
    expect(box.rows.get('bukhari:1:12345')).toMatchObject({
      body: 'Elle yazılmış Türkçe.',
      textLanguage: 'tr',
      turkishTranslator: 'Editör',
      translationSource: 'Editör kaynağı',
      arabicText: 'arabic-body',
    });
  });

  it('stores the ayah that returned the hadith and keeps a second sync from duplicating it', async () => {
    const box = memory(['2:286', '2:286']);
    const api = client({ '2:286': [documented] });
    const first = await syncHadiths(api, box.store, 'tr');
    const second = await syncHadiths(api, box.store, 'tr');
    expect(first).toMatchObject({ created: 1, updated: 0, unchanged: 0, failed: 0, ayahs: 1 });
    expect(second).toMatchObject({ created: 0, unchanged: 1, ayahs: 1 });
    expect(box.rows.size).toBe(1);
    expect(box.rows.get('201')).toMatchObject({ surahNumber: 2, ayahNumber: 286, status: 'draft' });
    expect(api.calls).toEqual(['2:286', '2:286']);
    expect(box.links).toEqual(['201@2:286', '201@2:286']);
  });

  it('updates provider text and keeps theme, week and published state', async () => {
    const box = memory(['2:286']);
    const api = client({ '2:286': [documented] });
    await syncHadiths(api, box.store, 'en');
    const current = box.rows.get('201');
    if (!current) {
      throw new Error('missing');
    }
    box.rows.set('201', { ...current, themeId: 'sabir', weekStart: 22, weekEnd: 22, priority: 8, status: 'published', publishedAt: '2026-10-08T00:00:00.000Z' });
    const changed = structuredClone(documented);
    changed.hadiths[0].hadith[0].body = 'Narrated Umar: a later wording.';
    const again = client({ '2:286': [changed] });
    const stats = await syncHadiths(again, box.store, 'en');
    expect(stats).toMatchObject({ created: 0, updated: 1, unchanged: 0 });
    expect(box.rows.get('201')).toMatchObject({
      body: 'Narrated Umar: a later wording.',
      themeId: 'sabir',
      weekStart: 22,
      priority: 8,
      status: 'published',
      publishedAt: '2026-10-08T00:00:00.000Z',
      surahNumber: 2,
      ayahNumber: 286,
    });
    expect(contentProviderUpdate(hadithWrite(parseHadithPage(changed)!.hadiths[0]!, '2:286')!)).toEqual({
      title: 'Sahih al-Bukhari',
      body: 'Narrated Umar: a later wording.',
    });
    expect(metaProviderUpdate(hadithWrite(parseHadithPage(changed)!.hadiths[0]!, '2:286')!)).not.toHaveProperty('themeId');
    expect(metaProviderUpdate(hadithWrite(parseHadithPage(changed)!.hadiths[0]!, '2:286')!)).not.toHaveProperty('weekStart');
  });

  it('does not publish a draft and shows a published hadith without verification or a source', () => {
    expect(publicSpiritItem(catalog({ status: 'draft' }))).toBeNull();
    expect(publicSpiritItem(catalog({ sources: [] }))?.type).toBe('hadis');
    expect(publicSpiritItem(catalog({}))?.type).toBe('hadis');
    expect(publicSpiritItem(catalog({ verified: false, translationApproved: false }))?.type).toBe('hadis');
  });

  it('pages and searches on the documented hadith fields', () => {
    expect(hadithPage(2, 20)).toEqual({ page: 2, limit: 20, skip: 20, take: 20 });
    expect(hadithPage(0, 500).limit).toBe(50);
    const where = JSON.stringify(hadithListWhere('201'));
    for (const field of ['body', 'title', 'arabicText', 'hadithNumber', 'collection', 'bookNumber', 'providerId']) {
      expect(where).toContain(field);
    }
    expect(Object.hasOwn(hadithListWhere(''), 'AND')).toBe(false);
    const filtered = JSON.stringify(hadithListWhere('', { collection: 'bukhari', verified: true, published: true, grade: 'Sahih' }));
    expect(filtered).toContain('bukhari');
    expect(filtered).toContain('Sahih');
    expect(filtered).toContain('published');
    expect(filtered).not.toContain('themeId');
  });

  it('shows an empty Turkish text and narrator when the response is English', () => {
    const parsed = parseHadithPage(documented)?.hadiths[0];
    const write = parsed ? hadithWrite(parsed, '2:286') : null;
    if (!write) {
      throw new Error('missing');
    }
    const detail = hadithDetail(source(write));
    expect(detail.turkishText).toBeNull();
    expect(detail.narrator).toBeNull();
    expect(detail.tags).toBeNull();
    expect(detail.pregnancyDay).toBeNull();
    expect(detail.collection).toBe('bukhari');
    expect(detail.ayahNumber).toBe(286);
    expect(detail.published).toBe(false);
    expect(detail.grade).toBe('Sahih');
    expect(detail.verified).toBe(false);
    const turkish = parseHadithPage({
      ...documented,
      language: 'tr',
      hadiths: [{
        ...documented.hadiths[0],
        hadith: [{ lang: 'tr', chapterTitle: 'Vahiy', body: 'Örnek gövde.', urn: 31, grades: [] }],
      }],
    });
    const turkishWrite = turkish ? hadithWrite(turkish.hadiths[0]!, '2:286') : null;
    expect(turkishWrite ? hadithDetail(source(turkishWrite)).turkishText : null).toBe('Örnek gövde.');
  });

  it('refreshes one hadith and leaves the row untouched when the source fails', async () => {
    const box = memory(['2:286']);
    await syncHadiths(client({ '2:286': [documented] }), box.store, 'en');
    const current = box.rows.get('201');
    if (!current) {
      throw new Error('missing');
    }
    const kept = { ...current, themeId: 'sabir', weekStart: 22, status: 'published' };
    box.rows.set('201', kept);
    const changed = structuredClone(documented);
    changed.hadiths[0].hadith[0].body = 'Narrated Umar: refreshed.';
    const refreshed = await syncOneHadith(client({ '2:286': [changed] }), box.store, kept, 'en');
    expect(refreshed.updated).toBe(1);
    expect(box.rows.get('201')).toMatchObject({ body: 'Narrated Umar: refreshed.', themeId: 'sabir', weekStart: 22, status: 'published' });
    await expect(syncOneHadith(client({}, ['2:286']), box.store, kept, 'en')).rejects.toThrow('tamamlanamadı');
    expect(box.updates).toEqual(['id-201']);
    expect(box.rows.get('201')?.themeId).toBe('sabir');
  });

  it('counts a failed ayah and keeps an earlier hadith', async () => {
    const box = memory(['2:286', '2:255']);
    const stats = await syncHadiths(client({ '2:255': [documented] }, ['2:286']), box.store, 'en');
    expect(stats.failed).toBe(1);
    expect(stats.created).toBe(1);
    expect(box.rows.get('201')?.ayahNumber).toBe(255);
  });

  it('keeps an editorial week patch away from provider columns', () => {
    expect(editorialPatch({ themeId: 'theme-1', weekStart: 22, weekEnd: 22, priority: 8 })).toEqual({
      themeId: 'theme-1',
      weekStart: 22,
      weekEnd: 22,
      priority: 8,
    });
    expect(editorialPatch({ priority: 3 })).toEqual({ priority: 3 });
    expect(() => editorialPatch({ weekStart: 8 })).toThrow('Hafta');
  });

  it('stops a failed token renewal and keeps the hadiths already stored', async () => {
    const box = memory(['2:286']);
    await syncHadiths(client({ '2:286': [documented] }), box.store, 'en');
    const kept = box.rows.get('201');
    await expect(syncHadiths({
      hadithPages: async () => {
        throw new QuranFoundationError(401);
      },
    }, box.store, 'en')).rejects.toBeInstanceOf(QuranFoundationError);
    expect(box.rows.get('201')).toEqual(kept);
    expect(box.updates).toEqual([]);
  });

  it('logs one line for the same provider failure and keeps the other ayahs', async () => {
    const logs: string[] = [];
    const stats = await syncHadiths({
      hadithPages: async (ayahKey) => {
        if (ayahKey === '1:2') {
          return [documented];
        }
        throw new QuranFoundationError(404, { code: 'NOT_FOUND', message: 'Verse not found' });
      },
    }, memory(['1:1', '1:2', '1:3']).store, 'tr', { log: (line) => logs.push(line) });
    expect(stats.failed).toBe(2);
    expect(stats.created).toBe(1);
    expect(stats.errorSummary).toMatchObject({ provider_error: 2, invalid_access_token: 0 });
    expect(logs.filter((line) => line.includes('status=404'))).toHaveLength(1);
    expect(logs.join('\n')).not.toContain('access_token');
  });

  it('queues 1373 ayahs and completes them outside the request', async () => {
    const keys = Array.from({ length: 1373 }, (_, index) => `${(index % 114) + 1}:${Math.floor(index / 114) + 1}`);
    const box = memory(keys);
    const book = jobBook();
    const logs: string[] = [];
    const progress: number[] = [];
    const queued = await enqueueHadithSync(book.store, 'actor-1', () => undefined);
    expect(queued).toEqual({ success: true, jobId: 'job-1', status: 'QUEUED' });
    await runHadithSyncJob({
      jobs: {
        ...book.store,
        save: async (id, patch) => {
          if (typeof patch.processed === 'number') {
            progress.push(patch.processed);
          }
          await book.store.save(id, patch);
        },
      },
      jobId: queued.jobId,
      store: box.store,
      client: client({}),
      language: 'tr',
      log: (line) => logs.push(line),
    });
    expect(book.rows[0]).toMatchObject({ status: 'COMPLETED', total: 1373, processed: 1373, failed: 0, inserted: 0 });
    expect(progress[0]).toBe(0);
    expect(progress.at(-1)).toBe(1373);
    expect(logs[0]).toBe('Hadith sync job started total=1373');
    expect(logs.some((line) => line.startsWith('Hadith sync completed'))).toBe(true);
    expect(logs.some((line) => line.startsWith('[HadithSync] ayah='))).toBe(false);
  });

  it('rejects a second sync while the first job is running', async () => {
    const book = jobBook();
    const first = await enqueueHadithSync(book.store, 'actor-1', () => undefined);
    await book.store.claim(first.jobId, new Date());
    await expect(enqueueHadithSync(book.store, 'actor-1', () => undefined)).rejects.toThrow('Yeni sync zaten çalışıyor.');
    expect(book.rows).toHaveLength(1);
  });

  it('releases a stale running job so another sync can start', async () => {
    const book = jobBook();
    const first = await enqueueHadithSync(book.store, 'actor-1', () => undefined);
    const stale = new Date(Date.now() - HADITH_SYNC_STALE_MS - 1000);
    await book.store.claim(first.jobId, stale);
    book.rows[0]!.updatedAt = stale;
    await book.store.failStale(new Date());
    expect(book.rows[0]?.status).toBe('FAILED');
    const next = await enqueueHadithSync(book.store, 'actor-1', () => undefined);
    expect(next.status).toBe('QUEUED');
    expect(next.jobId).not.toBe(first.jobId);
  });

  it('counts five hundred ayahs and does not duplicate them on a second sync', async () => {
    const keys = Array.from({ length: 500 }, (_, index) => `2:${index + 1}`);
    const pages: Record<string, unknown[]> = {};
    for (const key of keys) {
      const number = key.split(':')[1] ?? '1';
      pages[key] = [{
        hadiths: [{
          urn: Number(number),
          collection: 'bukhari',
          hadithNumber: number,
          name: 'Sahih al-Bukhari',
          hadith: [{ lang: 'ar', body: `metin ${number}`, grades: [{ graded_by: 'kaynak', grade: 'Sahih' }] }],
        }],
        has_more: false,
        language: 'ar',
      }];
    }
    const box = memory(keys);
    const first = await syncHadiths(client(pages), box.store, 'ar', { concurrency: 3 });
    expect(first).toMatchObject({ created: 500, updated: 0, failed: 0, ayahs: 500 });
    const second = await syncHadiths(client(pages), box.store, 'ar', { concurrency: 3 });
    expect(second).toMatchObject({ created: 0, updated: 0, unchanged: 500, failed: 0 });
    expect(box.rows.size).toBe(500);
    expect(box.links).toHaveLength(1000);
  });
});

function jobBook() {
  const rows: HadithJobView[] = [];
  const store: HadithJobStore = {
    create: async (actorId) => {
      if (rows.some((row) => row.status === 'QUEUED' || row.status === 'RUNNING')) {
        throw new HadithSyncBusyError();
      }
      const now = new Date();
      const row: HadithJobView = {
        id: `job-${rows.length + 1}`,
        status: 'QUEUED',
        startedAt: null,
        finishedAt: null,
        total: 0,
        processed: 0,
        inserted: 0,
        updated: 0,
        unchanged: 0,
        failed: 0,
        currentAyah: null,
        lastError: null,
        errorSummary: emptyErrorSummary(),
        arabicSuccess: 0,
        translationSuccess: 0,
        translationMissing: 0,
        createdBy: actorId,
        createdAt: now,
        updatedAt: now,
      };
      rows.push(row);
      return row;
    },
    read: async (id) => rows.find((row) => row.id === id) ?? null,
    findActive: async () => rows.find((row) => row.status === 'QUEUED' || row.status === 'RUNNING') ?? null,
    findLatest: async () => rows[rows.length - 1] ?? null,
    findCompleted: async () => [...rows].reverse().find((row) => row.status === 'COMPLETED') ?? null,
    claim: async (id, now) => {
      const row = rows.find((item) => item.id === id && item.status === 'QUEUED');
      if (!row) {
        return false;
      }
      row.status = 'RUNNING';
      row.startedAt = now;
      row.updatedAt = now;
      return true;
    },
    save: async (id, patch) => {
      const row = rows.find((item) => item.id === id);
      if (!row) {
        throw new Error('missing job');
      }
      Object.assign(row, patch, { updatedAt: new Date() });
    },
    failStale: async (now) => {
      for (const row of rows) {
        if (row.status === 'RUNNING' && now.getTime() - row.updatedAt.getTime() > HADITH_SYNC_STALE_MS) {
          row.status = 'FAILED';
          row.finishedAt = now;
          row.lastError = 'Eşitleme yarıda kaldı.';
          row.updatedAt = now;
        }
      }
    },
  };
  return { rows, store };
}

function source(write: HadithWrite): HadithDetailSource {
  return {
    id: 'id-201',
    title: write.title,
    body: write.body,
    status: 'draft',
    publishedAt: null,
    updatedAt: new Date('2026-10-08T00:00:00.000Z'),
    arabicText: write.arabicText,
    textLanguage: write.textLanguage,
    collection: write.collection,
    bookNumber: write.bookNumber,
    chapterId: write.chapterId,
    chapterTitle: write.chapterTitle,
    hadithNumber: write.hadithNumber,
    surahNumber: write.surahNumber,
    ayahNumber: write.ayahNumber,
    surahName: null,
    themeId: null,
    theme: null,
    weekStart: null,
    weekEnd: null,
    priority: 0,
    provider: 'QURAN_FOUNDATION',
    providerId: write.providerId,
    providerSyncedAt: new Date('2026-10-08T00:00:00.000Z'),
    sourceTitle: write.sourceTitle,
    sourceReference: write.sourceReference,
    grade: write.grade,
  };
}

function catalog(extra: Partial<SpiritCatalogRow>): SpiritCatalogRow {
  return {
    id: 'id-201',
    type: 'hadis',
    status: 'published',
    title: 'Sahih al-Bukhari',
    summary: null,
    body: 'Narrated Umar bin Al-Khattab:...',
    sources: [{ title: 'Sahih al-Bukhari', url: null, organization: 'bukhari', reference: '1' }],
    verified: true,
    translationApproved: true,
    ...extra,
  };
}
