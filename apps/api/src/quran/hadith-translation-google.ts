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
    async translate(text, sourceLanguage, targetLanguage) {
      let accessToken: string;
      try {
        accessToken = await token();
      } catch (error) {
        if (error instanceof TranslationProviderError) {
          throw error;
        }
        throw new TranslationProviderError(401, 'auth', 'Google kimliği alınamadı.');
      }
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
            contents: [text],
            mimeType: 'text/plain',
            sourceLanguageCode: sourceLanguage,
            targetLanguageCode: targetLanguage,
          }),
        });
      } catch {
        throw new TranslationProviderError(0, 'timeout', 'Google çeviri isteği zaman aşımına uğradı.');
      }
      const body: unknown = await response.json().catch(() => null);
      if (!response.ok) {
        const googleError = readGoogleError(body, response.status);
        throw new TranslationProviderError(response.status, googleError.errorType, googleError.message);
      }
      const record = body !== null && typeof body === 'object' ? body as Record<string, unknown> : null;
      const rows = Array.isArray(record?.translations) ? record.translations : null;
      const row = rows?.[0];
      const translated = row !== null && typeof row === 'object' ? (row as Record<string, unknown>).translatedText : '';
      if (!rows || rows.length !== 1 || typeof translated !== 'string' || !translated.trim()) {
        throw new TranslationProviderError(200, 'invalid_response', 'translatedText yok.');
      }
      return decodeEntities(translated);
    },
  };
}

function readGoogleError(body: unknown, httpStatus: number): { errorType: string; message: string } {
  const record = body !== null && typeof body === 'object' ? body as Record<string, unknown> : null;
  const error = record?.error !== null && typeof record?.error === 'object' ? record.error as Record<string, unknown> : null;
  const status = typeof error?.status === 'string' ? error.status.replace(/[^a-z0-9_]/gi, '').slice(0, 40) : '';
  const code = typeof error?.code === 'number' || typeof error?.code === 'string' ? String(error.code).replace(/[^a-z0-9_]/gi, '').slice(0, 40) : '';
  const message = typeof error?.message === 'string' ? error.message : '';
  return {
    errorType: status || code || `http_${httpStatus}`,
    message,
  };
}

function decodeEntities(value: string): string {
  return value
    .replace(/&amp;/g, '&')
    .replace(/&lt;/g, '<')
    .replace(/&gt;/g, '>')
    .replace(/&quot;/g, '"')
    .replace(/&#39;|&apos;/g, "'");
}
