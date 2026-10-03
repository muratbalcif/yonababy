import type { WeekDevelopment } from '@yonababy/shared';

export type WeekCacheStore = Map<string, WeekDevelopment>;

export function weekCacheKey(userId: string, week: number): string {
  return `yonababy.week.${userId}.${week}`;
}

export function readWeekCache(
  store: WeekCacheStore,
  userId: string,
  week: number,
): WeekDevelopment | null {
  const found = store.get(weekCacheKey(userId, week));
  if (!found || found.week !== week || found.sources.length === 0) {
    return null;
  }
  return found;
}

export function writeWeekCache(store: WeekCacheStore, userId: string, content: WeekDevelopment): void {
  if (content.sources.length === 0) {
    return;
  }
  store.set(weekCacheKey(userId, content.week), content);
}

export function clearWeekCache(store: WeekCacheStore, userId: string, week: number): void {
  store.delete(weekCacheKey(userId, week));
}

export function parseWeekCache(raw: string, week: number): WeekDevelopment | null {
  try {
    const parsed = JSON.parse(raw) as WeekDevelopment;
    if (parsed.week !== week || !Array.isArray(parsed.sources) || parsed.sources.length === 0) {
      return null;
    }
    return parsed;
  } catch {
    return null;
  }
}
