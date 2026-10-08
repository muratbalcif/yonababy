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
    const open = selectCandidates(rows.filter((item) => item.id.startsWith('rejected') || item.id === 'manual' || item.id === '0000'), { limit: 10, languages });
    expect(open.map((item) => item.id)).toEqual(['0000', 'rejected-0', 'rejected-1', 'rejected-2', 'rejected-3', 'rejected-4']);
    expect(open[0]?.sourceLanguage).toBe('en');
    expect(open.slice(1).every((item) => item.fallback && item.sourceLanguage === 'ar')).toBe(true);
    expect(selectCandidates(rows, { limit: 20, force: true, confirm: true, languages }).some((item) => item.verified && item.status === 'APPROVED')).toBe(false);
    expect(selectCandidates([row('manual', 'NONE', { translationSource: 'MANUAL' })], { limit: 1, force: true, confirm: true, languages })).toHaveLength(1);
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
    expect(fake.calls.map((call) => call.source)).toEqual(['en', 'ar']);
    expect(fake.calls[0]?.texts[0]).toBe(english);
    expect(fake.calls[0]?.texts[0]).not.toContain(arabic);
    expect(fake.calls[0]?.target).toBe('tr');
    expect(fake.calls[1]?.texts).toEqual([arabic]);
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
      items: selectCandidates([row('one', 'NONE'), row('two', 'REJECTED')], { limit: 10, languages }),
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

  it('does not call google again when the source hash is unchanged', async () => {
    const fake = provider(async (texts) => texts);
    const stats = await runTranslationBatch({
      items: selectCandidates([
        row('same', 'REVIEW_REQUIRED', { sourceHash: hashPlain(english) }),
      ], { limit: 1, force: true, languages }),
      provider: fake,
      batchSize: 50,
      concurrency: 1,
      save: async () => {
        throw new Error('Aynı kaynak yeniden çevrilmemeli.');
      },
      fail: async () => undefined,
      skip: async () => undefined,
    });
    expect(fake.calls).toHaveLength(0);
    expect(stats).toMatchObject({ skipped: 1, translated: 0 });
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
