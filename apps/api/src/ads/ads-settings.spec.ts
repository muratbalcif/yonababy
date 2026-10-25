import { defaultAdsSettings, sanitizeAdsSettings } from '@yonababy/shared';
import { describe, expect, it } from 'vitest';
import { AdsSettingsService } from './ads-settings.service.js';

function world(stored: Record<string, unknown> | null) {
  return {
    adPlacementConfig: {
      findUnique: async () => stored,
      upsert: async ({ create, update }: { create?: Record<string, unknown>; update?: Record<string, unknown> }) => {
        const next = { ...(stored ?? {}), ...(update ?? create ?? {}) };
        if (stored) {
          Object.assign(stored, next);
        }
        return next;
      },
    },
    auditLog: { create: async () => ({}) },
    staffPermission: { findMany: async () => [{ permission: 'content.publish' }] },
    userRole: { findMany: async () => [] },
  };
}

describe('ads settings', () => {
  it('keeps a valid position and replaces an invalid one with the default', () => {
    const next = sanitizeAdsSettings({
      enabled: false,
      interstitialEvery: 9,
      homeNativePosition: 4,
      babyNativePosition: 0,
      spiritualNativePosition: 80,
      sessionTimeout: 10,
    });
    expect(next.enabled).toBe(false);
    expect(next.interstitialEvery).toBe(9);
    expect(next.homeNativePosition).toBe(4);
    expect(next.babyNativePosition).toBe(0);
    expect(next.spiritualNativePosition).toBe(defaultAdsSettings.spiritualNativePosition);
    expect(next.sessionTimeout).toBe(defaultAdsSettings.sessionTimeout);
    expect(next.forumBannerEvery).toBe(3);
  });

  it('rejects an invalid admin payload and keeps the stored row', async () => {
    const stored = { ...defaultAdsSettings };
    const service = new AdsSettingsService(world(stored) as never);
    await expect(service.update('staff', { ...defaultAdsSettings, homeNativePosition: -1 })).rejects.toMatchObject({
      status: 400,
    });
    expect(stored.homeNativePosition).toBe(2);
    expect(await service.current()).toEqual(defaultAdsSettings);
  });

  it('saves a shared payload both clients can read', async () => {
    let stored: Record<string, unknown> | null = null;
    const db = world(null);
    db.adPlacementConfig.findUnique = async () => stored;
    db.adPlacementConfig.upsert = async ({ create }: { create?: Record<string, unknown> }) => {
      stored = create ?? null;
      return stored;
    };
    const service = new AdsSettingsService(db as never);
    const saved = await service.update('staff', { ...defaultAdsSettings, homeNativePosition: 4, forumBannerEvery: 0 });
    expect(saved.homeNativePosition).toBe(4);
    expect(saved.forumBannerEvery).toBe(0);
    expect(await service.current()).toMatchObject({ homeNativePosition: 4, forumBannerEvery: 0 });
  });
});
