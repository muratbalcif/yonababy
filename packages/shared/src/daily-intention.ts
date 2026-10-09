export type DailyIntentionCandidate = {
  id: string;
  title: string;
  text: string;
  publishDate: string | null;
  status: string;
  priority: number;
};

export type DailyIntentionCopy = {
  id: string;
  title: string;
  text: string;
  publishDate: string | null;
  status: string;
  priority: number;
  source: string | null;
};

export function dailyIntentionPool(items: DailyIntentionCandidate[], date: string): DailyIntentionCandidate[] {
  const published = items.filter(
    (item) => item.status === 'published' && item.id.trim() !== '' && item.title.trim() !== '' && item.text.trim() !== '',
  );
  const today = published.filter((item) => item.publishDate === date);
  if (today.length > 0) {
    return today;
  }
  return published.filter((item) => !item.publishDate);
}

export function selectDailyIntention(items: DailyIntentionCandidate[], userId: string, date: string): string | null {
  return pickDailyIntention(dailyIntentionPool(items, date), `${userId}|${date}|intention`);
}

export function refreshDailyIntention(
  items: DailyIntentionCandidate[],
  userId: string,
  date: string,
  excludeIds: string[],
): string | null {
  const exclude = new Set(excludeIds);
  const pool = dailyIntentionPool(items, date).filter((item) => !exclude.has(item.id));
  return pickDailyIntention(pool, `${userId}|${date}|intention|refresh|${[...exclude].sort().join(',')}`);
}

export function spiritualNoticeContentId(
  intentionId: string | null,
  stops: { prayer: string | null; reading: string | null; reflection: string | null; dhikr: string | null },
): string | null {
  return intentionId ?? stops.prayer ?? stops.reading ?? stops.reflection ?? stops.dhikr;
}

export function planDailyIntentionSeed<T extends { id: string }>(existingIds: Set<string>, rows: T[]): T[] {
  const seen = new Set(existingIds);
  const planned: T[] = [];
  for (const row of rows) {
    if (seen.has(row.id)) {
      continue;
    }
    seen.add(row.id);
    planned.push(row);
  }
  return planned;
}

export function copyDailyIntentions(
  rows: Array<{
    id: string;
    title: string;
    text: string;
    publishDate: string | null;
    status: string;
    priority: number;
    source: string | null;
    purpose: string | null;
  }>,
): { copied: DailyIntentionCopy[]; skipped: string[] } {
  const copied: DailyIntentionCopy[] = [];
  const skipped: string[] = [];
  const seen = new Set<string>();
  for (const row of rows) {
    if (row.purpose !== 'intention') {
      continue;
    }
    if (seen.has(row.id) || !row.title.trim() || !row.text.trim() || !row.status.trim()) {
      skipped.push(row.id);
      continue;
    }
    seen.add(row.id);
    copied.push({
      id: row.id,
      title: row.title.trim(),
      text: row.text.trim(),
      publishDate: row.publishDate,
      status: row.status,
      priority: row.priority,
      source: row.source?.trim() || null,
    });
  }
  return { copied, skipped };
}

function pickDailyIntention(pool: DailyIntentionCandidate[], key: string): string | null {
  if (pool.length === 0) {
    return null;
  }
  const top = Math.max(...pool.map((item) => item.priority));
  const best = pool.filter((item) => item.priority === top).sort((left, right) => left.id.localeCompare(right.id));
  return best[stableIndex(key, best.length)]?.id ?? null;
}

function stableIndex(key: string, size: number): number {
  let hash = 0;
  for (const char of key) {
    hash = (Math.imul(hash, 33) + char.charCodeAt(0)) >>> 0;
  }
  return hash % size;
}
