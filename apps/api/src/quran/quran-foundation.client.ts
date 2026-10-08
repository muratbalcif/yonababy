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

export class QuranFoundationError extends Error {
  constructor(readonly status: number) {
    super(`Quran Foundation isteği başarısız oldu (${status}).`);
  }
}

export class QuranFoundationClient {
  private cached: { value: string; expiresAt: number } | null = null;
  private pending: Promise<string> | null = null;

  constructor(
    private readonly clientId: string,
    private readonly clientSecret: string,
    private readonly envName: QuranEnvName,
    private readonly transport: QuranTransport,
    private readonly now: () => number = () => Date.now(),
    private readonly sleep: (ms: number) => Promise<void> = (ms) => new Promise((resolve) => setTimeout(resolve, ms)),
  ) {}

  static fromEnv(
    source: Record<string, string | undefined>,
    transport: QuranTransport,
  ): QuranFoundationClient {
    const clientId = source.QF_CLIENT_ID?.trim() ?? '';
    const clientSecret = source.QF_CLIENT_SECRET?.trim() ?? '';
    const envName = (source.QF_ENV?.trim() || 'prelive') as QuranEnvName;
    if (!clientId || !clientSecret || (envName !== 'prelive' && envName !== 'production')) {
      throw new QuranConfigError();
    }
    return new QuranFoundationClient(clientId, clientSecret, envName, transport);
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
      const params = new URLSearchParams({ page: String(page), limit: '10' });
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

  private async get(path: string, refreshed = false, transientAttempt = 0): Promise<unknown> {
    const token = await this.accessToken();
    const response = await this.transport({
      url: `${hosts[this.envName].api}${path}`,
      method: 'GET',
      headers: {
        Accept: 'application/json',
        'x-auth-token': token,
        'x-client-id': this.clientId,
      },
    });
    if (response.status === 401 && !refreshed) {
      this.cached = null;
      return this.get(path, true, transientAttempt);
    }
    if (transientStatuses.has(response.status) && transientAttempt < 2) {
      await this.sleep(200 * (transientAttempt + 1));
      return this.get(path, refreshed, transientAttempt + 1);
    }
    if (response.status < 200 || response.status >= 300) {
      throw new QuranFoundationError(response.status);
    }
    return response.body;
  }

  private accessToken(): Promise<string> {
    if (this.cached && this.cached.expiresAt > this.now()) {
      return Promise.resolve(this.cached.value);
    }
    this.pending ??= this.requestToken().finally(() => {
      this.pending = null;
    });
    return this.pending;
  }

  private async requestToken(): Promise<string> {
    const response = await this.transport({
      url: `${hosts[this.envName].auth}/oauth2/token`,
      method: 'POST',
      headers: {
        Authorization: `Basic ${Buffer.from(`${this.clientId}:${this.clientSecret}`).toString('base64')}`,
        'Content-Type': 'application/x-www-form-urlencoded',
        Accept: 'application/json',
      },
      body: 'grant_type=client_credentials&scope=content',
    });
    const record = asRecord(response.body);
    const token = textOf(record?.access_token);
    const expiresIn = numberOf(record?.expires_in) ?? 3600;
    if (response.status < 200 || response.status >= 300 || !token) {
      throw new QuranFoundationError(response.status || 401);
    }
    const skew = Math.min(60, Math.max(5, Math.floor(expiresIn / 10)));
    this.cached = { value: token, expiresAt: this.now() + Math.max(1, expiresIn - skew) * 1000 };
    return token;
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