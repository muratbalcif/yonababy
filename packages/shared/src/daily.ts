import { calendarDaysBetween, parseIsoDate } from './pregnancy.js';

export const DAILY_DEFAULT_SLOT_ID = '55555555-0000-4000-8000-000000000001';

export const DAILY_CATEGORIES = [
  'message',
  'growth',
  'advice',
  'care',
  'spirit',
  'motivation',
  'rest',
  'caution',
  'general',
] as const;

export type DailyCategory = (typeof DAILY_CATEGORIES)[number];

export const DAILY_CATEGORY_LABELS: Record<DailyCategory, string> = {
  message: 'Günün mesajı',
  growth: 'Gebelik ve bebek gelişimi',
  advice: 'Anne adayına öneriler',
  care: 'Beslenme ve sağlıklı yaşam',
  spirit: 'Manevi içerikler',
  motivation: 'Günlük motivasyon',
  rest: 'Kendine zaman',
  caution: 'Dikkat edilmesi gerekenler',
  general: 'Genel',
};

export const DAILY_USER_CATEGORIES = DAILY_CATEGORIES.filter((category) => category !== 'general');

const sourcedCategories = new Set<DailyCategory>(['growth', 'advice', 'care', 'spirit', 'caution']);

export type DailyCategoryPreferences = Partial<Record<DailyCategory, boolean>>;

export type DailyShowing = {
  id: string;
  shownOn: string;
};

export type DailyCandidate = {
  id: string;
  category: string;
  status: string;
  publishDate: string;
  weekStart: number | null;
  weekEnd: number | null;
  dayStart: number | null;
  dayEnd: number | null;
  priority: number;
  title: string;
  body: string;
  sourceCount: number;
};

export function isDailyCategory(value: string): value is DailyCategory {
  return (DAILY_CATEGORIES as readonly string[]).includes(value);
}

export function dailyCategoryNeedsSource(category: string): boolean {
  return isDailyCategory(category) && sourcedCategories.has(category);
}

export function dailyCategoryOpen(category: string, preferences: DailyCategoryPreferences): boolean {
  if (!isDailyCategory(category) || category === 'general') {
    return false;
  }
  return preferences[category] !== false;
}

export function dailyWindowMatches(
  slot: Pick<DailyCandidate, 'weekStart' | 'weekEnd' | 'dayStart' | 'dayEnd'>,
  week: number | null,
  day: number | null,
): boolean {
  const general = slot.weekStart === null && slot.weekEnd === null;
  if (week === null || day === null) {
    return general;
  }
  if (general) {
    return true;
  }
  if (slot.weekStart === null || slot.weekEnd === null || week < slot.weekStart || week > slot.weekEnd) {
    return false;
  }
  if (slot.dayStart !== null && day < slot.dayStart) {
    return false;
  }
  if (slot.dayEnd !== null && day > slot.dayEnd) {
    return false;
  }
  return true;
}

export function selectDailyContent(
  rows: DailyCandidate[],
  today: string,
  week: number | null,
  day: number | null,
  preferences: DailyCategoryPreferences,
  shown: DailyShowing[] = [],
): DailyCandidate | null {
  return choose(rows, today, week, day, preferences, shown, true);
}

export function selectDailyNotification(
  rows: DailyCandidate[],
  today: string,
  week: number | null,
  day: number | null,
  preferences: DailyCategoryPreferences,
  shown: DailyShowing[] = [],
): DailyCandidate | null {
  return choose(rows, today, week, day, preferences, shown, false);
}

export function claimDailyAssignment(existingSlotId: string | null, selectedSlotId: string | null): string | null {
  return existingSlotId ?? selectedSlotId;
}

export function listDailyReadings(
  rows: DailyCandidate[],
  today: string,
  week: number | null,
  day: number | null,
  limit = 8,
): DailyCandidate[] {
  return rows
    .filter((row) => row.id !== DAILY_DEFAULT_SLOT_ID && ready(row, today) && dailyWindowMatches(row, week, day))
    .sort((left, right) => {
      const priority = right.priority - left.priority;
      if (priority !== 0) {
        return priority;
      }
      if (left.publishDate !== right.publishDate) {
        return left.publishDate < right.publishDate ? 1 : -1;
      }
      return left.id.localeCompare(right.id);
    })
    .slice(0, limit);
}

function choose(
  rows: DailyCandidate[],
  today: string,
  week: number | null,
  day: number | null,
  preferences: DailyCategoryPreferences,
  shown: DailyShowing[],
  includeFallback: boolean,
): DailyCandidate | null {
  const active = rows.filter((row) => ready(row, today));
  const recent = new Set(shown.filter((entry) => shownRecently(entry.shownOn, today)).map((entry) => entry.id));
  const lastShown = new Map<string, string>();
  for (const entry of shown) {
    const current = lastShown.get(entry.id);
    if (!current || entry.shownOn > current) {
      lastShown.set(entry.id, entry.shownOn);
    }
  }
  const preferred = active.filter((row) => dailyCategoryOpen(row.category, preferences));
  const tier1 = preferred.filter((row) => boundedMatch(row, week, day));
  const tier2 = preferred.filter((row) => unbounded(row));
  const tiers = [tier1, tier2];
  if (includeFallback) {
    tiers.push(active.filter((row) => row.category === 'general' && unbounded(row) && row.id !== DAILY_DEFAULT_SLOT_ID));
    tiers.push(active.filter((row) => row.id === DAILY_DEFAULT_SLOT_ID));
  }
  for (const tier of tiers) {
    const picked = pickTier(tier, recent, lastShown);
    if (picked) {
      return picked;
    }
  }
  return null;
}

function ready(row: DailyCandidate, today: string): boolean {
  if (row.status !== 'published' || row.publishDate > today || !row.title.trim() || !row.body.trim()) {
    return false;
  }
  return !dailyCategoryNeedsSource(row.category) || row.sourceCount > 0;
}

function boundedMatch(row: DailyCandidate, week: number | null, day: number | null): boolean {
  if (week === null || day === null || row.weekStart === null || row.weekEnd === null) {
    return false;
  }
  if (week < row.weekStart || week > row.weekEnd) {
    return false;
  }
  if (row.dayStart !== null && day < row.dayStart) {
    return false;
  }
  if (row.dayEnd !== null && day > row.dayEnd) {
    return false;
  }
  return true;
}

function unbounded(row: DailyCandidate): boolean {
  return row.weekStart === null && row.weekEnd === null && row.dayStart === null && row.dayEnd === null;
}

function shownRecently(shownOn: string, today: string): boolean {
  const from = parseIsoDate(shownOn);
  const to = parseIsoDate(today);
  if (!from || !to) {
    return false;
  }
  const days = calendarDaysBetween(from, to);
  return days >= 1 && days <= 7;
}

function pickTier(tier: DailyCandidate[], recent: Set<string>, lastShown: Map<string, string>): DailyCandidate | null {
  if (tier.length === 0) {
    return null;
  }
  const fresh = tier.filter((row) => !recent.has(row.id));
  const usable = fresh.length > 0 ? fresh : tier;
  return [...usable].sort((left, right) => {
    const priority = right.priority - left.priority;
    if (priority !== 0) {
      return priority;
    }
    const leftSeen = lastShown.get(left.id) ?? '';
    const rightSeen = lastShown.get(right.id) ?? '';
    if (leftSeen !== rightSeen) {
      return leftSeen < rightSeen ? -1 : 1;
    }
    return left.id.localeCompare(right.id);
  })[0] ?? null;
}

export function dailySlotsConflict(
  left: Pick<DailyCandidate, 'category' | 'publishDate' | 'weekStart' | 'weekEnd'>,
  right: Pick<DailyCandidate, 'category' | 'publishDate' | 'weekStart' | 'weekEnd'>,
): boolean {
  if (left.category !== right.category || left.publishDate !== right.publishDate) {
    return false;
  }
  const leftSpan = span(left.weekStart, left.weekEnd);
  const rightSpan = span(right.weekStart, right.weekEnd);
  return leftSpan[0] <= rightSpan[1] && rightSpan[0] <= leftSpan[1];
}

function span(start: number | null, end: number | null): [number, number] {
  if (start === null && end === null) {
    return [0, 41];
  }
  return [start ?? 0, end ?? 41];
}
