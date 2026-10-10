import { readFileSync } from 'node:fs';
import path from 'node:path';
import type { StoryStoreName } from './story-book.store.js';

export type AppleStoryConfig = {
  issuerId: string;
  keyId: string;
  privateKey: string;
  bundleId: string;
  host: string;
};

export type PlayStoryConfig = {
  packageName: string;
  clientEmail: string;
  privateKey: string;
};

export type StoryBookConfig = {
  iosProductId: string;
  androidProductId: string;
  apple: AppleStoryConfig | null;
  play: PlayStoryConfig | null;
};

export function readStoryBookConfig(source: Record<string, unknown>, nodeEnv: string): StoryBookConfig {
  const iosProductId = optional(source.STORY_BOOK_IOS_PRODUCT_ID);
  const androidProductId = optional(source.STORY_BOOK_ANDROID_PRODUCT_ID);
  return {
    iosProductId,
    androidProductId,
    apple: appleConfig(source, nodeEnv, iosProductId),
    play: playConfig(source, androidProductId),
  };
}

export function storeConfigured(config: StoryBookConfig, store: StoryStoreName): boolean {
  if (store === 'app_store') {
    return config.apple !== null;
  }
  return config.play !== null;
}

function appleConfig(source: Record<string, unknown>, nodeEnv: string, productId: string): AppleStoryConfig | null {
  const issuerId = optional(source.APPLE_IAP_ISSUER_ID);
  const keyId = optional(source.APPLE_IAP_KEY_ID);
  const privateKey = optional(source.APPLE_IAP_PRIVATE_KEY).replace(/\\n/g, '\n');
  const bundleId = optional(source.APPLE_IAP_BUNDLE_ID);
  if (!productId || !issuerId || !keyId || !privateKey || !bundleId) {
    return null;
  }
  const requested = optional(source.APPLE_IAP_ENVIRONMENT);
  const environment = requested === 'sandbox' || requested === 'production'
    ? requested
    : nodeEnv === 'production'
      ? 'production'
      : 'sandbox';
  return {
    issuerId,
    keyId,
    privateKey,
    bundleId,
    host: environment === 'sandbox'
      ? 'https://api.storekit-sandbox.itunes.apple.com'
      : 'https://api.storekit.itunes.apple.com',
  };
}

function playConfig(source: Record<string, unknown>, productId: string): PlayStoryConfig | null {
  const packageName = optional(source.GOOGLE_PLAY_PACKAGE_NAME);
  const raw = optional(source.GOOGLE_PLAY_SERVICE_ACCOUNT_JSON);
  if (!productId || !packageName || !raw) {
    return null;
  }
  const text = playAccountText(raw);
  if (!text) {
    return null;
  }
  return parsePlayAccount(text, packageName);
}

function playAccountText(raw: string): string | null {
  if (raw.startsWith('{')) {
    return raw;
  }
  if (!path.isAbsolute(raw)) {
    return null;
  }
  try {
    return readFileSync(raw, 'utf8');
  } catch {
    return null;
  }
}

function parsePlayAccount(text: string, packageName: string): PlayStoryConfig | null {
  try {
    const parsed = JSON.parse(text) as { client_email?: unknown; private_key?: unknown };
    const clientEmail = typeof parsed.client_email === 'string' ? parsed.client_email.trim() : '';
    const privateKey = typeof parsed.private_key === 'string' ? parsed.private_key.replace(/\\n/g, '\n').trim() : '';
    if (!clientEmail || !privateKey) {
      return null;
    }
    return { packageName, clientEmail, privateKey };
  } catch {
    return null;
  }
}

function optional(value: unknown): string {
  return typeof value === 'string' ? value.trim() : '';
}
