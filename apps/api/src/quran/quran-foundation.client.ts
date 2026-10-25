import { Logger } from '@nestjs/common';
import {
  QuranFoundationError,
  QuranTokenManager,
  isInvalidQuranAccessToken,
  quranErrorInfo,
  sharedQuranTokenManager,
} from './quran-token.js';

const hosts = {
  prelive: {
    auth: 'https://prelive-oauth2.quran.foundation',
    api: 'https://apis-prelive.quran.foundation',
  },
  production: {
    auth: 'https://oauth2.quran.foundation',
    api: 'https://apis.quran.foundation',
  },
} as const;

const transientStatuses = new Set([429, 500, 502, 503, 504]);
const sourceVersion = 'content-api-v4';
const quranLog = new Logger('QuranFoundation');

export { QuranFoundationError };

export type QuranEnvName = keyof typeof hosts;

export type QuranRequest = {
  url: string;
  method: 'GET' | 'POST';
  headers: Record<string, string>;
  body?: string;
};

export type QuranResponse = {
  status: number;
  body: unknown;
};

export type QuranTransport = (request: QuranRequest) => Promise<QuranResponse>;

export type QuranChapter = {
  number: number;
  name: string;
};

export type QuranTranslationResource = {
  id: number;
  name: string;
  languageName: string;
};

export class QuranConfigError extends Error {
  constructor() {
    super('Quran Foundation kimliği yapılandırılmadı.');
  }
}

export class QuranFoundationClient {
  private readonly tokens: QuranTokenManager;
  private readonly log: (message: string) => void;

  constructor(
    private readonly clientId: string,
    clientSecret: string,
    private readonly envName: QuranEnvName,
    private readonly transport: QuranTransport,
    private readonly now: () => number = () => Date.now(),
    private readonly sleep: (ms: number) => Promise<void> = (ms) => new Promise((resolve) => setTimeout(resolve, ms)),
    tokens?: QuranTokenManager,
    log?: (message: string) => void,
    seed = '',
  ) {
    this.tokens = tokens ?? new QuranTokenManager(clientId, clientSecret, hosts[envName].auth, transport, now, seed);
    this.log = log ?? (() => undefined);
  }

  static fromEnv(
    source: Record<string, string | undefined>,
    transport: QuranTransport,
  ): QuranFoundationClient {
    const clientId = source.QF_CLIENT_ID?.trim() ?? '';
    const clientSecret = source.QF_CLIENT_SECRET?.trim() ?? '';
    const envName = (source.QF_ENV?.trim() || 'prelive') as QuranEnvName;
    const production = envName === 'production' || source.NODE_ENV === 'production';
    const seed = production ? '' : (source.QF_ACCESS_TOKEN?.trim() ?? '');
    if (!clientId || !clientSecret || (envName !== 'prelive' && envName !== 'production')) {
      throw new QuranConfigError();
    }
    const tokens = sharedQuranTokenManager(envName, clientId, () => new QuranTokenManager(
      clientId,
      clientSecret,
      hosts[envName].auth,
      transport,
      () => Date.now(),
      seed,
    ));
    return new QuranFoundationClient(
      clientId,
      clientSecret,
      envName,
      transport,
      () => Date.now(),
      undefined,
      tokens,
      (message) => quranLog.log(message),
    );
  }

  async chapters(): Promise<QuranChapter[]> {
    const payload = await this.get('/content/api/v4/chapters');
    const rows = arrayOf(payload, 'chapters');
    return rows.flatMap((row) => {
      const record = asRecord(row);
      const number = numberOf(record?.id);
      const translated = asRecord(record?.translated_name)?.name;
      const name = textOf(translated) || textOf(record?.name_simple);
      return number && name ? [{ number, name }] : [];
    });
  }

  async translations(): Promise<QuranTranslationResource[]> {
    const payload = await this.get('/content/api/v4/resources/translations');
    return arrayOf(payload, 'translations').flatMap((row) => {
      const record = asRecord(row);
      const id = numberOf(record?.id);
      const name = textOf(record?.name) || textOf(record?.author_name);
      const languageName = textOf(record?.language_name);
      return id && name ? [{ id, name, languageName }] : [];
    });
  }

  async hadithPages(ayahKey: string, language: string): Promise<unknown[]> {
    if (!/^\d{1,3}:\d{1,3}$/.test(ayahKey)) {
      throw new QuranFoundationError(400);
    }
    const pages: unknown[] = [];
    let page = 1;
    for (let guard = 0; guard < 40; guard += 1) {
      const params = new URLSearchParams({ page: String(page), limit: '5' });
      if (language) {
        params.set('language', language);
      }
      const payload = await this.get(`/content/api/v4/hadith_references/by_ayah/${ayahKey}/hadiths?${params.toString()}`);
      pages.push(payload);
      if (asRecord(payload)?.has_more !== true) {
        return pages;
      }
      page += 1;
    }
    throw new QuranFoundationError(502);
  }

  async versesByChapter(chapterNumber: number, translationId: number): Promise<unknown[]> {
    const verses: unknown[] = [];
    let page = 1;
    while (page > 0) {
      const payload = await this.get(
        `/content/api/v4/verses/by_chapter/${chapterNumber}?translations=${translationId}&fields=text_uthmani&per_page=50&page=${page}`,
      );
      verses.push(...arrayOf(payload, 'verses'));
      const next = numberOf(asRecord(asRecord(payload)?.pagination)?.next_page);
      page = next ?? 0;
    }
    return verses;
  }

  sourceVersion(): string {
    return sourceVersion;
  }

  private async get(path: string, authRetry = false, transientAttempt = 0): Promise<unknown> {
    const token = await this.tokens.getValidToken();
    const response = await this.transport({
      url: `${hosts[this.envName].api}${path}`,
      method: 'GET',
      headers: {
        Accept: 'application/json',
        'x-auth-token': token,
        'x-client-id': this.clientId,
      },
    });
    if (!authRetry && isInvalidQuranAccessToken(response)) {
      const info = quranErrorInfo(response.body);
      const endpoint = path.split('?')[0] ?? path;
      this.log(`Quran Foundation authentication failed status=${response.status} code=${info.code || 'none'} requestId=${info.requestId || 'none'} endpoint=${endpoint}${info.message ? ` message=${info.message}` : ''}`);
      this.tokens.invalidateIfCurrent(token);
      await this.tokens.getAccessToken(true, token);
      this.log('token refreshed');
      this.log('request retried');
      return this.get(path, true, transientAttempt);
    }
    if (transientStatuses.has(response.status) && transientAttempt < 2) {
      const delay = response.status === 429 ? 500 * (2 ** transientAttempt) : 200 * (2 ** transientAttempt);
      await this.sleep(delay);
      return this.get(path, authRetry, transientAttempt + 1);
    }
    if (response.status < 200 || response.status >= 300) {
      throw new QuranFoundationError(response.status, quranErrorInfo(response.body));
    }
    return response.body;
  }
}

function asRecord(value: unknown): Record<string, unknown> | null {
  return value !== null && typeof value === 'object' && !Array.isArray(value) ? value as Record<string, unknown> : null;
}

function arrayOf(payload: unknown, key: string): unknown[] {
  const rows = asRecord(payload)?.[key];
  return Array.isArray(rows) ? rows : [];
}

function textOf(value: unknown): string {
  return typeof value === 'string' ? value.trim() : '';
}

function numberOf(value: unknown): number | null {
  return typeof value === 'number' && Number.isInteger(value) && value > 0 ? value : null;
}