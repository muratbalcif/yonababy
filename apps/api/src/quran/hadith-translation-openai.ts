import {
  HADITH_TRANSLATION_PROMPT,
  TranslationProviderError,
  parseTranslationPayload,
  type TranslationDraft,
  type TranslationProvider,
} from './hadith-translation.js';

const endpoint = 'https://api.openai.com/v1/chat/completions'; //TODO: Change to Turkish OpenAI API endpoint

export function readTranslationConfig(source: Record<string, string | undefined>): {
  enabled: boolean;
  model: string;
  apiKey: string;
} {
  return {
    enabled: source.AI_TRANSLATION_ENABLED?.trim() === 'true',
    model: source.AI_TRANSLATION_MODEL?.trim() ?? '',
    apiKey: source.OPENAI_API_KEY?.trim() ?? '',
  };
}

export function translationConfigError(config: { enabled: boolean; model: string; apiKey: string }): string | null {
  if (!config.enabled) {
    return 'Hadis çevirisi kapalı.';
  }
  if (!config.model || !config.apiKey) {
    return 'Hadis çevirisi yapılandırılmadı.';
  }
  return null;
}

export function openAiTranslator(input: {
  apiKey: string;
  model: string;
  fetchImpl?: typeof fetch;
  timeoutMs?: number;
}): TranslationProvider {
  const fetchImpl = input.fetchImpl ?? fetch;
  return {
    async translate(arabicText: string): Promise<TranslationDraft> {
      const controller = new AbortController();
      const timer = setTimeout(() => controller.abort(), input.timeoutMs ?? 30_000);
      try {
        const response = await fetchImpl(endpoint, {
          method: 'POST',
          signal: controller.signal,
          headers: {
            Accept: 'application/json',
            'Content-Type': 'application/json',
            Authorization: `Bearer ${input.apiKey}`,
          },
          body: JSON.stringify({
            model: input.model,
            temperature: 0,
            response_format: { type: 'json_object' },
            messages: [
              { role: 'system', content: HADITH_TRANSLATION_PROMPT },
              { role: 'user', content: arabicText },
            ],
          }),
        });
        const body: unknown = await response.json().catch(() => null);
        if (!response.ok) {
          throw new TranslationProviderError(response.status, openAiErrorType(body, response.status));
        }
        const record = body !== null && typeof body === 'object' ? body as Record<string, unknown> : null;
        const choices = Array.isArray(record?.choices) ? record.choices : [];
        const message = choices[0] !== null && typeof choices[0] === 'object' ? (choices[0] as Record<string, unknown>).message : null;
        const content = message !== null && typeof message === 'object' ? (message as Record<string, unknown>).content : '';
        const parsed = parseTranslationPayload(typeof content === 'string' ? content : '');
        if (!parsed) {
          throw new TranslationProviderError(200, 'invalid_json');
        }
        const usage = record?.usage !== null && typeof record?.usage === 'object' ? record.usage as Record<string, unknown> : null;
        parsed.inputTokens = numberOf(usage?.prompt_tokens);
        parsed.outputTokens = numberOf(usage?.completion_tokens);
        return parsed;
      } catch (error) {
        if (error instanceof TranslationProviderError) {
          throw error;
        }
        throw new TranslationProviderError(0, 'timeout');
      } finally {
        clearTimeout(timer);
      }
    },
  };
}

function openAiErrorType(body: unknown, status: number): string {
  const record = body !== null && typeof body === 'object' ? body as Record<string, unknown> : null;
  const error = record?.error !== null && typeof record?.error === 'object' ? record.error as Record<string, unknown> : null;
  const code = typeof error?.code === 'string' ? error.code : typeof error?.type === 'string' ? error.type : '';
  return code.replace(/[^a-z0-9_]/gi, '').slice(0, 40) || `http_${status}`;
}

function numberOf(value: unknown): number {
  return typeof value === 'number' && Number.isFinite(value) && value >= 0 ? Math.round(value) : 0;
}
