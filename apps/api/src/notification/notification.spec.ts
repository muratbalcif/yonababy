import { describe, expect, it } from 'vitest';
import {
  careNote,
  decideNotice,
  deferUntilQuietEnd,
  fcmPriority,
  expoRouteForNotice,
  guestCanOpen,
  likeNotice,
  mentionKeys,
  parseNotificationLink,
  quietDeliverAt,
  routeForNotice,
  isQuietMinutes,
} from '@yonababy/shared';

const open = { pushEnabled: true, typeEnabled: true, quiet: false };
const quiet = { ...open, quiet: true };
const pushOff = { ...open, pushEnabled: false };
const typeOff = { ...open, typeEnabled: false };

describe('notification decisions', () => {
  it('creates a daily notice for a guest or registered user once', () => {
    expect(decideNotice(false, 'DAILY_CONTENT', false, open)).toEqual({ action: 'create', push: true, deferPush: false });
    expect(decideNotice(true, 'DAILY_CONTENT', false, open)).toEqual({ action: 'skip' });
  });

  it('skips a daily notice after the content was opened', () => {
    expect(decideNotice(false, 'DAILY_CONTENT', true, open)).toEqual({ action: 'skip' });
  });

  it('sends a week notice once', () => {
    expect(decideNotice(false, 'WEEKLY_PREGNANCY', false, open).action).toBe('create');
    expect(decideNotice(true, 'WEEKLY_PREGNANCY', false, open)).toEqual({ action: 'skip' });
  });

  it('creates spiritual and a single care notice, then skips the repeat', () => {
    expect(decideNotice(false, 'SPIRITUAL', false, open).action).toBe('create');
    expect(decideNotice(false, 'CARE', false, open).action).toBe('create');
    expect(decideNotice(true, 'CARE', false, open)).toEqual({ action: 'skip' });
    expect(careNote('2026-10-07')).toEqual(careNote('2026-10-07'));
  });

  it('keeps forum events idempotent and aggregates likes', () => {
    expect(decideNotice(false, 'FORUM_REPLY', false, open).action).toBe('create');
    expect(decideNotice(true, 'FORUM_REPLY', false, open)).toEqual({ action: 'skip' });
    expect(decideNotice(true, 'FORUM_MENTION', false, open)).toEqual({ action: 'skip' });
    expect(decideNotice(true, 'FORUM_FOLLOWING', false, open)).toEqual({ action: 'skip' });
    expect(decideNotice(false, 'FORUM_LIKE', false, open).action).toBe('create');
    expect(decideNotice(true, 'FORUM_LIKE', false, open)).toEqual({ action: 'aggregate' });
    expect(likeNotice(5).body).toBe('İçeriğin 5 kişi tarafından beğenildi.');
  });

  it('creates subscription and system notices once', () => {
    expect(decideNotice(true, 'SUBSCRIPTION', false, open)).toEqual({ action: 'skip' });
    expect(decideNotice(true, 'SYSTEM', false, open)).toEqual({ action: 'skip' });
  });

  it('still creates a row when push is off and skips a disabled type', () => {
    expect(decideNotice(false, 'DAILY_CONTENT', false, pushOff)).toEqual({ action: 'create', push: false, deferPush: false });
    expect(decideNotice(false, 'SPIRITUAL', false, typeOff)).toEqual({ action: 'skip' });
  });

  it('sends security even when the type and push switches are off', () => {
    expect(decideNotice(false, 'SECURITY', false, { pushEnabled: false, typeEnabled: false, quiet: false })).toEqual({
      action: 'create',
      push: true,
      deferPush: false,
    });
    expect(decideNotice(false, 'SECURITY', false, { pushEnabled: false, typeEnabled: false, quiet: true })).toEqual({
      action: 'create',
      push: false,
      deferPush: true,
    });
    expect(decideNotice(true, 'ACCOUNT', false, open)).toEqual({ action: 'skip' });
  });

  it('defers ordinary notices during quiet hours and keeps 08:00 Istanbul', () => {
    expect(isQuietMinutes(22 * 60)).toBe(true);
    expect(isQuietMinutes(8 * 60)).toBe(false);
    expect(isQuietMinutes(7 * 60 + 59)).toBe(true);
    expect(decideNotice(false, 'CARE', false, quiet)).toEqual({ action: 'create', push: false, deferPush: true });
    const night = new Date('2026-10-07T20:30:00.000Z');
    expect(quietDeliverAt(night)?.toISOString()).toBe('2026-10-08T05:00:00.000Z');
    const morning = new Date('2026-10-07T04:30:00.000Z');
    expect(quietDeliverAt(morning)?.toISOString()).toBe('2026-10-07T05:00:00.000Z');
    expect(quietDeliverAt(new Date('2026-10-07T07:00:00.000Z'))).toBeNull();
    expect(deferUntilQuietEnd(night, 23 * 60, 8 * 60)?.toISOString()).toBe('2026-10-08T05:00:00.000Z');
  });

  it('applies a stored 04:00–08:00 quiet window and leaves midnight outside it', () => {
    const start = 4 * 60;
    const end = 8 * 60;
    expect(isQuietMinutes(0, start, end)).toBe(false);
    expect(isQuietMinutes(4 * 60, start, end)).toBe(true);
    expect(isQuietMinutes(5 * 60 + 30, start, end)).toBe(true);
    expect(isQuietMinutes(8 * 60, start, end)).toBe(false);
    const midnight = new Date('2026-10-07T21:00:00.000Z');
    const quietStart = new Date('2026-10-07T01:00:00.000Z');
    const inside = new Date('2026-10-07T02:30:00.000Z');
    const quietEnd = new Date('2026-10-07T05:00:00.000Z');
    expect(deferUntilQuietEnd(midnight, start, end)).toBeNull();
    expect(deferUntilQuietEnd(quietStart, start, end)?.toISOString()).toBe('2026-10-07T05:00:00.000Z');
    expect(deferUntilQuietEnd(inside, start, end)?.toISOString()).toBe('2026-10-07T05:00:00.000Z');
    expect(deferUntilQuietEnd(quietEnd, start, end)).toBeNull();
  });

  it('lets the admin type switch override a user who wants the notice', () => {
    const bothOn = { pushEnabled: true, typeEnabled: true, quiet: false, systemEnabled: true };
    const adminOff = { ...bothOn, systemEnabled: false };
    const userOff = { ...bothOn, typeEnabled: false };
    const pushOffUser = { ...bothOn, pushEnabled: false };
    expect(decideNotice(false, 'DAILY_CONTENT', false, adminOff)).toEqual({ action: 'skip' });
    expect(decideNotice(false, 'SECURITY', false, adminOff)).toEqual({ action: 'skip' });
    expect(decideNotice(false, 'DAILY_CONTENT', false, userOff)).toEqual({ action: 'skip' });
    expect(decideNotice(false, 'DAILY_CONTENT', false, bothOn)).toEqual({ action: 'create', push: true, deferPush: false });
    expect(decideNotice(false, 'DAILY_CONTENT', false, pushOffUser)).toEqual({ action: 'create', push: false, deferPush: false });
    expect(decideNotice(false, 'SECURITY', false, { ...pushOffUser, typeEnabled: false })).toEqual({
      action: 'create',
      push: true,
      deferPush: false,
    });
  });

  it('parses deep links and mention keys', () => {
    expect(parseNotificationLink('nur://daily-content/abc')).toEqual({ kind: 'daily', id: 'abc' });
    expect(parseNotificationLink('nur://pregnancy/week/22')).toEqual({ kind: 'week', week: 22 });
    expect(parseNotificationLink('nur://spiritual/verse')).toEqual({ kind: 'spirit', id: 'verse' });
    expect(parseNotificationLink('nur://forum/topic/topic-1')).toEqual({ kind: 'forum', id: 'topic-1' });
    expect(parseNotificationLink('nur://forum/topic/topic-1/reply/reply-9')).toEqual({
      kind: 'forum',
      id: 'topic-1',
      replyId: 'reply-9',
    });
    expect(parseNotificationLink('nur://notifications')).toEqual({ kind: 'inbox' });
    expect(parseNotificationLink('nur://something/unknown')).toBeNull();
    expect(mentionKeys('Selam @Ayse ve @ayse')).toEqual(['ayse']);
    expect(routeForNotice('nur://daily-content/123')).toBe('/daily-content/123');
    expect(routeForNotice('nur://pregnancy/week/22')).toBe('/pregnancy/week/22');
    expect(routeForNotice('nur://something/unknown')).toBe('/');
    expect(expoRouteForNotice('nur://pregnancy/week/22')).toBe('/week/22');
    expect(expoRouteForNotice('nur://daily-content/123')).toBe('/');
    expect(expoRouteForNotice('nur://profile/security')).toBe('/profile');
    const forum = parseNotificationLink('nur://forum/topic/topic-1');
    expect(forum && guestCanOpen(forum)).toBe(true);
    const security = parseNotificationLink('nur://profile/security');
    expect(security && guestCanOpen(security)).toBe(false);
    expect(fcmPriority('SECURITY')).toBe('high');
    expect(fcmPriority('WEEKLY_PREGNANCY')).toBe('high');
    expect(fcmPriority('CARE')).toBe('normal');
    expect(fcmPriority('FORUM_LIKE')).toBe('normal');
  });
});
