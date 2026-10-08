import { describe, expect, it } from 'vitest';
import { publicSpiritItem, type SpiritCatalogRow } from '@yonababy/shared';
import {
  canApproveTranslation,
  hashPlain,
  manualTurkishMeta,
  plainTextFromHtml,
  runTranslationBatch,
  selectCandidates,
  translationInput,
  translationSourceFor,
  TranslationProviderError,
  type TranslationCandidate,
} from './hadith-translation.js';
import { googleTranslator } from './hadith-translation-google.js';
import { PrismaTranslationJobStore, TranslationSyncBusyError } from './hadith-translation-job.js';
import type { PrismaService } from '../prisma/prisma.service.js';

const arabic = 'بِسْمِ اللَّهِ';
const english = "'A'isha reported: The Messenger of Allah (ﷺ) sent a man in charge of an expedition and he would recite for his Companions during their prayer.";
const languages = { sourceLanguage: 'en', targetLanguage: 'tr', fallbackLanguage: 'ar' };

type CandidateInput = Omit<TranslationCandidate, 'sourceText' | 'sourceLanguage' | 'targetLanguage' | 'fallback'>;

function row(id: string, status: string, extra: Partial<CandidateInput> = {}): CandidateInput {
  return {
    id,
    arabicText: arabic,
    englishText: `<p>${english}</p>`,
    status,
    contentStatus: 'draft',
    verified: false,
    sourceHash: null,
    translationSource: null,
    translationVersion: 0,
    surahNumber: null,
    ayahNumber: null,
    body: '',
    ...extra,
  };
}

function provider(handler: (texts: string[], source: string, target: string) => Promise<string[]>) {
  const calls: Array<{ texts: string[]; source: string; target: string }> = [];
  return {
    calls,
    translate: async (text: string, source: string, target: string) => (await handler([text], source, target))[0] ?? '',
    translateBatch: async (texts: string[], source: string, target: string) => {
      calls.push({ texts, source, target });
      return handler(texts, source, target);
    },
  };
}

describe('hadith google translation', () => {
  it('strips presentation html and translates the english source', () => {
    const html = `<p>\n${english}\n</p>`;
    expect(plainTextFromHtml(html)).toBe(english);
    expect(plainTextFromHtml(html)).not.toContain('<p>');
    const input = translationInput({ englishText: html, arabicText: arabic }, languages);
    expect(input).toMatchObject({ language: 'en', fallback: false, text: english });
    expect(translationSourceFor(false)).toBe('GOOGLE_TRANSLATION');
  });

  it('marks an empty english source as an arabic fallback', () => {
    for (const englishText of [null, '', '   ', '<p></p>']) {
      const input = translationInput({ englishText, arabicText: `<p>${arabic}</p>` }, languages);
      expect(input).toMatchObject({ language: 'ar', fallback: true, text: arabic });
    }
    expect(translationSourceFor(true)).toBe('GOOGLE_TRANSLATION_FALLBACK');
    expect(translationInput({ englishText: null, arabicText: '   ' }, languages)).toBeNull();
  });

  it('keeps the stored english html out of the translation input', () => {
    const selected = selectCandidates([row('aisha', 'NONE')], { limit: 1, languages });
    expect(selected[0]?.englishText).toContain('<p>');
    expect(selected[0]?.sourceText).toBe(english);
    expect(selected[0]?.arabicText).toBe(arabic);
  });

  it('selects english rows before fallback and leaves protected rows out', () => {
    const rows = [
      ...Array.from({ length: 500 }, (_, index) => row(String(index).padStart(4, '0'), 'NONE')),
      ...Array.from({ length: 10 }, (_, index) => row(`approved-${index}`, 'APPROVED', { sourceHash: hashPlain(english), verified: true })),
      ...Array.from({ length: 10 }, (_, index) => row(`translated-${index}`, 'TRANSLATED')),
      ...Array.from({ length: 5 }, (_, index) => row(`review-${index}`, 'REVIEW_REQUIRED')),
      ...Array.from({ length: 5 }, (_, index) => row(`rejected-${index}`, 'REJECTED', { englishText: null })),
      row('manual', 'NONE', { translationSource: 'MANUAL' }),
      row('empty', 'NONE', { englishText: null, arabicText: '   ' }),
    ];
    const selected = selectCandidates(rows, { limit: 500, languages });
    expect(selected).toHaveLength(500);
    expect(selected.every((item) => item.status === 'NONE' && item.fallback === false)).toBe(true);
    expect(selectCandidates(rows, { limit: 20, retranslate: true, languages }).some((item) => item.status === 'APPROVED')).toBe(false);
    expect(selectCandidates([row('manual', 'NONE', { translationSource: 'MANUAL' })], { limit: 1, languages })).toHaveLength(0);
    expect(selectCandidates([row('rejected', 'REJECTED')], { limit: 1, languages })).toHaveLength(0);
    expect(selectCandidates([row('rejected', 'REJECTED')], { limit: 1, retranslate: true, languages })).toHaveLength(1);
  });

  it('sends plain english to the provider and counts an arabic fallback separately', async () => {
    const fake = provider(async (texts) => texts.map((text) => `Türkçe ${text.slice(0, 12)}`));
    const stats = await runTranslationBatch({
      items: selectCandidates([
        row('en', 'NONE'),
        row('ar', 'NONE', { englishText: null }),
      ], { limit: 10, languages }),
      provider: fake,
      batchSize: 50,
      concurrency: 2,
      save: async () => undefined,
      fail: async () => undefined,
      skip: async () => undefined,
    });
    expect(stats).toMatchObject({ translated: 2, fallback: 1, failed: 0 });
    const englishCall = fake.calls.find((call) => call.source === 'en');
    const arabicCall = fake.calls.find((call) => call.source === 'ar');
    expect(englishCall?.texts[0]).toBe(english);
    expect(englishCall?.texts[0]).not.toContain(arabic);
    expect(englishCall?.target).toBe('tr');
    expect(arabicCall?.texts).toEqual([arabic]);
  });

  it('retries a temporary google error and fails an empty response without stopping the next row', async () => {
    const waits: number[] = [];
    let attempts = 0;
    const fake = provider(async (texts) => {
      attempts += 1;
      if (attempts < 3) {
        throw new TranslationProviderError(429, 'rate_limit');
      }
      return texts.map(() => 'Türkçe metin');
    });
    const stats = await runTranslationBatch({
      items: selectCandidates([row('one', 'NONE'), row('two', 'NONE', { englishText: 'Umar reported the prayer.' })], { limit: 10, languages }),
      provider: fake,
      batchSize: 50,
      concurrency: 2,
      sleep: async (ms) => {
        waits.push(ms);
      },
      save: async () => undefined,
      fail: async () => undefined,
      skip: async () => undefined,
    });
    expect(waits).toEqual([5000, 15000]);
    expect(stats.translated).toBe(2);
    const empty = provider(async () => ['']);
    const failed = await runTranslationBatch({
      items: selectCandidates([row('blank', 'NONE')], { limit: 1, languages }),
      provider: empty,
      batchSize: 50,
      concurrency: 1,
      save: async () => {
        throw new Error('Boş çeviri kaydedilmemeli.');
      },
      fail: async () => undefined,
      skip: async () => undefined,
    });
    expect(failed).toMatchObject({ translated: 0, failed: 1 });
    let called = 0;
    const permanent = provider(async () => {
      called += 1;
      throw new TranslationProviderError(400, 'invalid');
    });
    await runTranslationBatch({
      items: selectCandidates([row('bad', 'NONE')], { limit: 1, languages }),
      provider: permanent,
      batchSize: 10,
      concurrency: 1,
      sleep: async () => undefined,
      save: async () => undefined,
      fail: async () => undefined,
      skip: async () => undefined,
    });
    expect(called).toBe(1);
  });

  it('does not select a translated row for a normal sync', async () => {
    const fake = provider(async (texts) => texts.map(() => 'Türkçe'));
    const selected = selectCandidates([
      row('same', 'REVIEW_REQUIRED', { sourceHash: hashPlain(english) }),
    ], { limit: 1, languages });
    const stats = await runTranslationBatch({
      items: selected,
      provider: fake,
      batchSize: 50,
      concurrency: 1,
      save: async () => undefined,
      fail: async () => undefined,
      skip: async () => undefined,
    });
    expect(selected).toHaveLength(0);
    expect(fake.calls).toHaveLength(0);
    expect(stats).toMatchObject({ translated: 0, total: 0 });
  });

  it('processes 5, 25, 100 and 500 rows in batches of 50', async () => {
    for (const count of [5, 25, 100, 500]) {
      const fake = provider(async (texts) => texts.map((text) => `Türkçe ${text.slice(0, 8)}`));
      const stats = await runTranslationBatch({
        items: selectCandidates(Array.from({ length: count }, (_, index) => row(String(index), 'NONE')), { limit: count, languages }),
        provider: fake,
        batchSize: 50,
        concurrency: 2,
        save: async () => undefined,
        fail: async () => undefined,
        skip: async () => undefined,
      });
      expect(stats.translated).toBe(count);
      expect(fake.calls).toHaveLength(Math.ceil(count / 50));
      expect(fake.calls.every((call) => call.texts.length <= 50 && call.source === 'en' && call.target === 'tr')).toBe(true);
    }
  });

  it('stops after the current batch when the job is cancelled', async () => {
    let saved = 0;
    const stats = await runTranslationBatch({
      items: selectCandidates([row('1', 'NONE'), row('2', 'NONE'), row('3', 'NONE')], { limit: 3, languages }),
      provider: provider(async (texts) => texts.map(() => 'Türkçe')),
      batchSize: 1,
      concurrency: 1,
      shouldStop: () => saved >= 1,
      save: async () => {
        saved += 1;
      },
      fail: async () => undefined,
      skip: async () => undefined,
    });
    expect(stats.translated).toBe(1);
    expect(saved).toBe(1);
  });

  it('reads only the translated text from a google response', async () => {
    const seen: string[] = [];
    const translator = googleTranslator({
      projectId: 'project',
      location: 'global',
      accessToken: async () => 'secret-token',
      fetchImpl: (async (_url: string, init?: RequestInit) => {
        const body = JSON.parse(String(init?.body)) as { contents: string[]; sourceLanguageCode: string; targetLanguageCode: string };
        seen.push(...body.contents);
        expect(body.sourceLanguageCode).toBe('en');
        expect(body.targetLanguageCode).toBe('tr');
        expect(JSON.stringify(init?.headers)).toContain('secret-token');
        return new Response(JSON.stringify({ translations: [{ translatedText: 'Türkçe hadis' }] }), { status: 200 });
      }) as typeof fetch,
    });
    await expect(translator.translateBatch?.([english], 'en', 'tr')).resolves.toEqual(['Türkçe hadis']);
    expect(seen[0]).toBe(english);
    const failing = googleTranslator({
      projectId: 'project',
      location: 'global',
      accessToken: async () => 'secret-token',
      fetchImpl: (async () => new Response(JSON.stringify({ error: { status: 'PERMISSION_DENIED' } }), { status: 403 })) as typeof fetch,
    });
    await expect(failing.translateBatch?.([english], 'en', 'tr')).rejects.toThrow('Çeviri isteği tamamlanamadı.');
    await expect(failing.translateBatch?.([english], 'en', 'tr')).rejects.not.toThrow(/secret-token/);
  });

  it('translates only NONE rows and leaves review, rejected, failed and approved rows', async () => {
    const rows = [
      ...Array.from({ length: 7 }, (_, index) => row(`review-${index}`, 'REVIEW_REQUIRED', { surahNumber: 1, ayahNumber: index + 1 })),
      ...Array.from({ length: 3 }, (_, index) => row(`none-${index}`, 'NONE', { surahNumber: 2, ayahNumber: index + 1 })),
      row('failed', 'FAILED', { surahNumber: 3, ayahNumber: 1 }),
      row('rejected', 'REJECTED', { surahNumber: 3, ayahNumber: 2 }),
      row('approved', 'APPROVED', { surahNumber: 3, ayahNumber: 3 }),
    ];
    const selected = selectCandidates(rows, { limit: 500, languages });
    const fake = provider(async (texts) => texts.map(() => 'Türkçe metin'));
    const stats = await runTranslationBatch({
      items: selected,
      provider: fake,
      batchSize: 50,
      concurrency: 1,
      save: async () => undefined,
      fail: async () => undefined,
      skip: async () => undefined,
    });
    expect(selected.map((item) => item.id)).toEqual(['none-0', 'none-1', 'none-2']);
    expect(stats).toMatchObject({ total: 3, translated: 3, failed: 0 });
    expect(fake.calls.flatMap((call) => call.texts)).toHaveLength(3);
  });

  it('finishes an all-reviewed selection without calling google', async () => {
    const selected = selectCandidates(
      Array.from({ length: 10 }, (_, index) => row(`review-${index}`, 'REVIEW_REQUIRED')),
      { limit: 500, languages },
    );
    const fake = provider(async () => {
      throw new Error('Google çağrılmamalı.');
    });
    const stats = await runTranslationBatch({
      items: selected,
      provider: fake,
      batchSize: 50,
      concurrency: 1,
      save: async () => undefined,
      fail: async () => undefined,
      skip: async () => undefined,
    });
    expect(stats).toMatchObject({ total: 0, translated: 0, processed: 0, failed: 0 });
    expect(stats.total - stats.processed).toBe(0);
    expect(fake.calls).toHaveLength(0);
  });

  it('keeps going when one row fails and writes each success before the next batch', async () => {
    const items = selectCandidates(
      [1, 2, 3, 4, 5].map((ayah) => row(String(ayah), 'NONE', { surahNumber: 1, ayahNumber: ayah, englishText: `Report ${ayah}` })),
      { limit: 5, languages },
    );
    const order: string[] = [];
    const fake = provider(async (texts) => texts.map((text) => text.endsWith('3') ? '' : 'Türkçe'));
    const stats = await runTranslationBatch({
      items,
      provider: fake,
      batchSize: 1,
      concurrency: 1,
      save: async (item) => {
        order.push(`save:${item.id}`);
      },
      fail: async (item) => {
        order.push(`fail:${item.id}`);
      },
      skip: async () => undefined,
    });
    expect(stats).toMatchObject({ translated: 4, failed: 1, processed: 5 });
    expect(order).toEqual(['save:1', 'save:2', 'fail:3', 'save:4', 'save:5']);
  });

  it('resumes after a crash from the first untranslated row', async () => {
    const source = [1, 2, 3, 4, 5].map((ayah) => row(String(ayah), 'NONE', { surahNumber: 1, ayahNumber: ayah }));
    const state = new Map(source.map((item) => [item.id, item.status]));
    const current = () => source.map((item) => ({ ...item, status: state.get(item.id) ?? 'NONE' }));
    let stop = false;
    await runTranslationBatch({
      items: selectCandidates(current(), { limit: 5, languages }),
      provider: provider(async () => ['Türkçe']),
      batchSize: 1,
      concurrency: 1,
      shouldStop: () => stop,
      save: async (item) => {
        state.set(item.id, 'REVIEW_REQUIRED');
        if (item.id === '2') {
          stop = true;
        }
      },
      fail: async (item) => {
        state.set(item.id, 'FAILED');
      },
      skip: async () => undefined,
    });
    const next = selectCandidates(current(), { limit: 5, languages });
    expect([...state.entries()].filter(([, status]) => status === 'REVIEW_REQUIRED').map(([id]) => id)).toEqual(['1', '2']);
    expect(next.map((item) => item.id)).toEqual(['3', '4', '5']);
    const fake = provider(async (texts) => texts.map(() => 'Türkçe'));
    const stats = await runTranslationBatch({
      items: next,
      provider: fake,
      batchSize: 50,
      concurrency: 1,
      save: async (item) => {
        state.set(item.id, 'REVIEW_REQUIRED');
      },
      fail: async () => undefined,
      skip: async () => undefined,
    });
    expect(stats.translated).toBe(3);
    expect(fake.calls.flatMap((call) => call.texts)).toHaveLength(3);
    expect(selectCandidates(current(), { limit: 5, languages })).toHaveLength(0);
  });

  it('orders rows by surah, ayah and id', () => {
    const selected = selectCandidates([
      row('c', 'NONE', { surahNumber: 2, ayahNumber: 1 }),
      row('a', 'NONE', { surahNumber: 1, ayahNumber: 2 }),
      row('b', 'NONE', { surahNumber: 1, ayahNumber: 1 }),
      row('later', 'NONE', { surahNumber: 1, ayahNumber: 1 }),
    ], { limit: 10, languages });
    expect(selected.map((item) => item.id)).toEqual(['b', 'later', 'a', 'c']);
  });

  it('does not send a row another worker already claimed', async () => {
    const fake = provider(async (texts) => texts.map(() => 'Türkçe'));
    const stats = await runTranslationBatch({
      items: selectCandidates([
        row('taken', 'NONE', { englishText: 'Taken report' }),
        row('open', 'NONE', { englishText: 'Open report' }),
      ], { limit: 2, languages }),
      provider: fake,
      batchSize: 50,
      concurrency: 1,
      claim: async (item) => item.id !== 'taken',
      save: async () => undefined,
      fail: async () => undefined,
      skip: async () => undefined,
    });
    expect(stats).toMatchObject({ translated: 1, skipped: 1 });
    expect(fake.calls.flatMap((call) => call.texts)).toEqual(['Open report']);
  });

  it('returns conflict when a second translation job is created', async () => {
    const rows: Array<Record<string, unknown>> = [];
    const store = new PrismaTranslationJobStore({
      $transaction: async (work: (tx: unknown) => Promise<unknown>) => work({
        hadithTranslationJob: {
          findFirst: async () => rows.find((row) => row.status === 'QUEUED' || row.status === 'RUNNING') ?? null,
          create: async ({ data }: { data: Record<string, unknown> }) => {
            const row = {
              total: 0,
              processed: 0,
              translated: 0,
              fallback: 0,
              skipped: 0,
              failed: 0,
              retryCount: 0,
              totalInputTokens: 0,
              totalOutputTokens: 0,
              estimatedCost: 0,
              startedAt: null,
              finishedAt: null,
              lastError: null,
              createdAt: new Date(),
              updatedAt: new Date(),
              ...data,
            };
            rows.push(row);
            return row;
          },
        },
      }),
    } as unknown as PrismaService);
    const first = await store.create({ actorId: '00000000-0000-4000-8000-000000000001', batchSize: 50, concurrency: 2, itemLimit: 10 });
    expect(first.status).toBe('QUEUED');
    await expect(store.create({ actorId: '00000000-0000-4000-8000-000000000001', batchSize: 50, concurrency: 2, itemLimit: 10 })).rejects.toBeInstanceOf(TranslationSyncBusyError);
  });

  it('keeps approval and the public catalog gate', () => {
    expect(canApproveTranslation('REVIEW_REQUIRED')).toBe(true);
    expect(canApproveTranslation('APPROVED')).toBe(false);
    expect(manualTurkishMeta({})).toMatchObject({ translationSource: 'MANUAL', turkishTranslationStatus: 'REVIEW_REQUIRED' });
    const base: SpiritCatalogRow = {
      id: '1',
      type: 'hadis',
      status: 'published',
      title: 'Hadis',
      summary: null,
      body: 'Türkçe',
      sources: [{ title: 'Kaynak', url: null, organization: null, reference: '1' }],
      verified: true,
      translationApproved: false,
    };
    expect(publicSpiritItem(base)).toBeNull();
    expect(publicSpiritItem({ ...base, translationApproved: true })?.turkishText).toBe('Türkçe');
    expect(publicSpiritItem({ ...base, type: 'dua', translationApproved: false })?.body).toBe('Türkçe');
  });
});
