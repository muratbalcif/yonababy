import { createHash } from 'node:crypto';
import { arabicScriptIssues } from '@yonababy/shared';

export const HADITH_TRANSLATION_PROMPT = `Sen İslami metinlerin Arapçadan Türkçeye çevirisinde çalışan bir çeviri yardımcısısın.

Görevin yalnızca verilen Arapça hadis metnini Türkçeye çevirmektir.

Kurallar:

1. Hadisin anlamını koru.
2. Metne yeni bilgi ekleme.
3. Metinden bilgi çıkarma.
4. Hadisi yorumlama.
5. Dini hüküm üretme.
6. Açıklama ekleme.
7. Hadisi özetleme.
8. Hadisi modernleştirerek anlamını değiştirme.
9. Kaynakta olmayan cümle oluşturma.
10. Kişi, yer, olay ve özel isimleri mümkün olduğunca doğru aktar.
11. Dua ve dini ifadelerin anlamını koru.
12. Türkçe doğal ve anlaşılır olmalı.
13. Hadisin üslubunu gereksiz yere değiştirme.
14. Sadece Türkçe çeviriyi döndür.
15. Markdown kullanma.
16. Açıklama yazma.
17. "Çeviri:" gibi başlık yazma.

Yanıt yalnızca şu JSON olsun: {"translation":"...","confidence":0.0,"warnings":[]}`;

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

export const AI_TRANSLATION_SOURCE = 'AI';
export const MANUAL_TRANSLATION_SOURCE = 'Manual review';
export const MANUAL_TRANSLATOR = 'Admin';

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

const defaultSelectable = new Set<TranslationStatus>(['NONE', 'REJECTED', 'QUEUED']);
const forceSelectable = new Set<TranslationStatus>(['FAILED', 'TRANSLATED', 'REVIEW_REQUIRED']);
const sensitivePattern = /bu hadis|burada|anlamı|şöyle ki|açıklama:/i;
const markdownPattern = /```|^#{1,6}\s|\*\*|^\s*[-*]\s/m;
const englishOnlyPattern = /\b(the|and|of|narrated|prophet)\b/i;
const turkishLetter = /[çğıöşüÇĞİÖŞÜ]/;

export type TranslationCandidate = {
  id: string;
  arabicText: string;
  status: string;
  contentStatus: string;
  verified: boolean;
  sourceHash: string | null;
  translationVersion: number;
  body: string;
};

export type TranslationDraft = {
  translation: string;
  confidence: number | null;
  warnings: string[];
  inputTokens: number;
  outputTokens: number;
};

export type TranslationProvider = {
  translate(arabicText: string): Promise<TranslationDraft>;
};

export class TranslationProviderError extends Error {
  constructor(readonly status: number, readonly errorType: string) {
    super('Çeviri isteği tamamlanamadı.');
  }
}

export function hashArabic(value: string): string {
  return createHash('sha256').update(value.trim()).digest('hex');
}

export function selectCandidates(
  rows: TranslationCandidate[],
  options: { limit: number; force?: boolean; confirm?: boolean },
): TranslationCandidate[] {
  const force = options.force === true;
  const confirm = options.confirm === true;
  const allowed = new Set<string>(defaultSelectable);
  if (force) {
    for (const status of forceSelectable) {
      allowed.add(status);
    }
    if (confirm) {
      allowed.add('APPROVED');
    }
  }
  const limit = Math.max(0, options.limit);
  return rows
    .filter((row) => row.arabicText.trim().length > 0 && allowed.has(row.status))
    .filter((row) => row.status !== 'APPROVED' || hashArabic(row.arabicText) !== row.sourceHash)
    .sort(compareCandidates)
    .slice(0, limit);
}

export function arabicReady(value: string): string | null {
  if (value.trim().length > 8000) {
    return 'Arapça metin tek istek için uzun.';
  }
  return arabicScriptIssues(value);
}

export function parseTranslationPayload(raw: string): TranslationDraft | null {
  const text = raw.trim().replace(/^```(?:json)?\s*/i, '').replace(/\s*```$/, '');
  let parsed: unknown;
  try {
    parsed = JSON.parse(text);
  } catch {
    return null;
  }
  const record = parsed !== null && typeof parsed === 'object' ? parsed as Record<string, unknown> : null;
  const translation = typeof record?.translation === 'string' ? record.translation.trim() : '';
  if (!translation) {
    return null;
  }
  const confidence = typeof record?.confidence === 'number' && record.confidence >= 0 && record.confidence <= 1
    ? record.confidence
    : null;
  const warnings = Array.isArray(record?.warnings)
    ? record.warnings.flatMap((item) => typeof item === 'string' && item.trim() ? [item.trim().slice(0, 160)] : [])
    : [];
  return { translation, confidence, warnings, inputTokens: 0, outputTokens: 0 };
}

export function reviewTranslation(arabicText: string, draft: TranslationDraft): { status: 'REVIEW_REQUIRED' | 'FAILED'; translation: string; warnings: string[]; message: string | null } {
  const translation = draft.translation.trim().replace(/^çeviri:\s*/i, '');
  const warnings = [...draft.warnings];
  if (!translation || translation.length < 2 || translation.length > 8000) {
    return { status: 'FAILED', translation, warnings, message: 'Çeviri boş veya uzunluk sınırının dışında.' };
  }
  if (markdownPattern.test(translation) || translation.startsWith('{') || translation.startsWith('[')) {
    return { status: 'FAILED', translation, warnings, message: 'Çeviri düz metin değil.' };
  }
  if (!turkishLetter.test(translation) && englishOnlyPattern.test(translation)) {
    return { status: 'FAILED', translation, warnings, message: 'Çeviri Türkçe değil.' };
  }
  if (sensitivePattern.test(translation) || translation.length > Math.max(40, arabicText.trim().length * 4)) {
    warnings.push('Çeviri ek açıklama içeriyor olabilir.');
  }
  return { status: 'REVIEW_REQUIRED', translation, warnings, message: null };
}

export function estimateTranslationCost(inputTokens: number, outputTokens: number, inputPerMillion = 0.15, outputPerMillion = 0.6): number {
  const cost = (inputTokens * inputPerMillion + outputTokens * outputPerMillion) / 1_000_000;
  return Math.round(cost * 1_000_000) / 1_000_000;
}

export function isRetryableTranslationError(error: unknown): boolean {
  return error instanceof TranslationProviderError && [0, 429, 500, 502, 503, 504].includes(error.status);
}

export async function translateWithRetry(
  provider: TranslationProvider,
  arabicText: string,
  sleep: (ms: number) => Promise<void>,
): Promise<{ draft: TranslationDraft; attempts: number }> {
  const delays = [5_000, 15_000];
  let last: unknown;
  for (let attempt = 1; attempt <= 3; attempt += 1) {
    try {
      return { draft: await provider.translate(arabicText), attempts: attempt };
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
  skipped: number;
  failed: number;
  retryCount: number;
  totalInputTokens: number;
  totalOutputTokens: number;
};

export async function runTranslationBatch(input: {
  items: TranslationCandidate[];
  provider: TranslationProvider;
  batchSize: number;
  concurrency: number;
  sleep?: (ms: number) => Promise<void>;
  shouldStop?: () => boolean | Promise<boolean>;
  onItem?: (event: { id: string; attempt: number; status: string; errorType: string; durationMs: number }) => void;
  save: (item: TranslationCandidate, draft: TranslationDraft, warnings: string[]) => Promise<void>;
  fail: (item: TranslationCandidate, message: string) => Promise<void>;
  skip: (item: TranslationCandidate, message: string) => Promise<void>;
}): Promise<TranslationBatchStats> {
  const stats: TranslationBatchStats = {
    total: input.items.length,
    processed: 0,
    translated: 0,
    skipped: 0,
    failed: 0,
    retryCount: 0,
    totalInputTokens: 0,
    totalOutputTokens: 0,
  };
  const sleep = input.sleep ?? ((ms) => new Promise((resolve) => setTimeout(resolve, ms)));
  const size = Math.min(100, Math.max(1, input.batchSize));
  const concurrency = Math.min(2, Math.max(1, input.concurrency));
  let stopped = false;
  for (let offset = 0; offset < input.items.length && !stopped; offset += size) {
    const chunk = input.items.slice(offset, offset + size);
    await mapPool(chunk, concurrency, async (item) => {
      if (stopped || await input.shouldStop?.()) {
        stopped = true;
        return;
      }
      const started = Date.now();
      const blocked = arabicReady(item.arabicText);
      if (blocked) {
        await input.skip(item, blocked);
        stats.skipped += 1;
        stats.processed += 1;
        input.onItem?.({ id: item.id, attempt: 0, status: 'skipped', errorType: 'invalid_arabic', durationMs: Date.now() - started });
        return;
      }
      if (item.status === 'APPROVED' && hashArabic(item.arabicText) === item.sourceHash) {
        await input.skip(item, 'Onaylı çeviri duruyor.');
        stats.skipped += 1;
        stats.processed += 1;
        input.onItem?.({ id: item.id, attempt: 0, status: 'skipped', errorType: 'approved', durationMs: Date.now() - started });
        return;
      }
      try {
        const result = await translateWithRetry(input.provider, item.arabicText, sleep);
        stats.retryCount += Math.max(0, result.attempts - 1);
        const review = reviewTranslation(item.arabicText, result.draft);
        if (review.status === 'FAILED') {
          await input.fail(item, review.message ?? 'Çeviri doğrulanamadı.');
          stats.failed += 1;
          input.onItem?.({ id: item.id, attempt: result.attempts, status: 'failed', errorType: 'invalid_translation', durationMs: Date.now() - started });
        } else {
          await input.save(item, { ...result.draft, translation: review.translation, warnings: review.warnings }, review.warnings);
          stats.translated += 1;
          stats.totalInputTokens += result.draft.inputTokens;
          stats.totalOutputTokens += result.draft.outputTokens;
          input.onItem?.({ id: item.id, attempt: result.attempts, status: 'translated', errorType: '-', durationMs: Date.now() - started });
        }
      } catch (error) {
        const errorType = error instanceof TranslationProviderError ? error.errorType || `http_${error.status}` : 'provider_error';
        await input.fail(item, 'Çeviri isteği tamamlanamadı.');
        stats.failed += 1;
        input.onItem?.({ id: item.id, attempt: 3, status: 'failed', errorType, durationMs: Date.now() - started });
      }
      stats.processed += 1;
    });
  }
  return stats;
}

function compareCandidates(left: TranslationCandidate, right: TranslationCandidate): number {
  const rank = (row: TranslationCandidate) => [
    row.verified ? 0 : 1,
    row.contentStatus === 'published' ? 1 : 0,
    row.status === 'NONE' || row.status === 'QUEUED' ? 0 : row.status === 'REJECTED' ? 1 : 2,
  ];
  const a = rank(left);
  const b = rank(right);
  for (let index = 0; index < a.length; index += 1) {
    if (a[index] !== b[index]) {
      return (a[index] ?? 0) - (b[index] ?? 0);
    }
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
