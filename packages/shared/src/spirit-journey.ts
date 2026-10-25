import { calendarDaysBetween, parseIsoDate } from './pregnancy.js';

export const SPIRIT_PURPOSES = ['intention', 'prayer', 'verse', 'reflection', 'dhikr', 'baby_note_prompt'] as const;
export const BIRTH_PREPARATION_THEME = 'dogum-hazirlik';

export type SpiritPurpose = (typeof SPIRIT_PURPOSES)[number];

export type SpiritJourneyCandidate = {
  id: string;
  type: string;
  status: string;
  purpose: string | null;
  themeSlug: string | null;
  weekStart: number | null;
  weekEnd: number | null;
  priority: number;
  sourceCount: number;
  publishDate?: string | null;
};

export type SpiritJourneyRoles = {
  intention: string | null;
  prayer: string | null;
  reading: string | null;
  reflection: string | null;
  dhikr: string | null;
  babyPrompt: string | null;
};

export type SpiritJourneyInput = {
  items: SpiritJourneyCandidate[];
  userId: string;
  date: string;
  week: number | null;
  themeSlug: string | null;
  recentIds: string[];
};

export const SPIRIT_REFRESH_ROLES = ['intention', 'prayer', 'verse', 'reflection'] as const;
export type SpiritRefreshRole = (typeof SPIRIT_REFRESH_ROLES)[number];

const spiritIdPattern = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

export function spiritRefreshExclude(value: string | undefined, currentId: string | null): string[] {
  const ids = (value ?? '')
    .split(',')
    .map((part) => part.trim())
    .filter((part) => spiritIdPattern.test(part));
  if (currentId && spiritIdPattern.test(currentId)) {
    ids.push(currentId);
  }
  return [...new Set(ids)].slice(-12);
}

export function spiritJourneyRole(item: { type: string; purpose: string | null }): SpiritPurpose | null {
  if (item.purpose && (SPIRIT_PURPOSES as readonly string[]).includes(item.purpose)) {
    return item.purpose as SpiritPurpose;
  }
  if (item.type === 'dua') {
    return 'prayer';
  }
  if (item.type === 'ayet') {
    return 'verse';
  }
  if (item.type === 'zikir') {
    return 'dhikr';
  }
  if (item.type === 'hadis' || item.type === 'editorial') {
    return 'reflection';
  }
  return null;
}

export function reuseSpiritJourney(existing: SpiritJourneyRoles | null, next: SpiritJourneyRoles): SpiritJourneyRoles {
  if (!existing || Object.values(existing).every((id) => id === null)) {
    return next;
  }
  return existing;
}

export function selectBirthPreparation(input: SpiritJourneyInput): SpiritJourneyRoles {
  return selectSpiritJourney({
    ...input,
    themeSlug: BIRTH_PREPARATION_THEME,
    items: input.items.filter((item) => item.themeSlug === BIRTH_PREPARATION_THEME),
  });
}

export function selectSpiritJourney(input: SpiritJourneyInput): SpiritJourneyRoles {
  const recent = new Set(input.recentIds);
  const used = new Set<string>();
  const take = (role: SpiritPurpose) => {
    const id = pickRole(input, role, recent, used);
    if (id) {
      used.add(id);
    }
    return id;
  };
  const intention = take('intention');
  const prayer = take('prayer');
  const verse = take('verse');
  const reading = verse ?? take('reflection');
  const reflection = take('reflection');
  return {
    intention,
    prayer,
    reading,
    reflection,
    dhikr: take('dhikr'),
    babyPrompt: take('baby_note_prompt'),
  };
}

export function refreshSpiritRole(
  input: SpiritJourneyInput & { role: SpiritRefreshRole; excludeIds: string[]; reservedIds: string[] },
): string | null {
  const reserved = new Set(input.reservedIds);
  const exclude = new Set(input.excludeIds);
  const recent = new Set(input.recentIds);
  const scopes = ['strict', 'week', 'any'] as const;
  for (const scope of scopes) {
    const pool = rolePool(input, input.role, reserved, scope).filter((item) => !exclude.has(item.id) && !recent.has(item.id));
    const chosen = pool.length > 0 ? pool : rolePool(input, input.role, reserved, scope).filter((item) => !exclude.has(item.id));
    if (chosen.length > 0) {
      return pickDiverse(chosen, input.userId, input.date, `${input.role}|refresh|${scope}`, []);
    }
  }
  if (input.role === 'intention') {
    return null;
  }
  const only = rolePool(input, input.role, reserved, 'any');
  return pickDiverse(only, input.userId, input.date, `${input.role}|refresh|wrap`, []);
}

function pickRole(
  input: SpiritJourneyInput,
  role: SpiritPurpose,
  recent: Set<string>,
  used: Set<string>,
): string | null {
  return pickDiverse(rolePool(input, role, used), input.userId, input.date, role, recent);
}

function rolePool(
  input: SpiritJourneyInput,
  role: SpiritPurpose,
  used: Set<string>,
  scope: 'strict' | 'week' | 'any' = 'strict',
): SpiritJourneyCandidate[] {
  let pool = input.items.filter(
    (item) =>
      item.status === 'published' &&
      item.sourceCount > 0 &&
      item.id.trim() !== '' &&
      !used.has(item.id) &&
      spiritJourneyRole(item) === role,
  );
  if (role === 'intention') {
    pool = intentionsForDay(pool, input.date);
  }
  if (scope !== 'any') {
    const matches = pool.filter((item) => weekBand(item, input.week) === 'match');
    pool = matches.length > 0 ? matches : pool.filter((item) => weekBand(item, input.week) === 'general');
  }
  if (scope === 'strict' && input.themeSlug) {
    const themed = pool.filter((item) => item.themeSlug === input.themeSlug);
    if (themed.length > 0) {
      pool = themed;
    }
  }
  return pool;
}

export function pickDiverse<T extends { id: string; priority: number }>(
  pool: T[],
  userId: string,
  date: string,
  role: string,
  recentIds: Iterable<string>,
): string | null {
  if (pool.length === 0) {
    return null;
  }
  const recent = recentIds instanceof Set ? recentIds : new Set(recentIds);
  const ordered = [...pool].sort((left, right) => right.priority - left.priority || left.id.localeCompare(right.id));
  const start = (stableIndex(`${userId}|${role}`, ordered.length) + dayOrdinal(date)) % ordered.length;
  for (let step = 0; step < ordered.length; step += 1) {
    const item = ordered[(start + step) % ordered.length];
    if (item && !recent.has(item.id)) {
      return item.id;
    }
  }
  return ordered[start]?.id ?? null;
}

function intentionsForDay(pool: SpiritJourneyCandidate[], date: string): SpiritJourneyCandidate[] {
  const today = pool.filter((item) => item.publishDate === date);
  if (today.length > 0) {
    return today;
  }
  return pool.filter((item) => !item.publishDate);
}

function weekBand(item: SpiritJourneyCandidate, week: number | null): 'match' | 'general' | 'miss' {
  const open = item.weekStart == null && item.weekEnd == null;
  const closed = item.weekStart != null && item.weekEnd != null && item.weekStart <= item.weekEnd;
  const everyWeek = closed && item.weekStart === 0 && item.weekEnd === 41;
  if (!open && !closed) {
    return 'miss';
  }
  if (open || everyWeek) {
    return 'general';
  }
  if (week == null || item.weekStart == null || item.weekEnd == null) {
    return 'miss';
  }
  if (week >= item.weekStart && week <= item.weekEnd) {
    return 'match';
  }
  return 'miss';
}

function dayOrdinal(date: string): number {
  const parsed = parseIsoDate(date);
  if (!parsed) {
    return 0;
  }
  return calendarDaysBetween({ year: 2020, month: 1, day: 1 }, parsed);
}

function stableIndex(key: string, size: number): number {
  let hash = 0;
  for (const char of key) {
    hash = (Math.imul(hash, 33) + char.charCodeAt(0)) >>> 0;
  }
  return hash % size;
}
