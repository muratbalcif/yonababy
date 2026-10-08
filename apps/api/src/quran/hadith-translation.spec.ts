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
import { HadithTranslationService } from './hadith-translation.service.js';
import { ApiError } from '../common/api-error.js';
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

function provider(handler: (text: string, source: string, target: string) => Promise<string>) {
  const calls: Array<{ text: string; source: string; target: string }> = [];
  return {
    calls,
    translate: async (text: string, source: string, target: string) => {
      calls.push({ text, source, target });
      return handler(text, source, target);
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
    const fake = provider(async (text) => `Türkçe ${text.slice(0, 12)}`);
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
    expect(englishCall?.text).toBe(english);
    expect(englishCall?.text).not.toContain(arabic);
    expect(englishCall?.target).toBe('tr');
    expect(arabicCall?.text).toBe(arabic);
  });

  it('retries a temporary google error and fails an empty response without stopping the next row', async () => {
    const waits: number[] = [];
    let attempts = 0;
    const fake = provider(async () => {
      attempts += 1;
      if (attempts < 3) {
        throw new TranslationProviderError(429, 'rate_limit');
      }
      return 'Türkçe metin';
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
    const empty = provider(async () => '');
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
      throw new TranslationProviderError(400, 'INVALID_ARGUMENT', 'Request contains an invalid argument.');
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
    const fake = provider(async () => 'Türkçe');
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

  it('sends one google request per hadith', async () => {
    for (const count of [5, 25, 100, 500]) {
      const fake = provider(async (text) => `Türkçe ${text.slice(0, 8)}`);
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
      expect(fake.calls).toHaveLength(count);
      expect(fake.calls.every((call) => call.source === 'en' && call.target === 'tr')).toBe(true);
    }
  });

  it('stops after the current batch when the job is cancelled', async () => {
    let saved = 0;
    const stats = await runTranslationBatch({
      items: selectCandidates([row('1', 'NONE'), row('2', 'NONE'), row('3', 'NONE')], { limit: 3, languages }),
      provider: provider(async () => 'Türkçe'),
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
        const body = JSON.parse(String(init?.body)) as { contents: string[]; mimeType: string; sourceLanguageCode: string; targetLanguageCode: string };
        seen.push(...body.contents);
        expect(body.contents).toHaveLength(1);
        expect(body.mimeType).toBe('text/plain');
        expect(body.sourceLanguageCode).toBe('en');
        expect(body.targetLanguageCode).toBe('tr');
        expect(JSON.stringify(init?.headers)).toContain('secret-token');
        return new Response(JSON.stringify({ translations: [{ translatedText: 'Türkçe hadis' }] }), { status: 200 });
      }) as typeof fetch,
    });
    await expect(translator.translate(english, 'en', 'tr')).resolves.toBe('Türkçe hadis');
    expect(seen[0]).toBe(english);
    const failing = googleTranslator({
      projectId: 'project',
      location: 'global',
      accessToken: async () => 'secret-token',
      fetchImpl: (async () => new Response(JSON.stringify({
        error: { code: 400, status: 'INVALID_ARGUMENT', message: 'Text is required. Authorization: Bearer secret-token' },
      }), { status: 400 })) as typeof fetch,
    });
    await expect(failing.translate(english, 'en', 'tr')).rejects.toMatchObject({
      status: 400,
      errorType: 'INVALID_ARGUMENT',
    });
    await expect(failing.translate(english, 'en', 'tr')).rejects.not.toThrow(/secret-token/);
    try {
      await failing.translate(english, 'en', 'tr');
    } catch (error) {
      expect(error).toBeInstanceOf(TranslationProviderError);
      expect((error as TranslationProviderError).detail).toContain('Text is required.');
      expect((error as TranslationProviderError).detail).not.toContain('secret-token');
    }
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
    const fake = provider(async () => 'Türkçe metin');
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
    expect(fake.calls.map((call) => call.text)).toHaveLength(3);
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
    const fake = provider(async (text) => text.endsWith('3') ? '' : 'Türkçe');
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
      provider: provider(async () => 'Türkçe'),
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
    const fake = provider(async () => 'Türkçe');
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
    expect(fake.calls.map((call) => call.text)).toHaveLength(3);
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
    const fake = provider(async () => 'Türkçe');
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
    expect(fake.calls.map((call) => call.text)).toEqual(['Open report']);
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

  it('translates one hadith, keeps a failed row, and does not send finished rows again', async () => {
    const saved = await runTranslationBatch({
      items: selectCandidates([row('only', 'NONE')], { limit: 1, languages }),
      provider: provider(async () => 'Türkçe hadis'),
      batchSize: 50,
      concurrency: 1,
      save: async () => undefined,
      fail: async () => undefined,
      skip: async () => undefined,
    });
    expect(saved).toMatchObject({ translated: 1, failed: 0, processed: 1 });

    const statuses = new Map<string, string>();
    const source = Array.from({ length: 10 }, (_, index) => row(String(index + 1), 'NONE', {
      surahNumber: 1,
      ayahNumber: index + 1,
      englishText: `Report ${index + 1} of the prayer.`,
    }));
    const first = await runTranslationBatch({
      items: selectCandidates(source, { limit: 10, languages }),
      provider: provider(async (text) => {
        if (text.startsWith('Report 3 ')) {
          throw new TranslationProviderError(400, 'INVALID_ARGUMENT', 'Invalid text.');
        }
        return 'Türkçe';
      }),
      batchSize: 50,
      concurrency: 1,
      save: async (item) => {
        statuses.set(item.id, 'REVIEW_REQUIRED');
      },
      fail: async (item) => {
        statuses.set(item.id, 'FAILED');
      },
      skip: async () => undefined,
    });
    expect(first).toMatchObject({ translated: 9, failed: 1, processed: 10 });
    expect(first.lastError).toContain('INVALID_ARGUMENT');
    expect([...statuses.values()].filter((status) => status === 'REVIEW_REQUIRED')).toHaveLength(9);
    expect(statuses.get('3')).toBe('FAILED');

    const after = source.map((item) => ({ ...item, status: statuses.get(item.id) ?? item.status }));
    const second = selectCandidates(after, { limit: 10, languages });
    const again = provider(async () => 'Türkçe');
    const secondStats = await runTranslationBatch({
      items: second,
      provider: again,
      batchSize: 50,
      concurrency: 1,
      save: async () => undefined,
      fail: async () => undefined,
      skip: async () => undefined,
    });
    expect(second).toHaveLength(0);
    expect(again.calls).toHaveLength(0);
    expect(secondStats.translated).toBe(0);
    expect(selectCandidates(after, { limit: 10, retranslate: true, languages }).some((item) => item.id === '3')).toBe(true);
    expect(selectCandidates([row('approved', 'APPROVED')], { limit: 1, languages })).toHaveLength(0);
    expect(selectCandidates([row('approved', 'APPROVED')], { limit: 1, retranslate: true, languages })).toHaveLength(0);
  });

  it('skips completed rows when the process stops before the fifth hadith', async () => {
    const source = [1, 2, 3, 4, 5, 6].map((ayah) => row(String(ayah), 'NONE', { surahNumber: 1, ayahNumber: ayah }));
    const state = new Map(source.map((item) => [item.id, item.status]));
    let saved = 0;
    await runTranslationBatch({
      items: selectCandidates(source, { limit: 6, languages }),
      provider: provider(async () => 'Türkçe'),
      batchSize: 1,
      concurrency: 1,
      shouldStop: () => saved >= 4,
      save: async (item) => {
        state.set(item.id, 'REVIEW_REQUIRED');
        saved += 1;
      },
      fail: async (item) => {
        state.set(item.id, 'FAILED');
      },
      skip: async () => undefined,
    });
    const current = source.map((item) => ({ ...item, status: state.get(item.id) ?? 'NONE' }));
    expect(selectCandidates(current, { limit: 6, languages }).map((item) => item.id)).toEqual(['5', '6']);
    expect(selectCandidates([{ ...source[0]!, status: 'APPROVED' }], { limit: 1, languages })).toHaveLength(0);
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
    expect(publicSpiritItem(base)?.turkishText).toBe('Türkçe');
    expect(publicSpiritItem({ ...base, translationApproved: true })?.turkishText).toBe('Türkçe');
    expect(publicSpiritItem({ ...base, type: 'dua', translationApproved: false })?.body).toBe('Türkçe');
  });

  it('resets only failed rows so the next sync takes those none rows', async () => {
    const rows = [
      ...Array.from({ length: 74 }, (_, index) => row(`review-${index}`, 'REVIEW_REQUIRED')),
      row('approved', 'APPROVED'),
      ...Array.from({ length: 878 }, (_, index) => row(`failed-${String(index).padStart(4, '0')}`, 'FAILED')),
    ];
    expect(selectCandidates(rows, { limit: 1000, languages })).toHaveLength(0);
    const reset = rows.map((item) => (item.status === 'FAILED' ? { ...item, status: 'NONE' } : item));
    expect(reset.filter((item) => item.status === 'NONE')).toHaveLength(878);
    expect(reset.filter((item) => item.status === 'REVIEW_REQUIRED')).toHaveLength(74);
    expect(reset.filter((item) => item.status === 'APPROVED')).toHaveLength(1);
    const selected = selectCandidates(reset, { limit: 1000, languages });
    expect(selected).toHaveLength(878);
    expect(selected.every((item) => item.id.startsWith('failed-'))).toBe(true);
    const seen: string[] = [];
    const state = new Map(selected.map((item) => [item.id, 'NONE']));
    const sample = selected.slice(0, 3);
    await runTranslationBatch({
      items: sample,
      provider: {
        translate: async (text) => {
          if (text && sample[2] && seen.length === 2) {
            throw new TranslationProviderError(400, 'INVALID_ARGUMENT', 'Invalid text.');
          }
          return `Türkçe ${text.slice(0, 8)}`;
        },
      },
      batchSize: 1,
      concurrency: 1,
      claim: async (item) => {
        if (state.get(item.id) !== 'NONE') {
          return false;
        }
        state.set(item.id, 'TRANSLATING');
        return true;
      },
      save: async (item) => {
        seen.push(item.id);
        state.set(item.id, 'REVIEW_REQUIRED');
      },
      fail: async (item) => {
        seen.push(item.id);
        state.set(item.id, 'FAILED');
      },
      skip: async () => undefined,
    });
    expect(seen).toEqual([sample[0]!.id, sample[1]!.id, sample[2]!.id]);
    expect(state.get(sample[0]!.id)).toBe('REVIEW_REQUIRED');
    expect(state.get(sample[1]!.id)).toBe('REVIEW_REQUIRED');
    expect(state.get(sample[2]!.id)).toBe('FAILED');
    const again = reset.map((item) => ({ ...item, status: state.get(item.id) ?? item.status }));
    const next = selectCandidates(again, { limit: 1000, languages });
    expect(next.some((item) => item.status === 'REVIEW_REQUIRED' || item.status === 'APPROVED' || item.status === 'FAILED')).toBe(false);
    expect(next).toHaveLength(875);

    const updates: Array<{ where: Record<string, unknown>; data: Record<string, unknown> }> = [];
    const service = new HadithTranslationService({
      staffPermission: { findMany: async () => [{ permission: 'content.edit' }] },
      userRole: { findMany: async () => [] },
      spiritMeta: {
        updateMany: async (input: { where: Record<string, unknown>; data: Record<string, unknown> }) => {
          updates.push(input);
          return { count: 878 };
        },
      },
    } as unknown as PrismaService);
    await expect(service.retryFailed('00000000-0000-4000-8000-000000000001')).resolves.toEqual({ success: true, reset: 878 });
    expect(updates[0]?.where).toMatchObject({
      provider: 'QURAN_FOUNDATION',
      content: { type: 'hadis' },
      turkishTranslationStatus: 'FAILED',
    });
    expect(updates[0]?.data).toEqual({ turkishTranslationStatus: 'NONE', turkishTranslationWarnings: null });
  });

  it('approves every waiting turkish translation and leaves publication closed', async () => {
    const updates: Array<{ where: Record<string, unknown>; data: Record<string, unknown> }> = [];
    const prisma = {
      staffPermission: { findMany: async () => [{ permission: 'content.approve' }] },
      userRole: { findMany: async () => [] },
      spiritMeta: {
        updateMany: async (input: { where: Record<string, unknown>; data: Record<string, unknown> }) => {
          updates.push(input);
          return { count: 4 };
        },
      },
    };
    const service = new HadithTranslationService(prisma as unknown as PrismaService);
    const actorId = '00000000-0000-4000-8000-000000000001';
    await expect(service.approveAll(actorId)).resolves.toEqual({ approved: 4 });
    expect(updates[0]?.where).toMatchObject({
      provider: 'QURAN_FOUNDATION',
      textLanguage: 'tr',
      turkishTranslationStatus: { in: ['REVIEW_REQUIRED', 'TRANSLATED'] },
      content: { type: 'hadis', body: { not: '' } },
    });
    expect(updates[0]?.data.turkishTranslationStatus).toBe('APPROVED');
    expect(updates[0]?.data.turkishReviewedBy).toBe(actorId);
    expect(updates[0]?.data.turkishReviewedAt).toBeInstanceOf(Date);
    expect(updates[0]?.data).not.toHaveProperty('verifiedAt');

    const blocked = new HadithTranslationService({
      staffPermission: { findMany: async () => [] },
      userRole: { findMany: async () => [] },
      spiritMeta: { updateMany: async () => ({ count: 9 }) },
    } as unknown as PrismaService);
    await expect(blocked.approveAll(actorId)).rejects.toBeInstanceOf(ApiError);
  });
});
