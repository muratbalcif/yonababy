import { chmodSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import path from 'node:path';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { readStoryBookConfig } from './story-book-config.js';
import { createStoryStoreVerifier } from './story-book-verifier.js';

const email = 'play@yonababy.iam.gserviceaccount.com';
const privateKey = '-----BEGIN PRIVATE KEY-----\\nline\\n-----END PRIVATE KEY-----';
const account = { client_email: email, private_key: privateKey };
const expectedKey = '-----BEGIN PRIVATE KEY-----\nline\n-----END PRIVATE KEY-----';

function source(extra: Record<string, unknown> = {}) {
  return {
    STORY_BOOK_ANDROID_PRODUCT_ID: 'story.book',
    GOOGLE_PLAY_PACKAGE_NAME: 'com.yonababy.app',
    ...extra,
  };
}

describe('Google Play service account config', () => {
  const directories: string[] = [];

  afterEach(() => {
    vi.restoreAllMocks();
    for (const directory of directories.splice(0)) {
      rmSync(directory, { recursive: true, force: true });
    }
  });

  it('keeps an inline JSON account and turns escaped newlines into real line breaks', () => {
    const config = readStoryBookConfig(source({
      GOOGLE_PLAY_SERVICE_ACCOUNT_JSON: JSON.stringify(account),
    }), 'production');
    expect(config.androidProductId).toBe('story.book');
    expect(config.play).toEqual({
      packageName: 'com.yonababy.app',
      clientEmail: email,
      privateKey: expectedKey,
    });
  });

  it('reads an absolute service account file without logging its contents', () => {
    const directory = mkdtempSync(path.join(tmpdir(), 'yonababy-play-'));
    directories.push(directory);
    const file = path.join(directory, 'google-play-service-account.json');
    writeFileSync(file, JSON.stringify(account));
    const log = vi.spyOn(console, 'log').mockImplementation(() => undefined);
    const error = vi.spyOn(console, 'error').mockImplementation(() => undefined);
    const warn = vi.spyOn(console, 'warn').mockImplementation(() => undefined);

    const config = readStoryBookConfig(source({
      GOOGLE_PLAY_SERVICE_ACCOUNT_JSON: file,
    }), 'production');

    expect(config.play?.clientEmail).toBe(email);
    expect(config.play?.privateKey).toBe(expectedKey);
    expect(config.play?.packageName).toBe('com.yonababy.app');
    const logged = [log, error, warn].flatMap((spy) => spy.mock.calls.flat()).join('\n');
    expect(logged).not.toContain(email);
    expect(logged).not.toContain('BEGIN PRIVATE KEY');
    expect(logged).not.toContain(file);
  });

  it('ignores a relative path even when that file holds a valid account', () => {
    const directory = mkdtempSync(path.join(process.cwd(), '.play-account-'));
    directories.push(directory);
    const file = path.join(directory, 'account.json');
    writeFileSync(file, JSON.stringify(account));
    const relative = path.relative(process.cwd(), file);
    expect(path.isAbsolute(relative)).toBe(false);

    const config = readStoryBookConfig(source({
      GOOGLE_PLAY_SERVICE_ACCOUNT_JSON: relative,
    }), 'production');

    expect(config.play).toBeNull();
  });

  it('rejects invalid JSON text and a file that is not JSON', () => {
    const directory = mkdtempSync(path.join(tmpdir(), 'yonababy-play-'));
    directories.push(directory);
    const file = path.join(directory, 'account.json');
    writeFileSync(file, '{not json');

    expect(readStoryBookConfig(source({
      GOOGLE_PLAY_SERVICE_ACCOUNT_JSON: '{not json',
    }), 'test').play).toBeNull();
    expect(readStoryBookConfig(source({
      GOOGLE_PLAY_SERVICE_ACCOUNT_JSON: file,
    }), 'test').play).toBeNull();
  });

  it('treats a missing or unreadable account file as not configured', () => {
    const directory = mkdtempSync(path.join(tmpdir(), 'yonababy-play-'));
    directories.push(directory);
    const missing = path.join(directory, 'missing.json');
    const blocked = path.join(directory, 'blocked.json');
    writeFileSync(blocked, JSON.stringify(account));
    chmodSync(blocked, 0);

    expect(readStoryBookConfig(source({
      GOOGLE_PLAY_SERVICE_ACCOUNT_JSON: missing,
    }), 'production').play).toBeNull();
    expect(readStoryBookConfig(source({
      GOOGLE_PLAY_SERVICE_ACCOUNT_JSON: blocked,
    }), 'production').play).toBeNull();

    chmodSync(blocked, 0o600);
  });

  it('rejects an account file or JSON text that lacks the client email or private key', () => {
    const directory = mkdtempSync(path.join(tmpdir(), 'yonababy-play-'));
    directories.push(directory);
    const file = path.join(directory, 'account.json');
    writeFileSync(file, JSON.stringify({ client_email: email }));

    expect(readStoryBookConfig(source({
      GOOGLE_PLAY_SERVICE_ACCOUNT_JSON: JSON.stringify({ private_key: privateKey }),
    }), 'test').play).toBeNull();
    expect(readStoryBookConfig(source({
      GOOGLE_PLAY_SERVICE_ACCOUNT_JSON: JSON.stringify({}),
    }), 'test').play).toBeNull();
    expect(readStoryBookConfig(source({
      GOOGLE_PLAY_SERVICE_ACCOUNT_JSON: file,
    }), 'test').play).toBeNull();
  });

  it('keeps the product id and package name required', () => {
    const json = JSON.stringify(account);
    expect(readStoryBookConfig(source({
      STORY_BOOK_ANDROID_PRODUCT_ID: '',
      GOOGLE_PLAY_SERVICE_ACCOUNT_JSON: json,
    }), 'test').play).toBeNull();
    expect(readStoryBookConfig(source({
      GOOGLE_PLAY_PACKAGE_NAME: ' ',
      GOOGLE_PLAY_SERVICE_ACCOUNT_JSON: json,
    }), 'test').play).toBeNull();
  });

  it('does not ask Google Play when the product id does not match', async () => {
    const config = readStoryBookConfig(source({
      GOOGLE_PLAY_SERVICE_ACCOUNT_JSON: JSON.stringify(account),
    }), 'test');
    const fetchImpl = vi.fn();
    const verifier = createStoryStoreVerifier(config, fetchImpl);
    await expect(verifier.verify({
      store: 'play',
      productId: 'other.product',
      transactionId: 'tx',
      receipt: 'token',
    })).resolves.toEqual({ ok: false, reason: 'product_mismatch' });
    expect(fetchImpl).not.toHaveBeenCalled();
  });
});
