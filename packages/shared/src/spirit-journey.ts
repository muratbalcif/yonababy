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
    const pool = rolePool(input, input.role, reserved, scope).filter((item) => !exclude.has(item.id));
    const fresh = pool.filter((item) => !recent.has(item.id));
    const chosen = fresh.length > 0 ? fresh : pool;
    if (chosen.length > 0) {
      const key = `${input.userId}|${input.date}|${input.role}|refresh|${scope}|${[...exclude].sort().join(',')}`;
      return pickTop(chosen, key);
    }
  }
  if (input.role === 'intention') {
    return null;
  }
  const only = rolePool(input, input.role, reserved, 'any');
  return pickTop(only, `${input.userId}|${input.date}|${input.role}|refresh|wrap`);
}

function pickRole(
  input: SpiritJourneyInput,
  role: SpiritPurpose,
  recent: Set<string>,
  used: Set<string>,
): string | null {
  let pool = rolePool(input, role, used);
  const fresh = pool.filter((item) => !recent.has(item.id));
  if (fresh.length > 0) {
    pool = fresh;
  }
  return pickTop(pool, `${input.userId}|${input.date}|${role}`);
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

function pickTop(pool: SpiritJourneyCandidate[], key: string): string | null {
  if (pool.length === 0) {
    return null;
  }
  const top = Math.max(...pool.map((item) => item.priority));
  const best = pool.filter((item) => item.priority === top).sort((left, right) => left.id.localeCompare(right.id));
  return best[stableIndex(key, best.length)]?.id ?? null;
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
  if (week == null) {
    return open || everyWeek ? 'general' : 'miss';
  }
  if (closed && week >= item.weekStart! && week <= item.weekEnd!) {
    return 'match';
  }
  return open ? 'general' : 'miss';
}

function stableIndex(key: string, size: number): number {
  let hash = 0;
  for (const char of key) {
    hash = (Math.imul(hash, 33) + char.charCodeAt(0)) >>> 0;
  }
  return hash % size;
}
