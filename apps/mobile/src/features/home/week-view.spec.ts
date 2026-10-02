import { describe, expect, it } from 'vitest';
import { resolveWeekView } from './week-view';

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
});
