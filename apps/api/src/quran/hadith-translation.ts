import { createHash } from 'node:crypto';

export const TRANSLATION_STATUSES = [
  'NONE',
  'QUEUED',
  'TRANSLATING',
  'TRANSLATED',
  'REVIEW_REQUIRED',
  'APPROVED',
  'REJECTED',
  'FAILED',
] as const;

export type TranslationStatus = (typeof TRANSLATION_STATUSES)[number];

export const GOOGLE_TRANSLATION_SOURCE = 'GOOGLE_TRANSLATION';
export const GOOGLE_TRANSLATION_FALLBACK = 'GOOGLE_TRANSLATION_FALLBACK';
export const MANUAL_TRANSLATION_SOURCE = 'MANUAL';
export const MANUAL_TRANSLATOR = 'Admin';

const protectedManual = new Set(['MANUAL', 'Manual review']);
const syncSelectable = new Set<TranslationStatus>(['NONE']);
const retranslateSelectable = new Set<TranslationStatus>(['QUEUED', 'FAILED', 'REJECTED', 'REVIEW_REQUIRED', 'TRANSLATED']);

export type TranslationLanguages = {
  sourceLanguage: string;
  targetLanguage: string;
  fallbackLanguage: string;
};

export type TranslationCandidate = {
  id: string;
  arabicText: string;
  englishText: string | null;
  status: string;
  contentStatus: string;
  verified: boolean;
  sourceHash: string | null;
  translationSource: string | null;
  translationVersion: number;
  surahNumber: number | null;
  ayahNumber: number | null;
  body: string;
  sourceText: string;
  sourceLanguage: string;
  targetLanguage: string;
  fallback: boolean;
};

export type TranslationProvider = {
  translate(text: string, sourceLanguage: string, targetLanguage: string): Promise<string>;
  translateBatch?(texts: string[], sourceLanguage: string, targetLanguage: string): Promise<string[]>;
};

export class TranslationProviderError extends Error {
  constructor(readonly status: number, readonly errorType: string) {
    super('Çeviri isteği tamamlanamadı.');
  }
}

export function translationSourceFor(fallback: boolean): string {
  return fallback ? GOOGLE_TRANSLATION_FALLBACK : GOOGLE_TRANSLATION_SOURCE;
}

export function canApproveTranslation(status: string): boolean {
  return status === 'REVIEW_REQUIRED' || status === 'TRANSLATED';
}

export function manualTurkishMeta(input: { translator?: string | null; source?: string | null }): {
  turkishTranslator: string;
  translationSource: string;
  turkishTranslationStatus: 'REVIEW_REQUIRED';
} {
  return {
    turkishTranslator: input.translator?.trim() || MANUAL_TRANSLATOR,
    translationSource: input.source?.trim() || MANUAL_TRANSLATION_SOURCE,
    turkishTranslationStatus: 'REVIEW_REQUIRED',
  };
}

export function plainTextFromHtml(value: string): string {
  return value
    .replace(/<br\s*\/?>/gi, '\n')
    .replace(/<\/p>/gi, '\n')
    .replace(/<[^>]+>/g, '')
    .replace(/&nbsp;/gi, ' ')
    .replace(/&amp;/gi, '&')
    .replace(/&lt;/gi, '<')
    .replace(/&gt;/gi, '>')
    .replace(/&quot;/gi, '"')
    .replace(/&#39;|&apos;/gi, "'")
    .replace(/[ \t]+\n/g, '\n')
    .replace(/\n{3,}/g, '\n\n')
    .replace(/[ \t]{2,}/g, ' ')
    .trim();
}

export function hashPlain(value: string): string {
  return createHash('sha256').update(plainTextFromHtml(value)).digest('hex');
}

export function translationInput(
  row: Pick<TranslationCandidate, 'englishText' | 'arabicText'>,
  languages: TranslationLanguages,
): { text: string; language: string; fallback: boolean; hash: string } | null {
  const english = plainTextFromHtml(row.englishText ?? '');
  if (english) {
    return { text: english, language: languages.sourceLanguage, fallback: false, hash: hashPlain(english) };
  }
  const arabic = plainTextFromHtml(row.arabicText);
  if (!arabic) {
    return null;
  }
  return { text: arabic, language: languages.fallbackLanguage, fallback: true, hash: hashPlain(arabic) };
}

export function selectCandidates(
  rows: Array<Omit<TranslationCandidate, 'sourceText' | 'sourceLanguage' | 'targetLanguage' | 'fallback'>>,
  options: { limit: number; retranslate?: boolean; languages: TranslationLanguages },
): TranslationCandidate[] {
  const allowed = options.retranslate === true ? retranslateSelectable : syncSelectable;
  const prepared: TranslationCandidate[] = [];
  for (const row of rows) {
    if (row.status === 'APPROVED') {
      continue;
    }
    if (!options.retranslate && protectedManual.has(row.translationSource ?? '')) {
      continue;
    }
    if (!allowed.has(row.status as TranslationStatus)) {
      continue;
    }
    const input = translationInput(row, options.languages);
    if (!input) {
      continue;
    }
    if (!options.retranslate && row.sourceHash && row.sourceHash === input.hash && row.status !== 'NONE') {
      continue;
    }
    prepared.push({
      ...row,
      sourceText: input.text,
      sourceLanguage: input.language,
      targetLanguage: options.languages.targetLanguage,
      fallback: input.fallback,
    });
  }
  return prepared.sort(compareCandidates).slice(0, Math.max(0, options.limit));
}

export function isRetryableTranslationError(error: unknown): boolean {
  return error instanceof TranslationProviderError && [0, 429, 500, 502, 503, 504].includes(error.status);
}

export async function translateBatchWithRetry(
  provider: TranslationProvider,
  texts: string[],
  sourceLanguage: string,
  targetLanguage: string,
  sleep: (ms: number) => Promise<void>,
): Promise<{ texts: string[]; attempts: number }> {
  const delays = [5_000, 15_000];
  let last: unknown;
  for (let attempt = 1; attempt <= 3; attempt += 1) {
    try {
      const translated = provider.translateBatch
        ? await provider.translateBatch(texts, sourceLanguage, targetLanguage)
        : await translateSequentially(provider, texts, sourceLanguage, targetLanguage);
      if (translated.length !== texts.length) {
        throw new TranslationProviderError(200, 'invalid_response');
      }
      return { texts: translated, attempts: attempt };
    } catch (error) {
      last = error;
      if (!isRetryableTranslationError(error) || attempt === 3) {
        throw error;
      }
      await sleep(delays[attempt - 1] ?? 15_000);
    }
  }
  throw last;
}

export type TranslationBatchStats = {
  total: number;
  processed: number;
  translated: number;
  fallback: number;
  skipped: number;
  failed: number;
  retryCount: number;
};

export async function runTranslationBatch(input: {
  items: TranslationCandidate[];
  provider: TranslationProvider;
  batchSize: number;
  concurrency: number;
  sleep?: (ms: number) => Promise<void>;
  shouldStop?: () => boolean | Promise<boolean>;
  claim?: (item: TranslationCandidate) => Promise<boolean>;
  onProgress?: (stats: TranslationBatchStats) => Promise<void>;
  onItem?: (event: { id: string; index: number; total: number; attempt: number; status: string; errorType: string; durationMs: number; sourceLanguage: string }) => void;
  save: (item: TranslationCandidate, translation: string) => Promise<void>;
  fail: (item: TranslationCandidate, message: string) => Promise<void>;
  skip: (item: TranslationCandidate, message: string) => Promise<void>;
}): Promise<TranslationBatchStats> {
  const stats: TranslationBatchStats = {
    total: input.items.length,
    processed: 0,
    translated: 0,
    fallback: 0,
    skipped: 0,
    failed: 0,
    retryCount: 0,
  };
  const sleep = input.sleep ?? ((ms) => new Promise((resolve) => setTimeout(resolve, ms)));
  const size = Math.min(100, Math.max(1, input.batchSize));
  const concurrency = Math.min(2, Math.max(1, input.concurrency));
  let stopped = false;
  for (let offset = 0; offset < input.items.length && !stopped; offset += size) {
    if (await input.shouldStop?.()) {
      break;
    }
    const chunk = input.items.slice(offset, offset + size);
    const groups = new Map<string, TranslationCandidate[]>();
    for (const item of chunk) {
      const key = `${item.sourceLanguage}\n${item.targetLanguage}`;
      groups.set(key, [...(groups.get(key) ?? []), item]);
    }
    await mapPool([...groups.values()], concurrency, async (group) => {
      if (stopped || await input.shouldStop?.()) {
        stopped = true;
        return;
      }
      const pending: TranslationCandidate[] = [];
      for (const item of group) {
        if (sameSource(item)) {
          await input.skip(item, 'Aynı kaynak çevirisi duruyor.');
          stats.skipped += 1;
          stats.processed += 1;
          input.onItem?.({ id: item.id, index: stats.processed, total: stats.total, attempt: 0, status: 'skipped', errorType: 'unchanged', durationMs: 0, sourceLanguage: item.sourceLanguage });
          await input.onProgress?.(stats);
          continue;
        }
        input.onItem?.({ id: item.id, index: stats.processed + pending.length + 1, total: stats.total, attempt: 1, status: 'translating', errorType: '-', durationMs: 0, sourceLanguage: item.sourceLanguage });
        const claimed = input.claim ? await input.claim(item) : true;
        if (!claimed) {
          stats.skipped += 1;
          stats.processed += 1;
          input.onItem?.({ id: item.id, index: stats.processed, total: stats.total, attempt: 0, status: 'skipped', errorType: 'claimed', durationMs: 0, sourceLanguage: item.sourceLanguage });
          await input.onProgress?.(stats);
          continue;
        }
        pending.push(item);
      }
      if (pending.length === 0) {
        return;
      }
      const started = Date.now();
      try {
        const result = await translateBatchWithRetry(
          input.provider,
          pending.map((item) => item.sourceText),
          pending[0]?.sourceLanguage ?? '',
          pending[0]?.targetLanguage ?? '',
          sleep,
        );
        stats.retryCount += Math.max(0, result.attempts - 1);
        for (let index = 0; index < pending.length; index += 1) {
          const item = pending[index];
          const translation = (result.texts[index] ?? '').trim();
          if (!item) {
            continue;
          }
          if (!translation || translation.startsWith('{') || /<[^>]+>/.test(translation)) {
            await input.fail(item, 'Çeviri boş veya sağlayıcı çıktısı.');
            stats.failed += 1;
            stats.processed += 1;
            input.onItem?.({ id: item.id, index: stats.processed, total: stats.total, attempt: result.attempts, status: 'failed', errorType: 'empty_translation', durationMs: Date.now() - started, sourceLanguage: item.sourceLanguage });
          } else {
            await input.save(item, translation);
            stats.translated += 1;
            if (item.fallback) {
              stats.fallback += 1;
            }
            stats.processed += 1;
            input.onItem?.({ id: item.id, index: stats.processed, total: stats.total, attempt: result.attempts, status: 'translated', errorType: '-', durationMs: Date.now() - started, sourceLanguage: item.sourceLanguage });
          }
          await input.onProgress?.(stats);
        }
      } catch (error) {
        const errorType = error instanceof TranslationProviderError ? error.errorType || `http_${error.status}` : 'provider_error';
        for (const item of pending) {
          await input.fail(item, 'Çeviri isteği tamamlanamadı.');
          stats.failed += 1;
          stats.processed += 1;
          input.onItem?.({ id: item.id, index: stats.processed, total: stats.total, attempt: 3, status: 'failed', errorType, durationMs: Date.now() - started, sourceLanguage: item.sourceLanguage });
          await input.onProgress?.(stats);
        }
      }
    });
  }
  return stats;
}

async function translateSequentially(
  provider: TranslationProvider,
  texts: string[],
  sourceLanguage: string,
  targetLanguage: string,
): Promise<string[]> {
  const translated: string[] = [];
  for (const text of texts) {
    translated.push(await provider.translate(text, sourceLanguage, targetLanguage));
  }
  return translated;
}

function sameSource(item: TranslationCandidate): boolean {
  return Boolean(item.sourceHash)
    && item.sourceHash === hashPlain(item.sourceText)
    && item.status !== 'NONE'
    && !retranslateSelectable.has(item.status as TranslationStatus);
}

function compareCandidates(left: TranslationCandidate, right: TranslationCandidate): number {
  const surah = (left.surahNumber ?? Number.MAX_SAFE_INTEGER) - (right.surahNumber ?? Number.MAX_SAFE_INTEGER);
  if (surah !== 0) {
    return surah;
  }
  const ayah = (left.ayahNumber ?? Number.MAX_SAFE_INTEGER) - (right.ayahNumber ?? Number.MAX_SAFE_INTEGER);
  if (ayah !== 0) {
    return ayah;
  }
  return left.id.localeCompare(right.id);
}

async function mapPool<T>(items: T[], limit: number, worker: (item: T) => Promise<void>): Promise<void> {
  if (items.length === 0) {
    return;
  }
  let index = 0;
  const workers = Array.from({ length: Math.min(limit, items.length) }, async () => {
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
