import { describe, expect, it } from 'vitest';
import {
  QuranFoundationClient,
  QuranFoundationError,
  type QuranRequest,
  type QuranResponse,
} from './quran-foundation.client.js';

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
      return { status: 403, body: {} };
    });
    await expect(forbiddenClient.api.chapters()).rejects.toMatchObject({ status: 403 });
    expect(forbidden).toBe(1);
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
    expect(reads[0]?.url).toContain('limit=10');
    expect(reads[1]?.url).toContain('page=2');
    expect(reads.every((call) => !JSON.stringify(call).includes(secret))).toBe(true);
    await expect(api.hadithPages('2-286', 'tr')).rejects.toBeInstanceOf(QuranFoundationError);
  });
});
