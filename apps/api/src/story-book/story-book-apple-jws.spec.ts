import { execFileSync } from 'node:child_process';
import { X509Certificate, generateKeyPairSync } from 'node:crypto';
import { existsSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import path from 'node:path';
import { importPKCS8, SignJWT } from 'jose';
import { afterAll, beforeAll, describe, expect, it } from 'vitest';
import { readStoryBookConfig } from './story-book-config.js';
import { createStoryStoreVerifier, type StoryFetch } from './story-book-verifier.js';

const directory = mkdtempSync(path.join(tmpdir(), 'yonababy-apple-'));
let rootPem = '';
let signTransaction: (claims: Record<string, unknown>) => Promise<string> = async () => '';

const input = { store: 'app_store' as const, productId: 'story.book', transactionId: '42', receipt: 'signed' };

function opensslBin(): string {
  const candidates = [process.env.OPENSSL_BIN, '/opt/homebrew/opt/openssl@3/bin/openssl', '/usr/local/opt/openssl@3/bin/openssl', 'openssl']
    .filter((value): value is string => Boolean(value));
  for (const bin of candidates) {
    if (bin.includes('/') && !existsSync(bin)) {
      continue;
    }
    try {
      const version = execFileSync(bin, ['version'], { encoding: 'utf8' });
      if (version.startsWith('OpenSSL 3')) {
        return bin;
      }
    } catch {
      continue;
    }
  }
  throw new Error('OpenSSL 3 is required to build the Apple test chain');
}

function openssl(bin: string, args: string[]) {
  execFileSync(bin, args, { cwd: directory, stdio: 'pipe' });
}

describe('Apple signed story purchase', () => {
  beforeAll(async () => {
    const bin = opensslBin();
    openssl(bin, ['ecparam', '-name', 'prime256v1', '-genkey', '-noout', '-out', 'root.key']);
    openssl(bin, ['req', '-new', '-x509', '-key', 'root.key', '-out', 'root.crt', '-days', '3650', '-subj', '/CN=Test Apple Root', '-addext', 'basicConstraints=critical,CA:TRUE']);
    openssl(bin, ['ecparam', '-name', 'prime256v1', '-genkey', '-noout', '-out', 'mid.key']);
    openssl(bin, ['req', '-new', '-key', 'mid.key', '-out', 'mid.csr', '-subj', '/CN=Test Apple WWDR']);
    writeFileSync(path.join(directory, 'mid.ext'), 'basicConstraints=critical,CA:TRUE\n1.2.840.113635.100.6.2.1=critical,DER:05:00\n');
    openssl(bin, ['x509', '-req', '-in', 'mid.csr', '-CA', 'root.crt', '-CAkey', 'root.key', '-CAcreateserial', '-out', 'mid.crt', '-days', '3650', '-extfile', 'mid.ext']);
    openssl(bin, ['ecparam', '-name', 'prime256v1', '-genkey', '-noout', '-out', 'leaf.key']);
    openssl(bin, ['pkcs8', '-topk8', '-nocrypt', '-in', 'leaf.key', '-out', 'leaf.pkcs8']);
    openssl(bin, ['req', '-new', '-key', 'leaf.key', '-out', 'leaf.csr', '-subj', '/CN=Test Apple Leaf']);
    writeFileSync(path.join(directory, 'leaf.ext'), 'basicConstraints=critical,CA:FALSE\n1.2.840.113635.100.6.11.1=critical,DER:05:00\n');
    openssl(bin, ['x509', '-req', '-in', 'leaf.csr', '-CA', 'mid.crt', '-CAkey', 'mid.key', '-CAcreateserial', '-out', 'leaf.crt', '-days', '3650', '-extfile', 'leaf.ext']);
    rootPem = readFileSync(path.join(directory, 'root.crt'), 'utf8');
    const x5c = ['leaf.crt', 'mid.crt', 'root.crt'].map((name) => new X509Certificate(readFileSync(path.join(directory, name))).raw.toString('base64'));
    const key = await importPKCS8(readFileSync(path.join(directory, 'leaf.pkcs8'), 'utf8'), 'ES256');
    signTransaction = async (claims) => new SignJWT({
      bundleId: 'com.yonababy.app',
      productId: 'story.book',
      transactionId: '42',
      type: 'Non-Consumable',
      environment: 'Sandbox',
      signedDate: Date.now(),
      ...claims,
    }).setProtectedHeader({ alg: 'ES256', x5c }).sign(key);
  });

  afterAll(() => {
    rmSync(directory, { recursive: true, force: true });
  });

  it('accepts the signed StoreKit transaction when Apple rejects the API key', async () => {
    const receipt = await signTransaction({});
    const review = verifier(async () => ({ status: 401, json: async () => ({}) }), [rootPem]);
    await expect(review.verify({ ...input, receipt })).resolves.toEqual({ ok: true, transactionId: '42', productId: 'story.book' });
    const calls: string[] = [];
    const production = verifier(async (url) => {
      calls.push(url);
      return { status: 401, json: async () => ({}) };
    }, [rootPem], 'production');
    await expect(production.verify({ ...input, receipt })).resolves.toEqual({ ok: true, transactionId: '42', productId: 'story.book' });
    expect(calls.map((url) => url.includes('sandbox'))).toEqual([false, true]);
  });

  it('rejects a signed transaction for another app, a refund, or a chain Apple did not sign', async () => {
    const roots = [rootPem];
    const refused = verifier(async () => ({ status: 401, json: async () => ({}) }), roots);
    await expect(refused.verify({ ...input, receipt: await signTransaction({ bundleId: 'com.other.app' }) })).resolves.toEqual({
      ok: false,
      reason: 'product_mismatch',
    });
    await expect(refused.verify({ ...input, receipt: await signTransaction({ revocationDate: Date.now() }) })).resolves.toEqual({
      ok: false,
      reason: 'revoked',
    });
    await expect(refused.verify({ ...input, receipt: await signTransaction({ environment: 'Xcode' }) })).resolves.toEqual({
      ok: false,
      reason: 'invalid',
    });
    const untrusted = verifier(async () => ({ status: 401, json: async () => ({}) }));
    await expect(untrusted.verify({ ...input, receipt: await signTransaction({}) })).resolves.toEqual({ ok: false, reason: 'invalid' });
  });

  it('does not use the device signature when Apple says the transaction is missing', async () => {
    const receipt = await signTransaction({});
    const missing = verifier(async () => ({ status: 404, json: async () => ({}) }), [rootPem]);
    await expect(missing.verify({ ...input, receipt })).resolves.toEqual({ ok: false, reason: 'invalid' });
  });

  it('rejects a store record that carries a revocation date', async () => {
    const info = Buffer.from(JSON.stringify({
      bundleId: 'com.yonababy.app',
      productId: 'story.book',
      transactionId: '42',
      revocationDate: 1_700_000_000_000,
    })).toString('base64url');
    const refunded = verifier(async () => ({ status: 200, json: async () => ({ signedTransactionInfo: `h.${info}.s` }) }));
    await expect(refunded.verify(input)).resolves.toEqual({ ok: false, reason: 'revoked' });
  });
});

function verifier(fetchImpl: StoryFetch, roots?: readonly string[], environment: 'sandbox' | 'production' = 'sandbox') {
  const { privateKey } = generateKeyPairSync('ec', { namedCurve: 'P-256' });
  const config = readStoryBookConfig({
    STORY_BOOK_IOS_PRODUCT_ID: 'story.book',
    APPLE_IAP_ISSUER_ID: 'issuer',
    APPLE_IAP_KEY_ID: 'key',
    APPLE_IAP_PRIVATE_KEY: privateKey.export({ type: 'pkcs8', format: 'pem' }).toString(),
    APPLE_IAP_BUNDLE_ID: 'com.yonababy.app',
    APPLE_IAP_ENVIRONMENT: environment,
  }, 'production');
  return createStoryStoreVerifier(config, fetchImpl, roots);
}
