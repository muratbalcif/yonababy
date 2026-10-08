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
  readonly detail: string;

  constructor(readonly status: number, readonly errorType: string, detail = '') {
    super('Çeviri isteği tamamlanamadı.');
    this.detail = safeTranslationDetail(detail);
  }
}

export function safeTranslationDetail(value: string): string {
  const redacted = value
    .replace(/-----BEGIN [A-Z ]*PRIVATE KEY-----[\s\S]*?-----END [A-Z ]*PRIVATE KEY-----/g, '[redacted]')
    .replace(/Bearer\s+\S+/gi, 'Bearer [redacted]')
    .replace(/\b(ya29|eyJ)[A-Za-z0-9\-._~+/]{8,}/g, '[redacted]');
  if (/private_key|client_secret|BEGIN PRIVATE/i.test(redacted)) {
    return 'Google hatası ayrıntısı gizlendi.';
  }
  return redacted.replace(/\s+/g, ' ').trim().slice(0, 240);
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

export function translationProblem(source: string, translation: string): string | null {
  const text = translation.trim();
  if (!text || text.startsWith('{') || text.startsWith('[') || /<[^>]+>/.test(text)) {
    return 'Çeviri boş veya sağlayıcı çıktısı.';
  }
  if (text === source.trim() && source.trim().length > 40) {
    return 'Çeviri kaynak metinle aynı.';
  }
  return null;
}

export async function translateWithRetry(
  provider: TranslationProvider,
  text: string,
  sourceLanguage: string,
  targetLanguage: string,
  sleep: (ms: number) => Promise<void>,
): Promise<{ text: string; attempts: number }> {
  const delays = [5_000, 15_000];
  let last: unknown;
  for (let attempt = 1; attempt <= 3; attempt += 1) {
    try {
      return { text: await provider.translate(text, sourceLanguage, targetLanguage), attempts: attempt };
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
  lastError: string | null;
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
  onItem?: (event: {
    id: string;
    index: number;
    total: number;
    attempt: number;
    status: string;
    errorType: string;
    httpStatus: number;
    message: string;
    durationMs: number;
    sourceLanguage: string;
  }) => void;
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
    lastError: null,
  };
  const sleep = input.sleep ?? ((ms) => new Promise((resolve) => setTimeout(resolve, ms)));
  void input.batchSize;
  void input.concurrency;
  void input.skip;
  for (const item of input.items) {
    if (await input.shouldStop?.()) {
      break;
    }
    const index = stats.processed + 1;
    input.onItem?.({
      id: item.id,
      index,
      total: stats.total,
      attempt: 1,
      status: 'translating',
      errorType: '-',
      httpStatus: 0,
      message: '',
      durationMs: 0,
      sourceLanguage: item.sourceLanguage,
    });
    const claimed = input.claim ? await input.claim(item) : true;
    if (!claimed) {
      stats.skipped += 1;
      stats.processed += 1;
      input.onItem?.({
        id: item.id,
        index: stats.processed,
        total: stats.total,
        attempt: 0,
        status: 'skipped',
        errorType: 'claimed',
        httpStatus: 0,
        message: '',
        durationMs: 0,
        sourceLanguage: item.sourceLanguage,
      });
      await input.onProgress?.(stats);
      continue;
    }
    const started = Date.now();
    try {
      const result = await translateWithRetry(
        input.provider,
        item.sourceText,
        item.sourceLanguage,
        item.targetLanguage,
        sleep,
      );
      stats.retryCount += Math.max(0, result.attempts - 1);
      const problem = translationProblem(item.sourceText, result.text);
      if (problem) {
        await failItem(input, stats, item, {
          message: problem,
          errorType: 'invalid_response',
          httpStatus: 200,
          attempt: result.attempts,
          durationMs: Date.now() - started,
        });
        continue;
      }
      try {
        await input.save(item, result.text.trim());
      } catch {
        await failItem(input, stats, item, {
          message: 'Çeviri kaydedilemedi.',
          errorType: 'database_error',
          httpStatus: 0,
          attempt: result.attempts,
          durationMs: Date.now() - started,
        });
        continue;
      }
      stats.translated += 1;
      if (item.fallback) {
        stats.fallback += 1;
      }
      stats.processed += 1;
      input.onItem?.({
        id: item.id,
        index: stats.processed,
        total: stats.total,
        attempt: result.attempts,
        status: 'translated',
        errorType: '-',
        httpStatus: 200,
        message: '',
        durationMs: Date.now() - started,
        sourceLanguage: item.sourceLanguage,
      });
      await input.onProgress?.(stats);
    } catch (error) {
      const providerError = error instanceof TranslationProviderError ? error : null;
      const errorType = providerError?.errorType || (providerError ? `http_${providerError.status}` : 'provider_error');
      const message = providerError?.detail || 'Çeviri isteği tamamlanamadı.';
      await failItem(input, stats, item, {
        message,
        errorType,
        httpStatus: providerError?.status ?? 0,
        attempt: providerError && isRetryableTranslationError(providerError) ? 3 : 1,
        durationMs: Date.now() - started,
      });
    }
  }
  return stats;
}

async function failItem(
  input: {
    fail: (item: TranslationCandidate, message: string) => Promise<void>;
    onProgress?: (stats: TranslationBatchStats) => Promise<void>;
    onItem?: (event: {
      id: string;
      index: number;
      total: number;
      attempt: number;
      status: string;
      errorType: string;
      httpStatus: number;
      message: string;
      durationMs: number;
      sourceLanguage: string;
    }) => void;
  },
  stats: TranslationBatchStats,
  item: TranslationCandidate,
  failure: { message: string; errorType: string; httpStatus: number; attempt: number; durationMs: number },
): Promise<void> {
  const message = safeTranslationDetail(failure.message) || 'Çeviri isteği tamamlanamadı.';
  try {
    await input.fail(item, message);
  } catch {
    // The row stays TRANSLATING until recovery. The job still continues.
  }
  stats.failed += 1;
  stats.processed += 1;
  stats.lastError = `${failure.errorType}: ${message}`.slice(0, 300);
  input.onItem?.({
    id: item.id,
    index: stats.processed,
    total: stats.total,
    attempt: failure.attempt,
    status: 'failed',
    errorType: failure.errorType,
    httpStatus: failure.httpStatus,
    message,
    durationMs: failure.durationMs,
    sourceLanguage: item.sourceLanguage,
  });
  await input.onProgress?.(stats);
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
