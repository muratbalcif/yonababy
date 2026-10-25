import type { WeekDevelopment, WeekDevelopmentView } from '@yonababy/shared';
import { describe, expect, it } from 'vitest';
import { clearWeekCache, readWeekCache, weekCacheKey, writeWeekCache } from './week-cache';
import {
  canRetryWeek,
  changeWeek,
  openWeek,
  resolveWeekView,
  retryWeek,
  settleWeek,
  showWeekRetry,
  weekResponseKind,
  weekStatusMessage,
  weekViewCopy,
} from './week-view';

function published(week: number, title = `${week}. hafta`): WeekDevelopment {
  return {
    week,
    title,
    summary: 'Özet',
    babyDevelopment: 'Bebek',
    motherChanges: 'Anne',
    notes: 'Not',
    contentVersion: 1,
    reviewStatus: 'published',
    reviewedAt: null,
    sources: [{ title: 'Kaynak', url: 'https://example.test', organization: 'Kurum' }],
  };
}

function view(week: number, content: WeekDevelopment | null, timing: WeekDevelopmentView['timing'] = 'current', currentWeek: number | null = week): WeekDevelopmentView {
  return { week, currentWeek, timing, content, size: null };
}

describe('week development view', () => {
  it('shows loading, a sourced note, and an empty week', () => {
    expect(resolveWeekView({ loading: true, offline: false, failed: false, hasContent: false, hasCache: false }).kind).toBe('loading');
    expect(resolveWeekView({ loading: false, offline: false, failed: false, hasContent: true, hasCache: false })).toEqual({
      kind: 'ready',
      cached: false,
    });
    expect(resolveWeekView({ loading: false, offline: false, failed: false, hasContent: false, hasCache: false }).kind).toBe('missing');
  });

  it('keeps the last note when the connection fails and says so', () => {
    expect(resolveWeekView({ loading: false, offline: true, failed: false, hasContent: false, hasCache: true })).toEqual({
      kind: 'ready',
      cached: true,
    });
    expect(resolveWeekView({ loading: false, offline: true, failed: false, hasContent: false, hasCache: false }).kind).toBe('offline');
    expect(resolveWeekView({ loading: false, offline: false, failed: true, hasContent: false, hasCache: false }).kind).toBe('error');
  });

  it('starts on the requested week in a loading state', () => {
    const state = openWeek(4);
    expect(state.phase).toBe('loading');
    expect(state.content).toBeNull();
    expect(weekStatusMessage(state)).toBe(weekViewCopy.loading);
    expect(canRetryWeek(state)).toBe(false);
  });

  it('shows published content for that week', () => {
    const state = settleWeek(openWeek(4), 1, 4, { type: 'success', view: view(4, published(4, 'Dördüncü')) });
    expect(state.phase).toBe('ready');
    expect(state.content?.title).toBe('Dördüncü');
    expect(state.cached).toBe(false);
    expect(canRetryWeek(state)).toBe(false);
  });

  it('treats a published gap as missing and does not offer retry', () => {
    const state = settleWeek(openWeek(4), 1, 4, {
      type: 'success',
      view: view(4, null, 'past', 8),
    });
    expect(state.phase).toBe('missing');
    expect(state.content).toBeNull();
    expect(state.timing).toBe('past');
    expect(weekStatusMessage(state)).toBe(weekViewCopy.missing);
    expect(canRetryWeek(state)).toBe(false);
    expect(retryWeek(state)).toBe(state);
  });

  it('treats HTTP 204 as a missing note with unknown timing', () => {
    expect(weekResponseKind(204, undefined)).toBe('missing');
    const state = settleWeek(openWeek(4), 1, 4, {
      type: 'success',
      view: view(4, null, 'unknown', null),
    });
    expect(state.phase).toBe('missing');
    expect(state.timing).toBe('unknown');
    expect(state.currentWeek).toBeNull();
    expect(canRetryWeek(state)).toBe(false);
  });

  it('shows a saved note while offline and explains the connection', () => {
    const state = settleWeek(openWeek(4), 1, 4, { type: 'offline', cached: published(4) });
    expect(state.phase).toBe('offline');
    expect(state.cached).toBe(true);
    expect(state.content?.week).toBe(4);
    expect(weekStatusMessage(state)).toBe(weekViewCopy.offlineCached);
    expect(canRetryWeek(state)).toBe(true);
  });

  it('asks for a connection when nothing is cached', () => {
    const state = settleWeek(openWeek(4), 1, 4, { type: 'offline', cached: null });
    expect(state.phase).toBe('offline');
    expect(state.content).toBeNull();
    expect(weekStatusMessage(state)).toBe(weekViewCopy.offline);
  });

  it('keeps a saved note after a server error without showing the payload', () => {
    const state = settleWeek(openWeek(4), 1, 4, { type: 'error', cached: published(4) });
    expect(state.phase).toBe('error');
    expect(state.content?.title).toBe('4. hafta');
    expect(weekStatusMessage(state)).toBe(weekViewCopy.errorCached);
    expect(weekStatusMessage(state)).not.toContain('stack');
    expect(weekResponseKind(500, null)).toBe('error');
  });

  it('loads the week after a successful retry and stays in error when retry fails', () => {
    const failed = settleWeek(openWeek(4), 1, 4, { type: 'error', cached: null });
    const loading = retryWeek(failed);
    expect(loading.phase).toBe('loading');
    expect(loading.week).toBe(4);
    expect(showWeekRetry(loading)).toBe(true);
    expect(canRetryWeek(loading)).toBe(false);
    const ready = settleWeek(loading, loading.generation, 4, { type: 'success', view: view(4, published(4)) });
    expect(ready.phase).toBe('ready');

    const again = retryWeek(settleWeek(openWeek(4), 1, 4, { type: 'error', cached: null }));
    const stillFailed = settleWeek(again, again.generation, 4, { type: 'error', cached: null });
    expect(stillFailed.phase).toBe('error');
    expect(stillFailed.week).toBe(4);
  });

  it('ignores a second retry while the request is loading', () => {
    const loading = retryWeek(settleWeek(openWeek(4), 1, 4, { type: 'offline', cached: null }));
    expect(retryWeek(loading)).toBe(loading);
    expect(changeWeek(loading, 4)).toBe(loading);
  });

  it('drops a late response after the week changes', () => {
    const first = openWeek(4);
    const moved = changeWeek(changeWeek(first, 5), 6);
    const late = settleWeek(moved, first.generation, 4, { type: 'success', view: view(4, published(4, 'Eski')) });
    expect(late).toBe(moved);
    expect(late.week).toBe(6);
    expect(late.phase).toBe('loading');
    expect(late.content).toBeNull();
  });

  it('returns to the current week without keeping the previous article', () => {
    const viewed = settleWeek(openWeek(4), 1, 4, {
      type: 'success',
      view: view(4, published(4, 'Dört'), 'past', 8),
    });
    const back = changeWeek(viewed, viewed.currentWeek ?? 4);
    expect(back.week).toBe(8);
    expect(back.phase).toBe('loading');
    expect(back.content).toBeNull();
    expect(back.currentWeek).toBe(8);
  });

  it('keeps unknown timing when there is no active pregnancy', () => {
    const state = settleWeek(openWeek(4), 1, 4, {
      type: 'success',
      view: view(4, published(4), 'unknown', null),
    });
    expect(state.timing).toBe('unknown');
    expect(state.currentWeek).toBeNull();
  });

  it('does not show another user or another week from the cache', () => {
    const store = new Map<string, WeekDevelopment>();
    writeWeekCache(store, 'guest-a', published(4, 'Ada'));
    expect(readWeekCache(store, 'guest-b', 4)).toBeNull();
    expect(readWeekCache(store, 'guest-a', 5)).toBeNull();
    expect(weekCacheKey('guest-a', 4)).not.toBe(weekCacheKey('guest-b', 4));
    clearWeekCache(store, 'guest-a', 4);
    expect(readWeekCache(store, 'guest-a', 4)).toBeNull();
  });

  it('does not keep a cached note after the server says the week is empty', () => {
    const store = new Map<string, WeekDevelopment>();
    writeWeekCache(store, 'guest-a', published(4));
    clearWeekCache(store, 'guest-a', 4);
    const state = settleWeek(
      settleWeek(openWeek(4), 1, 4, { type: 'offline', cached: published(4) }),
      1,
      4,
      { type: 'success', view: view(4, null, 'current', 4) },
    );
    expect(readWeekCache(store, 'guest-a', 4)).toBeNull();
    expect(state.phase).toBe('missing');
    expect(state.content).toBeNull();
    expect(state.cached).toBe(false);
  });
});
