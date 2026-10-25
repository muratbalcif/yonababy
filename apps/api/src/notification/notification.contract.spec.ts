import { describe, expect, it } from 'vitest';
import {
  devicePlatform,
  fcmRegistrationToken,
  noticeDedupKey,
  nurDeepLink,
  pageWindow,
  preferencePatch,
  preferenceResponse,
} from './notification.contract.js';

describe('notification contract', () => {
  it('keeps navigation on the nur scheme', () => {
    expect(nurDeepLink('nur://daily-content/123')).toBe('nur://daily-content/123');
    expect(nurDeepLink('nur://notifications')).toBe('nur://notifications');
    expect(nurDeepLink(' https://example.com ')).toBeNull();
    expect(nurDeepLink('javascript:alert(1)')).toBeNull();
    expect(nurDeepLink('nur://evil/https://example.com')).toBeNull();
  });

  it('pages at most fifty and dedupes by an explicit key', () => {
    expect(pageWindow(1, 20)).toEqual({ page: 1, limit: 20, skip: 0 });
    expect(pageWindow(2, 20)).toEqual({ page: 2, limit: 20, skip: 20 });
    expect(pageWindow(1, 51)).toBeNull();
    expect(noticeDedupKey('DAILY_CONTENT', 'CONTENT_123')).toBe('DAILY_CONTENT:CONTENT_123');
    expect(noticeDedupKey('DAILY_CONTENT', 'CONTENT_123', 'daily-content:U1:2026-10-07:CONTENT_123')).toBe(
      'daily-content:U1:2026-10-07:CONTENT_123',
    );
    expect(devicePlatform('android')).toBe('ANDROID');
    expect(devicePlatform('IOS')).toBe('IOS');
    expect(devicePlatform('web')).toBeNull();
    const registration = `${'a'.repeat(20)}:${'b'.repeat(80)}`;
    expect(fcmRegistrationToken(registration)).toBe(true);
    expect(fcmRegistrationToken('11111111-1111-1111-1111-111111111111')).toBe(false);
    expect(fcmRegistrationToken('com.google.android.gms.tasks.zzw@1a2b3c')).toBe(false);
  });

  it('maps partial preferences and keeps security on', () => {
    expect(preferencePatch({ spiritualEnabled: false, types: { FORUM_LIKE: true } })).toEqual([
      { type: 'SPIRITUAL', enabled: false },
      { type: 'FORUM_LIKE', enabled: true },
    ]);
    const view = preferenceResponse([{ type: 'push', enabled: true, time: null }]);
    expect(view.pushEnabled).toBe(true);
    expect(view.dailyContentEnabled).toBe(true);
    expect(view.spiritualEnabled).toBe(true);
    expect(view.types.FORUM_REPLY).toBe(true);
    expect(view.securityEnabled).toBe(true);
    expect(view.accountEnabled).toBe(true);
    const closed = preferenceResponse([{ type: 'SPIRITUAL', enabled: false, time: null }]);
    expect(closed.spiritualEnabled).toBe(false);
    expect(closed.pushEnabled).toBe(true);
  });
});
