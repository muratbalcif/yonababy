import { GoogleAuth } from 'google-auth-library';
import { TranslationProviderError, type TranslationProvider } from './hadith-translation.js';

const scope = 'https://www.googleapis.com/auth/cloud-translation';

export type GoogleTranslationConfig = {
  enabled: boolean;
  projectId: string;
  location: string;
  sourceLanguage: string;
  targetLanguage: string;
  fallbackLanguage: string;
  credentialsPath: string;
};

export function readTranslationConfig(source: Record<string, string | undefined>): GoogleTranslationConfig {
  return {
    enabled: source.GOOGLE_TRANSLATION_ENABLED?.trim() === 'true',
    projectId: source.GOOGLE_TRANSLATION_PROJECT_ID?.trim() ?? '',
    location: source.GOOGLE_TRANSLATION_LOCATION?.trim() || 'global',
    sourceLanguage: source.GOOGLE_TRANSLATION_SOURCE_LANGUAGE?.trim() || 'en',
    targetLanguage: source.GOOGLE_TRANSLATION_TARGET_LANGUAGE?.trim() || 'tr',
    fallbackLanguage: source.GOOGLE_TRANSLATION_FALLBACK_LANGUAGE?.trim() || 'ar',
    credentialsPath: source.GOOGLE_APPLICATION_CREDENTIALS?.trim() ?? '',
  };
}

export function translationConfigError(config: GoogleTranslationConfig): string | null {
  if (!config.enabled) {
    return 'Hadis çevirisi kapalı.';
  }
  if (!config.projectId || !config.credentialsPath || !config.sourceLanguage || !config.targetLanguage || !config.fallbackLanguage) {
    return 'Hadis çevirisi yapılandırılmadı.';
  }
  return null;
}

export function googleTranslator(input: {
  projectId: string;
  location: string;
  fetchImpl?: typeof fetch;
  accessToken?: () => Promise<string>;
}): TranslationProvider {
  const fetchImpl = input.fetchImpl ?? fetch;
  const token = input.accessToken ?? (async () => {
    const auth = new GoogleAuth({ scopes: [scope] });
    const client = await auth.getClient();
    const access = await client.getAccessToken();
    if (!access.token) {
      throw new TranslationProviderError(401, 'auth');
    }
    return access.token;
  });
  return {
    translate(text, sourceLanguage, targetLanguage) {
      return this.translateBatch?.([text], sourceLanguage, targetLanguage).then((rows) => rows[0] ?? '') ?? Promise.resolve('');
    },
    async translateBatch(texts, sourceLanguage, targetLanguage) {
      const accessToken = await token();
      const url = `https://translation.googleapis.com/v3/projects/${encodeURIComponent(input.projectId)}/locations/${encodeURIComponent(input.location)}:translateText`;
      let response: Response;
      try {
        response = await fetchImpl(url, {
          method: 'POST',
          headers: {
            Accept: 'application/json',
            'Content-Type': 'application/json',
            Authorization: `Bearer ${accessToken}`,
          },
          body: JSON.stringify({
            contents: texts,
            mimeType: 'text/plain',
            sourceLanguageCode: sourceLanguage,
            targetLanguageCode: targetLanguage,
          }),
        });
      } catch {
        throw new TranslationProviderError(0, 'timeout');
      }
      const body: unknown = await response.json().catch(() => null);
      if (!response.ok) {
        throw new TranslationProviderError(response.status, googleErrorType(body, response.status));
      }
      const record = body !== null && typeof body === 'object' ? body as Record<string, unknown> : null;
      const rows = Array.isArray(record?.translations) ? record.translations : null;
      if (!rows || rows.length !== texts.length) {
        throw new TranslationProviderError(200, 'invalid_response');
      }
      return rows.map((row) => {
        const translated = row !== null && typeof row === 'object' ? (row as Record<string, unknown>).translatedText : '';
        return typeof translated === 'string' ? decodeEntities(translated) : '';
      });
    },
  };
}

function googleErrorType(body: unknown, status: number): string {
  const record = body !== null && typeof body === 'object' ? body as Record<string, unknown> : null;
  const error = record?.error !== null && typeof record?.error === 'object' ? record.error as Record<string, unknown> : null;
  const code = typeof error?.status === 'string' ? error.status : '';
  return code.replace(/[^a-z0-9_]/gi, '').slice(0, 40) || `http_${status}`;
}

function decodeEntities(value: string): string {
  return value
    .replace(/&amp;/g, '&')
    .replace(/&lt;/g, '<')
    .replace(/&gt;/g, '>')
    .replace(/&quot;/g, '"')
    .replace(/&#39;|&apos;/g, "'");
}
