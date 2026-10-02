export type WeekViewKind = 'loading' | 'missing' | 'ready' | 'offline' | 'error';

export function resolveWeekView(input: {
  loading: boolean;
  offline: boolean;
  failed: boolean;
  hasContent: boolean;
  hasCache: boolean;
}): { kind: WeekViewKind; cached: boolean } {
  if (input.loading) {
    return { kind: 'loading', cached: false };
  }
  if (input.hasContent) {
    return { kind: 'ready', cached: input.offline || input.failed };
  }
  if ((input.offline || input.failed) && input.hasCache) {
    return { kind: 'ready', cached: true };
  }
  if (input.offline) {
    return { kind: 'offline', cached: false };
  }
  if (input.failed) {
    return { kind: 'error', cached: false };
  }
  return { kind: 'missing', cached: false };
}
