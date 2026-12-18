import { Logger } from '@nestjs/common';
import { JWT } from 'google-auth-library';
import { importPKCS8, SignJWT } from 'jose';
import { verifyAppleSignedTransaction, type AppleSignedTransaction } from './apple-jws.js';
import { storeConfigured, type StoryBookConfig } from './story-book-config.js';
import type { StoryStoreName } from './story-book.store.js';

export type StoryVerifyInput = {
  store: StoryStoreName;
  productId: string;
  transactionId: string;
  receipt: string;
};

export type StoryVerifyResult =
  | { ok: true; transactionId: string; productId: string }
  | { ok: false; reason: 'not_configured' | 'invalid' | 'product_mismatch' | 'revoked' };

export type StoryFetch = (url: string, init: { headers: Record<string, string> }) => Promise<{
  status: number;
  json: () => Promise<unknown>;
}>;

export interface StoryStoreVerifier {
  configured(store: StoryStoreName): boolean;
  verify(input: StoryVerifyInput): Promise<StoryVerifyResult>;
}

export function createStoryStoreVerifier(
  config: StoryBookConfig,
  fetchImpl: StoryFetch = defaultFetch,
  appleRoots?: readonly string[],
): StoryStoreVerifier {
  return {
    configured(store) {
      return storeConfigured(config, store);
    },
    async verify(input) {
      if (!storeConfigured(config, input.store)) {
        return { ok: false, reason: 'not_configured' };
      }
      if (input.store === 'app_store') {
        return verifyApple(config, input, fetchImpl, appleRoots);
      }
      return verifyPlay(config, input, fetchImpl);
    },
  };
}

async function verifyApple(
  config: StoryBookConfig,
  input: StoryVerifyInput,
  fetchImpl: StoryFetch,
  appleRoots?: readonly string[],
): Promise<StoryVerifyResult> {
  const apple = config.apple;
  if (!apple || input.productId !== config.iosProductId) {
    return { ok: false, reason: 'product_mismatch' };
  }
  const logger = new Logger('StoryBookVerifier');
  let token: string | null = null;
  try {
    token = await appleToken(apple);
  } catch {
    logger.warn('story_book_apple_token_failed');
  }
  const transactionPath = `/inApps/v1/transactions/${encodeURIComponent(input.transactionId)}`;
  let productionStatus = 0;
  let responseStatus = 0;
  if (token) {
    // Production credentials can verify sandbox purchases by retrying against Apple's sandbox API.
    // Until the app's first App Store release the production API answers 401 even with a valid key, so App Review
    // purchases only exist in sandbox. A bad key is refused by sandbox too; the signed StoreKit transaction still counts.
    let response = await fetchImpl(`${apple.host}${transactionPath}`, {
      headers: { Authorization: `Bearer ${token}` },
    });
    productionStatus = response.status;
    if ((productionStatus === 404 || productionStatus === 401) && apple.host === 'https://api.storekit.itunes.apple.com') {
      response = await fetchImpl(`https://api.storekit-sandbox.itunes.apple.com${transactionPath}`, {
        headers: { Authorization: `Bearer ${token}` },
      });
    }
    responseStatus = response.status;
    if (responseStatus >= 200 && responseStatus < 300) {
      const body = await response.json() as { signedTransactionInfo?: unknown };
      const payload = typeof body.signedTransactionInfo === 'string' ? decodeJwsPayload(body.signedTransactionInfo) : null;
      return appleDecision(config, input, payload);
    }
  }
  if (!token || responseStatus === 401) {
    const signed = await verifyAppleSignedTransaction(input.receipt, appleRoots);
    const decision = signed ? appleDecision(config, input, signed) : null;
    if (decision?.ok) {
      logger.warn(`story_book_apple_key_rejected first=${productionStatus} last=${responseStatus}`);
      return decision;
    }
    if (decision && !decision.ok) {
      return decision;
    }
  }
  logger.warn(`story_book_apple_rejected first=${productionStatus} last=${responseStatus}`);
  return { ok: false, reason: 'invalid' };
}

function appleDecision(
  config: StoryBookConfig,
  input: StoryVerifyInput,
  payload: { bundleId?: unknown; productId?: unknown; transactionId?: unknown; revoked?: boolean } | AppleSignedTransaction | null,
): StoryVerifyResult {
  const apple = config.apple;
  if (!apple || !payload) {
    return { ok: false, reason: 'invalid' };
  }
  if (payload.bundleId !== apple.bundleId || payload.productId !== config.iosProductId) {
    return { ok: false, reason: 'product_mismatch' };
  }
  if (payload.revoked === true) {
    return { ok: false, reason: 'revoked' };
  }
  if (typeof payload.transactionId !== 'string' || payload.transactionId !== input.transactionId) {
    return { ok: false, reason: 'invalid' };
  }
  return { ok: true, transactionId: payload.transactionId, productId: config.iosProductId };
}

async function verifyPlay(config: StoryBookConfig, input: StoryVerifyInput, fetchImpl: StoryFetch): Promise<StoryVerifyResult> {
  const play = config.play;
  if (!play || input.productId !== config.androidProductId || !input.receipt) {
    return { ok: false, reason: 'product_mismatch' };
  }
  const access = await new JWT({
    email: play.clientEmail,
    key: play.privateKey,
    scopes: ['https://www.googleapis.com/auth/androidpublisher'],
  }).getAccessToken();
  if (!access.token) {
    return { ok: false, reason: 'invalid' };
  }
  const url = `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${encodeURIComponent(play.packageName)}/purchases/products/${encodeURIComponent(config.androidProductId)}/tokens/${encodeURIComponent(input.receipt)}`;
  const response = await fetchImpl(url, { headers: { Authorization: `Bearer ${access.token}` } });
  if (response.status < 200 || response.status >= 300) {
    return { ok: false, reason: 'invalid' };
  }
  const body = await response.json() as { purchaseState?: unknown };
  if (body.purchaseState !== 0) {
    return { ok: false, reason: 'invalid' };
  }
  return { ok: true, transactionId: input.receipt, productId: config.androidProductId };
}

async function appleToken(apple: NonNullable<StoryBookConfig['apple']>): Promise<string> {
  const key = await importPKCS8(apple.privateKey, 'ES256');
  return new SignJWT({ bid: apple.bundleId })
    .setProtectedHeader({ alg: 'ES256', kid: apple.keyId, typ: 'JWT' })
    .setIssuer(apple.issuerId)
    .setAudience('appstoreconnect-v1')
    .setIssuedAt()
    .setExpirationTime('5m')
    .sign(key);
}

function decodeJwsPayload(jws: string): { productId?: unknown; bundleId?: unknown; transactionId?: unknown; revoked?: boolean } | null {
  const part = jws.split('.')[1];
  if (!part) {
    return null;
  }
  try {
    const payload = JSON.parse(Buffer.from(part, 'base64url').toString('utf8')) as {
      productId?: unknown;
      bundleId?: unknown;
      transactionId?: unknown;
      revocationDate?: unknown;
    };
    return {
      productId: payload.productId,
      bundleId: payload.bundleId,
      transactionId: payload.transactionId,
      revoked: typeof payload.revocationDate === 'number',
    };
  } catch {
    return null;
  }
}

const defaultFetch: StoryFetch = async (url, init) => {
  const response = await fetch(url, { headers: init.headers });
  return { status: response.status, json: () => response.json() as Promise<unknown> };
};
