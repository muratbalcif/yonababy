export type AdsSettings = {
  enabled: boolean;
  interstitialEvery: number;
  topicRewardedEvery: number;
  replyRewardedEvery: number;
  homeNativePosition: number;
  spiritualNativePosition: number;
  babyNativePosition: number;
  forumBannerEvery: number;
  sessionTimeout: number;
};

export const defaultAdsSettings: AdsSettings = {
  enabled: true,
  interstitialEvery: 4,
  topicRewardedEvery: 3,
  replyRewardedEvery: 3,
  homeNativePosition: 2,
  spiritualNativePosition: 2,
  babyNativePosition: 2,
  forumBannerEvery: 3,
  sessionTimeout: 300,
};

const frequencyKeys = ['interstitialEvery', 'topicRewardedEvery', 'replyRewardedEvery', 'forumBannerEvery'] as const;
const positionKeys = ['homeNativePosition', 'spiritualNativePosition', 'babyNativePosition'] as const;

export function adsSettingsProblem(input: unknown): string | null {
  if (!input || typeof input !== 'object') {
    return 'Reklam ayarı eksik.';
  }
  const body = input as Record<string, unknown>;
  if (typeof body.enabled !== 'boolean') {
    return 'Reklam anahtarı geçersiz.';
  }
  for (const key of [...frequencyKeys, ...positionKeys]) {
    const value = body[key];
    if (!Number.isInteger(value) || (value as number) < 0 || (value as number) > 30) {
      return 'Reklam sıklığı 0 ile 30 arasında olmalı.';
    }
  }
  if (!Number.isInteger(body.sessionTimeout) || (body.sessionTimeout as number) < 60 || (body.sessionTimeout as number) > 3600) {
    return 'Oturum zaman aşımı 60 ile 3600 saniye arasında olmalı.';
  }
  return null;
}

export function sanitizeAdsSettings(input: unknown): AdsSettings {
  const body = input && typeof input === 'object' ? (input as Record<string, unknown>) : {};
  const next = { ...defaultAdsSettings };
  if (typeof body.enabled === 'boolean') {
    next.enabled = body.enabled;
  }
  for (const key of [...frequencyKeys, ...positionKeys]) {
    const value = body[key];
    if (Number.isInteger(value) && (value as number) >= 0 && (value as number) <= 30) {
      next[key] = value as number;
    }
  }
  if (Number.isInteger(body.sessionTimeout) && (body.sessionTimeout as number) >= 60 && (body.sessionTimeout as number) <= 3600) {
    next.sessionTimeout = body.sessionTimeout as number;
  }
  return next;
}
