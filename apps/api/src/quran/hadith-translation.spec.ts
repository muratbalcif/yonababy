import { describe, expect, it } from 'vitest';
import { publicSpiritItem, type SpiritCatalogRow } from '@yonababy/shared';
import { canApproveTranslation, hashArabic, manualTurkishMeta, parseTranslationPayload, reviewTranslation, runTranslationBatch, selectCandidates, translateWithRetry, TranslationProviderError, type TranslationCandidate, type TranslationDraft } from './hadith-translation.js';
import { openAiTranslator } from './hadith-translation-openai.js';

const arabic = 'بِسْمِ اللَّهِ';

function row(id: string, status: string, extra: Partial<TranslationCandidate> = {}): TranslationCandidate {
  return {
    id,
    arabicText: arabic,
    status,
    contentStatus: 'draft',
    verified: false,
    sourceHash: null,
    translationVersion: 0,
    body: '',
    ...extra,
  };
}

function draft(translation: string, extra: Partial<TranslationDraft> = {}): TranslationDraft {
  return { translation, confidence: 0.9, warnings: [], inputTokens: 12, outputTokens: 8, ...extra };
}

describe('hadith translation batch', () => {
  it('selects 500 eligible rows and leaves approved, translated and empty arabic out', () => {
    const rows = [
      ...Array.from({ length: 500 }, (_, index) => row(String(index).padStart(4, '0'), 'NONE')),
      ...Array.from({ length: 10 }, (_, index) => row(`a${index}`, 'APPROVED', { sourceHash: hashArabic(arabic), body: 'Onaylı çeviri.' })),
      ...Array.from({ length: 10 }, (_, index) => row(`t${index}`, 'TRANSLATED')),
      ...Array.from({ length: 5 }, (_, index) => row(`r${index}`, 'REJECTED')),
      row('empty', 'NONE', { arabicText: '   ' }),
    ];
    const selected = selectCandidates(rows, { limit: 500 });
    expect(selected).toHaveLength(500);
    expect(selected.every((item) => item.status === 'NONE')).toBe(true);
    expect(selected.some((item) => item.arabicText.trim() === '')).toBe(false);
    const open = selectCandidates(rows.filter((item) => item.status !== 'NONE' || item.id === '0000'), { limit: 500 });
    expect(open.map((item) => item.status).sort()).toEqual(['NONE', 'REJECTED', 'REJECTED', 'REJECTED', 'REJECTED', 'REJECTED']);
  });

  it('orders verified unpublished rows before rejected rows', () => {
    const selected = selectCandidates([
      row('rejected', 'REJECTED', { verified: true, contentStatus: 'draft' }),
      row('published', 'NONE', { verified: true, contentStatus: 'published' }),
      row('fresh', 'NONE', { verified: true, contentStatus: 'draft' }),
      row('later', 'NONE', { verified: false, contentStatus: 'draft' }),
    ], { limit: 10 });
    expect(selected.map((item) => item.id)).toEqual(['fresh', 'rejected', 'published', 'later']);
  });

  it('does not send an approved unchanged text again', async () => {
    const approved = row('kept', 'APPROVED', { sourceHash: hashArabic(arabic), body: 'Onaylı çeviri.' });
    expect(selectCandidates([approved], { limit: 10, force: true, confirm: true })).toEqual([]);
    const calls: string[] = [];
    const stats = await runTranslationBatch({
      items: [approved],
      provider: { translate: async (text) => { calls.push(text); return draft('Yeni çeviri.'); } },
      batchSize: 25,
      concurrency: 2,
      sleep: async () => undefined,
      save: async () => undefined,
      fail: async () => undefined,
      skip: async () => undefined,
    });
    expect(stats).toMatchObject({ skipped: 1, translated: 0 });
    expect(calls).toEqual([]);
  });

  it('retries transient failures and then keeps a bad response failed', async () => {
    const waits: number[] = [];
    let attempts = 0;
    const result = await translateWithRetry({
      translate: async () => {
        attempts += 1;
        if (attempts < 3) {
          throw new TranslationProviderError(429, 'rate_limit');
        }
        return draft('Allah rahmet etsin.');
      },
    }, arabic, async (ms) => { waits.push(ms); });
    expect(result.attempts).toBe(3);
    expect(waits).toEqual([5_000, 15_000]);
    await expect(translateWithRetry({
      translate: async () => { throw new TranslationProviderError(400, 'bad_request'); },
    }, arabic, async () => undefined)).rejects.toBeInstanceOf(TranslationProviderError);
    expect(reviewTranslation(arabic, draft('')).status).toBe('FAILED');
    expect(reviewTranslation(arabic, draft('{ "translation": "x" }')).status).toBe('FAILED');
    expect(reviewTranslation(arabic, draft('Narrated the prophet said')).status).toBe('FAILED');
    expect(parseTranslationPayload('not-json')).toBeNull();
    expect(reviewTranslation(arabic, draft('Allah rahmet etsin. Bu hadis şunu anlatır.')).warnings.length).toBeGreaterThan(0);
  });

  it('counts success, skip and failure for 500 rows and stops when cancelled', async () => {
    let calls = 0;
    const stats = await runTranslationBatch({
      items: Array.from({ length: 500 }, (_, index) => row(String(index), 'NONE', { arabicText: index < 20 ? 'latin' : arabic })),
      provider: {
        translate: async () => {
          calls += 1;
          if (calls > 470) {
            throw new TranslationProviderError(500, 'http_500');
          }
          return draft('Allah rahmet etsin.', { inputTokens: 10, outputTokens: 5 });
        },
      },
      batchSize: 25,
      concurrency: 1,
      sleep: async () => undefined,
      save: async () => undefined,
      fail: async () => undefined,
      skip: async () => undefined,
    });
    expect(stats).toMatchObject({ total: 500, processed: 500, translated: 470, skipped: 20, failed: 10 });
    expect(stats.totalInputTokens).toBe(4700);
    let seen = 0;
    const stopped = await runTranslationBatch({
      items: Array.from({ length: 25 }, (_, index) => row(`c${index}`, 'NONE')),
      provider: { translate: async () => draft('Allah rahmet etsin.') },
      batchSize: 25,
      concurrency: 1,
      sleep: async () => undefined,
      shouldStop: () => seen >= 3,
      save: async () => { seen += 1; },
      fail: async () => undefined,
      skip: async () => undefined,
    });
    expect(stopped.translated).toBe(3);
    expect(stopped.processed).toBe(3);
    for (const size of [5, 25, 100]) {
      const sized = await runTranslationBatch({
        items: Array.from({ length: size }, (_, index) => row(`s${size}-${index}`, 'NONE')),
        provider: { translate: async () => draft('Allah rahmet etsin.', { inputTokens: 3, outputTokens: 2 }) },
        batchSize: 25,
        concurrency: 2,
        sleep: async () => undefined,
        save: async () => undefined,
        fail: async () => undefined,
        skip: async () => undefined,
      });
      expect(sized).toMatchObject({ total: size, translated: size, skipped: 0, failed: 0 });
    }
  });

  it('keeps approval separate from publication and hides an unapproved hadith', () => {
    expect(canApproveTranslation('REVIEW_REQUIRED')).toBe(true);
    expect(canApproveTranslation('APPROVED')).toBe(false);
    expect(manualTurkishMeta({ translator: '', source: '' })).toEqual({
      turkishTranslator: 'Admin',
      translationSource: 'Manual review',
      turkishTranslationStatus: 'REVIEW_REQUIRED',
    });
    const base: SpiritCatalogRow = {
      id: 'id-1',
      type: 'hadis',
      status: 'published',
      title: 'Hadis',
      summary: null,
      body: 'Allah rahmet etsin.',
      sources: [{ title: 'Buhari', url: null, organization: 'bukhari', reference: '1' }],
      verified: true,
      translationApproved: false,
    };
    expect(publicSpiritItem(base)).toBeNull();
    expect(publicSpiritItem({ ...base, translationApproved: true })?.turkishText).toBe('Allah rahmet etsin.');
    expect(publicSpiritItem({ ...base, type: 'dua', body: 'Kısa bir dua metni.', translationApproved: false })?.type).toBe('dua');
  });

  it('reads a structured provider response without keeping the key in the error', async () => {
    const provider = openAiTranslator({
      apiKey: 'test-key',
      model: 'test-model',
      fetchImpl: (async () => ({
        ok: true,
        status: 200,
        json: async () => ({
          choices: [{ message: { content: JSON.stringify({ translation: 'Allah rahmet etsin.', confidence: 0.8, warnings: [] }) } }],
          usage: { prompt_tokens: 11, completion_tokens: 4 },
        }),
      })) as typeof fetch,
    });
    await expect(provider.translate(arabic)).resolves.toMatchObject({ translation: 'Allah rahmet etsin.', inputTokens: 11, outputTokens: 4 });
    const failing = openAiTranslator({
      apiKey: 'test-key',
      model: 'test-model',
      fetchImpl: (async () => ({ ok: false, status: 429, json: async () => ({ error: { code: 'rate_limit' } }) })) as typeof fetch,
    });
    await expect(failing.translate(arabic)).rejects.toMatchObject({ status: 429, errorType: 'rate_limit', message: 'Çeviri isteği tamamlanamadı.' });
  });
});
