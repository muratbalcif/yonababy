import { describe, expect, it } from 'vitest';
import {
  QuranFoundationClient,
  QuranFoundationError,
  type QuranRequest,
  type QuranResponse,
} from './quran-foundation.client.js';
import { QuranTokenManager, resetQuranTokenManagers } from './quran-token.js';

const secret = 'test-secret';

function client(handler: (request: QuranRequest, calls: QuranRequest[]) => QuranResponse, now = () => 0) {
  const calls: QuranRequest[] = [];
  const transport = async (request: QuranRequest) => {
    calls.push(request);
    return handler(request, calls);
  };
  return {
    calls,
    api: new QuranFoundationClient('client-id', secret, 'prelive', transport, now, async () => undefined),
  };
}

function token(expiresIn = 3600): QuranResponse {
  return { status: 200, body: { access_token: 'token-value', expires_in: expiresIn, token_type: 'bearer' } };
}

describe('Quran Foundation client', () => {
  it('requests a token once and reuses it', async () => {
    const { api, calls } = client((request) => {
      if (request.url.endsWith('/oauth2/token')) {
        return token();
      }
      return { status: 200, body: { chapters: [{ id: 1, name_simple: 'Al-Fatihah', translated_name: { name: 'Fatiha' } }] } };
    });
    await api.chapters();
    await api.chapters();
    expect(calls.filter((call) => call.url.endsWith('/oauth2/token'))).toHaveLength(1);
    expect(calls.some((call) => JSON.stringify(call).includes(secret))).toBe(false);
    expect(calls.filter((call) => call.method === 'GET').every((call) => call.headers['x-auth-token'] === 'token-value')).toBe(true);
  });

  it('reuses a token until the last minute and then requests another', async () => {
    let clock = 0;
    const { api, calls } = client((request) => request.url.endsWith('/oauth2/token') ? token(3600) : { status: 200, body: { chapters: [] } }, () => clock);
    await api.chapters();
    clock = 3_500_000;
    await api.chapters();
    expect(calls.filter((call) => call.url.endsWith('/oauth2/token'))).toHaveLength(1);
    clock = 3_540_000;
    await api.chapters();
    expect(calls.filter((call) => call.url.endsWith('/oauth2/token'))).toHaveLength(2);
  });

  it('refreshes a token that is inside the renewal window', async () => {
    let clock = 0;
    const { api, calls } = client((request) => request.url.endsWith('/oauth2/token') ? token(10) : { status: 200, body: { chapters: [] } }, () => clock);
    await api.chapters();
    clock = 6_000;
    await api.chapters();
    expect(calls.filter((call) => call.url.endsWith('/oauth2/token'))).toHaveLength(2);
  });

  it('clears the token and retries once after 401', async () => {
    let contentCalls = 0;
    const { api, calls } = client((request) => {
      if (request.url.endsWith('/oauth2/token')) {
        return token();
      }
      contentCalls += 1;
      return contentCalls === 1 ? { status: 401, body: { message: 'unauthorized' } } : { status: 200, body: { chapters: [] } };
    });
    await api.chapters();
    expect(calls.filter((call) => call.url.endsWith('/oauth2/token'))).toHaveLength(2);
    expect(contentCalls).toBe(2);
  });

  it('retries 429 twice and does not retry 403', async () => {
    let limited = 0;
    const limitedClient = client((request) => {
      if (request.url.endsWith('/oauth2/token')) {
        return token();
      }
      limited += 1;
      return { status: 429, body: {} };
    });
    await expect(limitedClient.api.chapters()).rejects.toBeInstanceOf(QuranFoundationError);
    expect(limited).toBe(3);

    let forbidden = 0;
    const forbiddenClient = client((request) => {
      if (request.url.endsWith('/oauth2/token')) {
        return token();
      }
      forbidden += 1;
      return { status: 403, body: { code: 'invalid_access_token' } };
    });
    await expect(forbiddenClient.api.chapters()).rejects.toMatchObject({ status: 403 });
    expect(forbidden).toBe(1);
    expect(forbiddenClient.calls.filter((call) => call.url.endsWith('/oauth2/token'))).toHaveLength(1);
  });

  it('reads hadiths by ayah with the documented path and stops when has_more is false', async () => {
    const { api, calls } = client((request) => {
      if (request.url.endsWith('/oauth2/token')) {
        return token();
      }
      const page = new URL(request.url).searchParams.get('page');
      return {
        status: 200,
        body: { hadiths: [], page: Number(page), limit: 10, has_more: page === '1', language: 'tr', direction: 'ltr' },
      };
    });
    const pages = await api.hadithPages('2:286', 'tr');
    const reads = calls.filter((call) => call.method === 'GET');
    expect(pages).toHaveLength(2);
    expect(reads[0]?.url).toContain('/content/api/v4/hadith_references/by_ayah/2:286/hadiths?');
    expect(reads[0]?.url).toContain('language=tr');
    expect(reads[0]?.url).toContain('limit=5');
    expect(reads[1]?.url).toContain('page=2');
    expect(reads.every((call) => !JSON.stringify(call).includes(secret))).toBe(true);
    await expect(api.hadithPages('2-286', 'tr')).rejects.toBeInstanceOf(QuranFoundationError);
  });
});

const requestId = 'dd332803-9f0a-49ae-b53c-62bf2066d5af';

function authClient(content: (request: QuranRequest, attempt: number) => QuranResponse) {
  const calls: QuranRequest[] = [];
  const logs: string[] = [];
  let contentAttempts = 0;
  let tokenAttempts = 0;
  const transport = async (request: QuranRequest) => {
    calls.push(request);
    if (request.url.endsWith('/oauth2/token')) {
      tokenAttempts += 1;
      const accessToken = tokenAttempts === 1 ? 'expired-token' : `fresh-token-${tokenAttempts}`;
      return { status: 200, body: { access_token: accessToken, expires_in: 3600, token_type: 'bearer' } };
    }
    contentAttempts += 1;
    return content(request, contentAttempts);
  };
  return {
    calls,
    logs,
    api: new QuranFoundationClient('client-id', secret, 'prelive', transport, () => 0, async () => undefined, undefined, (message) => logs.push(message)),
    tokens: () => calls.filter((call) => call.url.endsWith('/oauth2/token')),
  };
}

describe('Quran Foundation access token', () => {
  it('reuses a valid token without another token request', async () => {
    const { api, tokens } = authClient(() => ({ status: 200, body: { chapters: [] } }));
    await api.chapters();
    await api.chapters();
    expect(tokens()).toHaveLength(1);
    expect(tokens()[0]?.body).toBe('grant_type=client_credentials&scope=content');
    expect(tokens()[0]?.body).not.toContain('refresh_token');
  });

  it('refreshes once after 401 and retries the request', async () => {
    const { api, calls, tokens } = authClient((request, attempt) => (
      attempt === 1 ? { status: 401, body: { message: 'unauthorized' } } : { status: 200, body: { chapters: [] } }
    ));
    await api.chapters();
    expect(tokens()).toHaveLength(2);
    expect(calls.filter((call) => call.method === 'GET')).toHaveLength(2);
    expect(calls.filter((call) => call.method === 'GET')[1]?.headers['x-auth-token']).toBe('fresh-token-2');
  });

  it('refreshes once when the body code is invalid_access_token', async () => {
    const { api, logs, tokens } = authClient((request, attempt) => (
      attempt === 1
        ? { status: 401, body: { code: 'invalid_access_token', message: 'Oturum doğrulanamadı.', requestId } }
        : { status: 200, body: { chapters: [] } }
    ));
    await api.chapters();
    expect(tokens()).toHaveLength(2);
    expect(logs.join('\n')).toContain(`requestId=${requestId}`);
    expect(logs.join('\n')).toContain('token refreshed');
    expect(logs.join('\n')).toContain('request retried');
    expect(logs.join('\n')).toContain('status=401');
    expect(logs.join('\n')).toContain('code=invalid_access_token');
    expect(logs.join('\n')).toContain('endpoint=/content/api/v4/chapters');
    expect(logs.join('\n')).not.toContain('expired-token');
    expect(logs.join('\n')).not.toContain('fresh-token');
    expect(logs.join('\n')).not.toContain(secret);
    expect(logs.join('\n')).not.toContain('Authorization');
  });

  it('stops after the retried request is unauthorized again', async () => {
    const { api, tokens } = authClient(() => ({ status: 401, body: { code: 'invalid_access_token', requestId } }));
    await expect(api.chapters()).rejects.toMatchObject({ status: 401, code: 'invalid_access_token' });
    expect(tokens()).toHaveLength(2);
  });

  it('refreshes a gateway invalid_token once and stops if the retry is still unauthorized', async () => {
    const gateway = { message: 'The access token is not a valid JWT', type: 'invalid_token', success: false };
    const refreshed = authClient((request, attempt) => (
      attempt === 1 ? { status: 401, body: gateway } : { status: 200, body: { chapters: [] } }
    ));
    await refreshed.api.chapters();
    expect(refreshed.tokens()).toHaveLength(2);

    const stopped = authClient(() => ({ status: 401, body: gateway }));
    await expect(stopped.api.chapters()).rejects.toMatchObject({ status: 401, code: 'invalid_token' });
    expect(stopped.tokens()).toHaveLength(2);
  });

  it('uses one token refresh for ten concurrent unauthorized requests', async () => {
    const { api, tokens } = authClient((request, attempt) => (
      request.headers['x-auth-token'] === 'expired-token'
        ? { status: 401, body: { code: 'invalid_access_token', requestId } }
        : { status: 200, body: { chapters: [] } }
    ));
    await Promise.all(Array.from({ length: 10 }, () => api.chapters()));
    expect(tokens()).toHaveLength(2);
  });

  it('does not treat 500 as an access token failure', async () => {
    const { api, tokens } = authClient(() => ({ status: 500, body: { code: 'invalid_access_token', requestId } }));
    await expect(api.chapters()).rejects.toMatchObject({ status: 500 });
    expect(tokens()).toHaveLength(1);
  });

  it('shares one authentication request between two parallel refreshes', async () => {
    let release: (response: QuranResponse) => void = () => undefined;
    const gate = new Promise<QuranResponse>((resolve) => {
      release = resolve;
    });
    let authCalls = 0;
    const manager = new QuranTokenManager('client-id', secret, 'https://oauth2.quran.foundation', async () => {
      authCalls += 1;
      return gate;
    }, () => 0);
    const pending = Promise.all([manager.getValidToken(), manager.getValidToken()]);
    expect(authCalls).toBe(1);
    release({ status: 200, body: { access_token: 'shared-token', expires_in: 3600, token_type: 'bearer' } });
    await expect(pending).resolves.toEqual(['shared-token', 'shared-token']);
    await expect(manager.getValidToken()).resolves.toBe('shared-token');
    expect(authCalls).toBe(1);
  });

  it('keeps a newer token when an older request is invalidated', async () => {
    const calls: QuranRequest[] = [];
    let issued = 0;
    const manager = new QuranTokenManager('client-id', secret, 'https://oauth2.quran.foundation', async (request) => {
      calls.push(request);
      issued += 1;
      return { status: 200, body: { access_token: issued === 1 ? 'newer-token' : 'should-not-issue', expires_in: 3600 } };
    }, () => 0);
    await manager.getValidToken();
    manager.invalidateIfCurrent('expired-token');
    await expect(manager.getValidToken()).resolves.toBe('newer-token');
    await expect(manager.getAccessToken(true, 'expired-token')).resolves.toBe('newer-token');
    expect(calls).toHaveLength(1);
    expect(calls[0]?.url).toBe('https://oauth2.quran.foundation/oauth2/token');
  });

  it('keeps prelive and production tokens apart and ignores a static production token', async () => {
    resetQuranTokenManagers();
    const calls: QuranRequest[] = [];
    const transport = async (request: QuranRequest): Promise<QuranResponse> => {
      calls.push(request);
      if (request.url.endsWith('/oauth2/token')) {
        return { status: 200, body: { access_token: request.url.includes('prelive') ? 'prelive-issued' : 'production-issued', expires_in: 3600 } };
      }
      return { status: 200, body: { chapters: [] } };
    };
    const prelive = QuranFoundationClient.fromEnv({
      QF_CLIENT_ID: 'prelive-client',
      QF_CLIENT_SECRET: secret,
      QF_ENV: 'prelive',
      QF_ACCESS_TOKEN: 'prelive-seed',
    }, transport);
    const production = QuranFoundationClient.fromEnv({
      QF_CLIENT_ID: 'production-client',
      QF_CLIENT_SECRET: secret,
      QF_ENV: 'production',
      NODE_ENV: 'production',
      QF_ACCESS_TOKEN: 'static-production-token',
    }, transport);
    await prelive.chapters();
    await production.chapters();
    const reads = calls.filter((call) => call.method === 'GET');
    expect(reads[0]?.headers['x-auth-token']).toBe('prelive-seed');
    expect(reads[0]?.url.startsWith('https://apis-prelive.quran.foundation')).toBe(true);
    expect(reads[1]?.headers['x-auth-token']).toBe('production-issued');
    expect(calls.some((call) => JSON.stringify(call).includes('static-production-token'))).toBe(false);
    expect(calls.some((call) => call.url === 'https://oauth2.quran.foundation/oauth2/token')).toBe(true);
    expect(calls.some((call) => call.url.includes('prelive') && call.url.endsWith('/oauth2/token'))).toBe(false);
    resetQuranTokenManagers();
  });

  it('loads a production hadith page for HadithService without QF_ACCESS_TOKEN', async () => {
    resetQuranTokenManagers();
    const calls: QuranRequest[] = [];
    const saved = {
      QF_CLIENT_ID: process.env.QF_CLIENT_ID,
      QF_CLIENT_SECRET: process.env.QF_CLIENT_SECRET,
      QF_ACCESS_TOKEN: process.env.QF_ACCESS_TOKEN,
      QF_ENV: process.env.QF_ENV,
      NODE_ENV: process.env.NODE_ENV,
      QF_TRANSLATION_LANGUAGE: process.env.QF_TRANSLATION_LANGUAGE,
    };
    delete process.env.QF_ACCESS_TOKEN;
    process.env.QF_CLIENT_ID = 'prod-client';
    process.env.QF_CLIENT_SECRET = secret;
    process.env.QF_ENV = 'production';
    process.env.NODE_ENV = 'production';
    process.env.QF_TRANSLATION_LANGUAGE = 'tr';
    const transport = async (request: QuranRequest): Promise<QuranResponse> => {
      calls.push(request);
      if (request.url.endsWith('/oauth2/token')) {
        return { status: 200, body: { access_token: 'issued-token', expires_in: 3600, token_type: 'bearer' } };
      }
      return {
        status: 200,
        body: {
          hadiths: [{ urn: 1, collection: 'bukhari', hadithNumber: '1', hadith: [{ lang: 'ar', body: 'metin' }] }],
          has_more: false,
        },
      };
    };
    try {
      const fromProcess = QuranFoundationClient.fromEnv(process.env, transport);
      const pages = await fromProcess.hadithPages('2:286', 'ar');
      await fromProcess.hadithPages('2:255', 'ar');
      expect(pages[0]).toMatchObject({ hadiths: [{ urn: 1 }] });
      const issued = calls.filter((call) => call.url === 'https://oauth2.quran.foundation/oauth2/token');
      expect(issued).toHaveLength(1);
      expect(calls.filter((call) => call.method === 'GET').every((call) => call.headers['x-auth-token'] === 'issued-token')).toBe(true);
      expect(JSON.stringify(calls)).not.toContain(secret);
      expect(calls.some((call) => call.headers['x-auth-token'] === 'issued-token')).toBe(true);
    } finally {
      for (const [key, value] of Object.entries(saved)) {
        if (value === undefined) {
          delete process.env[key];
        } else {
          process.env[key] = value;
        }
      }
      resetQuranTokenManagers();
    }
  });
});
