import { describe, expect, it } from 'vitest';
import { isAllowedOrigin } from '../configure-app.js';
import { readApiEnv } from './env.js';

const secret = 'dev-only-change-me-not-a-production-secret-32';
const databaseUrl = 'postgresql://yonababy:yonababy@127.0.0.1:55432/yonababy';

function env(overrides: Record<string, string>) {
  const nodeEnv = overrides.NODE_ENV ?? 'development';
  return readApiEnv({
    DATABASE_URL: databaseUrl,
    AUTH_ACCESS_TOKEN_SECRET: nodeEnv === 'production'
      ? 'production-test-secret-at-least-32-chars'
      : secret,
    ...(nodeEnv === 'production'
      ? { QF_CLIENT_ID: 'qf-client', QF_CLIENT_SECRET: 'qf-secret' }
      : {}),
    ...overrides,
  });
}

describe('cors origins', () => {
  it('adds the loopback admin origin only for development defaults', () => {
    const development = env({ NODE_ENV: 'development' });
    const production = env({ NODE_ENV: 'production' });
    expect(development.corsOrigins).toContain('http://127.0.0.1:3000');
    expect(development.corsOrigins).toContain('http://localhost:3000');
    expect(production.corsOrigins).not.toContain('http://127.0.0.1:3000');
    expect(production.corsOrigins).toEqual([
      'http://localhost:3000',
      'http://localhost:8081',
      'https://admin.yonababy.com',
    ]);
  });

  it('keeps an explicit list and rejects a wildcard', () => {
    const listed = env({ NODE_ENV: 'production', CORS_ORIGINS: 'https://admin.yonababy.app' });
    expect(listed.corsOrigins).toEqual(['https://admin.yonababy.app', 'https://admin.yonababy.com']);
    expect(isAllowedOrigin('https://admin.yonababy.com', listed.corsOrigins)).toBe(true);
    expect(() => env({ NODE_ENV: 'development', CORS_ORIGINS: '*' })).toThrow('CORS_ORIGINS must list explicit origins');
    expect(isAllowedOrigin('http://127.0.0.1:3000', listed.corsOrigins)).toBe(false);
    expect(isAllowedOrigin('http://127.0.0.1:3000', ['http://127.0.0.1:3000'])).toBe(true);
    expect(isAllowedOrigin(undefined, ['http://localhost:3000'])).toBe(true);
  });

  it('requires Quran Foundation client credentials only in production', () => {
    expect(env({ NODE_ENV: 'development' }).nodeEnv).toBe('development');
    expect(() => env({ NODE_ENV: 'production', QF_CLIENT_ID: '' })).toThrow('QF_CLIENT_ID is required in production');
    expect(() => env({ NODE_ENV: 'production', QF_CLIENT_SECRET: '' })).toThrow('QF_CLIENT_SECRET is required in production');
    expect(env({ NODE_ENV: 'production', QF_ACCESS_TOKEN: '' }).nodeEnv).toBe('production');
  });
});
