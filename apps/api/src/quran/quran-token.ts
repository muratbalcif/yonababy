export type QuranHttpRequest = {
  url: string;
  method: 'GET' | 'POST';
  headers: Record<string, string>;
  body?: string;
};

export type QuranHttpResponse = {
  status: number;
  body: unknown;
};

export type QuranHttp = (request: QuranHttpRequest) => Promise<QuranHttpResponse>;

export class QuranFoundationError extends Error {
  readonly code: string;
  readonly requestId: string;

  constructor(
    readonly status: number,
    info?: { code?: string; requestId?: string; message?: string },
  ) {
    super(safeProviderMessage(info?.message ?? '') || `Quran Foundation isteği başarısız oldu (${status}).`);
    this.code = info?.code ?? '';
    this.requestId = info?.requestId ?? '';
  }
}

const blockedStatuses = new Set([403, 429, 500, 502, 503, 504]);

export function isInvalidQuranAccessToken(response: QuranHttpResponse): boolean {
  if (response.status >= 200 && response.status < 300) {
    return false;
  }
  if (blockedStatuses.has(response.status)) {
    return false;
  }
  if (response.status === 401) {
    return true;
  }
  const code = quranErrorInfo(response.body).code;
  return code === 'invalid_access_token' || code === 'invalid_token';
}

export function quranRequestId(body: unknown): string {
  const value = asRecord(body)?.requestId;
  return requestIdOf(value);
}

export function quranErrorInfo(body: unknown): { code: string; requestId: string; message: string } {
  const record = asRecord(body);
  const nested = asRecord(record?.error);
  const code = textOf(record?.code) || textOf(nested?.code) || textOf(record?.type);
  const requestId = requestIdOf(record?.requestId) || requestIdOf(nested?.requestId);
  const message = safeProviderMessage(textOf(record?.message) || textOf(nested?.message));
  return { code, requestId, message };
}

function requestIdOf(value: unknown): string {
  return typeof value === 'string' && /^[A-Za-z0-9-]{8,80}$/.test(value) ? value : '';
}

function safeProviderMessage(value: string): string {
  if (!value || /bearer|access_token|client_secret|authorization/i.test(value)) {
    return '';
  }
  return value.slice(0, 180);
}

const tokenSkewMs = 60_000;

export class QuranTokenManager {
  private accessToken?: string;
  private expiresAt = 0;
  private refreshPromise?: Promise<string>;

  constructor(
    private readonly clientId: string,
    private readonly clientSecret: string,
    private readonly authUrl: string,
    private readonly transport: QuranHttp,
    private readonly now: () => number = () => Date.now(),
    seed = '',
  ) {
    if (seed) {
      this.accessToken = seed;
      this.expiresAt = Number.MAX_SAFE_INTEGER;
    }
  }

  getValidToken(): Promise<string> {
    return this.getAccessToken(false);
  }

  getAccessToken(force: boolean, failedToken?: string): Promise<string> {
    if (this.accessToken && this.expiresAt > this.now()) {
      if (!force || (failedToken !== undefined && this.accessToken !== failedToken)) {
        return Promise.resolve(this.accessToken);
      }
    }
    return this.refresh();
  }

  invalidateIfCurrent(expected: string): void {
    if (this.accessToken === expected) {
      this.accessToken = undefined;
      this.expiresAt = 0;
    }
  }

  private refresh(): Promise<string> {
    if (this.refreshPromise) {
      return this.refreshPromise;
    }
    const pending = this.requestNewToken().finally(() => {
      if (this.refreshPromise === pending) {
        this.refreshPromise = undefined;
      }
    });
    this.refreshPromise = pending;
    return pending;
  }

  private async requestNewToken(): Promise<string> {
    const response = await this.transport({
      url: `${this.authUrl}/oauth2/token`,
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
      throw new QuranFoundationError(response.status || 401, quranErrorInfo(response.body));
    }
    this.accessToken = token;
    this.expiresAt = this.now() + expiresIn * 1000 - tokenSkewMs;
    return token;
  }
}

const pools = new Map<string, QuranTokenManager>();

export function sharedQuranTokenManager(
  envName: string,
  clientId: string,
  create: () => QuranTokenManager,
): QuranTokenManager {
  const key = `${envName}:${clientId}`;
  const existing = pools.get(key);
  if (existing) {
    return existing;
  }
  const created = create();
  pools.set(key, created);
  return created;
}

export function resetQuranTokenManagers(): void {
  pools.clear();
}

function asRecord(value: unknown): Record<string, unknown> | null {
  return value !== null && typeof value === 'object' && !Array.isArray(value) ? value as Record<string, unknown> : null;
}

function textOf(value: unknown): string {
  return typeof value === 'string' ? value.trim() : '';
}

function numberOf(value: unknown): number | null {
  return typeof value === 'number' && Number.isInteger(value) && value > 0 ? value : null;
}
