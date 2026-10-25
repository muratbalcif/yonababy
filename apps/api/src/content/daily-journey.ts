export const DAILY_JOURNEY_CATEGORIES = ['growth', 'care', 'spirit'] as const;

export type DailyJourneyCategory = (typeof DAILY_JOURNEY_CATEGORIES)[number];

export type DailyJourneyDraft = {
  week: number;
  title: string;
  body: string;
};

export type DailyJourneyNote = {
  key: string;
  contentId: string;
  slotId: string;
  sourceId: string;
  category: DailyJourneyCategory;
  title: string;
  summary: string;
  body: string;
  publishDate: string;
  weekStart: number;
  weekEnd: number;
  dayStart: null;
  dayEnd: null;
  priority: number;
  sourceTitle: string;
  sourceReference: string;
};

export type DailyJourneyCounts = {
  created: number;
  unchanged: number;
  skipped: number;
  conflicts: number;
  failed: number;
};

export type DailyJourneyStore = {
  findByContentId(contentId: string): Promise<{ title: string; body: string; publishDate: string } | null>;
  findApplied(contentId: string): Promise<boolean>;
  findTitleOwner(title: string): Promise<string | null>;
  insert(note: DailyJourneyNote): Promise<void>;
  markApplied(contentId: string): Promise<void>;
};

const growthSource = {
  sourceTitle: 'yonababy editoryal bilgilendirme',
  sourceReference: 'Genel farkındalık notu. Tıbbi değerlendirme veya reçete değildir.',
};

const careSource = growthSource;

const spiritSource = {
  sourceTitle: 'yonababy editoryal manevi not',
  sourceReference: 'Özgün düşünce metni. Ayet, hadis veya dua alıntısı değildir.',
};

export function dailyJourneyLibrary(drafts: {
  growth: DailyJourneyDraft[];
  care: DailyJourneyDraft[];
  spirit: DailyJourneyDraft[];
}): DailyJourneyNote[] {
  const notes: DailyJourneyNote[] = [];
  for (const category of DAILY_JOURNEY_CATEGORIES) {
    const source = category === 'spirit' ? spiritSource : category === 'care' ? careSource : growthSource;
    drafts[category].forEach((draft, index) => {
      const sequence = notes.length + 1;
      notes.push({
        key: `daily-journey:${category}:${String(sequence).padStart(4, '0')}`,
        contentId: journeyId('8002', sequence),
        slotId: journeyId('8003', sequence),
        sourceId: journeyId('8004', sequence),
        category,
        title: draft.title,
        summary: firstSentence(draft.body),
        body: draft.body,
        publishDate: journeyDate(index),
        weekStart: draft.week,
        weekEnd: draft.week,
        dayStart: null,
        dayEnd: null,
        priority: 1,
        ...source,
      });
    });
  }
  return notes;
}

export function journeyNoteProblem(note: DailyJourneyNote): string | null {
  if (!DAILY_JOURNEY_CATEGORIES.includes(note.category)) {
    return 'category';
  }
  if (!note.title.trim() || !note.body.trim() || !note.key.trim()) {
    return 'empty';
  }
  if (!validWeek(note.weekStart) || !validWeek(note.weekEnd) || note.weekStart > note.weekEnd) {
    return 'week';
  }
  if (!validDay(note.dayStart, note.dayEnd)) {
    return 'day';
  }
  return null;
}

export async function applyDailyJourneySeed(store: DailyJourneyStore, notes: DailyJourneyNote[]): Promise<DailyJourneyCounts> {
  const counts: DailyJourneyCounts = { created: 0, unchanged: 0, skipped: 0, conflicts: 0, failed: 0 };
  for (const note of notes) {
    if (journeyNoteProblem(note)) {
      counts.skipped += 1;
      continue;
    }
    try {
      const applied = await store.findApplied(note.contentId);
      const existing = await store.findByContentId(note.contentId);
      if (applied && !existing) {
        counts.skipped += 1;
        continue;
      }
      if (existing) {
        if (!applied) {
          await store.markApplied(note.contentId);
        }
        counts.unchanged += 1;
        continue;
      }
      const owner = await store.findTitleOwner(note.title);
      if (owner && owner !== note.contentId) {
        counts.conflicts += 1;
        continue;
      }
      await store.insert(note);
      await store.markApplied(note.contentId);
      counts.created += 1;
    } catch (error) {
      if (isConflict(error)) {
        counts.conflicts += 1;
      } else {
        counts.failed += 1;
      }
    }
  }
  return counts;
}

export function dailyJourneySql(notes: DailyJourneyNote[]): string {
  const content = notes.map((note) => `(
    '${note.contentId}',
    '${sqlText(note.title)}',
    '${sqlText(note.body)}',
    'daily',
    'published',
    1,
    '${sqlText(note.summary)}',
    TIMESTAMP '2026-01-01T00:00:00Z',
    TIMESTAMP '2026-01-01T00:00:00Z'
  )`).join(',\n');
  const sources = notes.map((note) => `(
    '${note.sourceId}',
    '${note.contentId}',
    'other',
    '${sqlText(note.sourceReference)}',
    '${sqlText(note.sourceTitle)}'
  )`).join(',\n');
  const slots = notes.map((note) => `(
    '${note.slotId}',
    '${note.contentId}',
    DATE '${note.publishDate}',
    '${note.category}',
    ${note.weekStart},
    ${note.weekEnd},
    ${note.priority}
  )`).join(',\n');
  return `INSERT INTO "Content" ("id", "title", "body", "type", "status", "version", "summary", "publishedAt", "updatedAt")
VALUES
${content}
ON CONFLICT ("id") DO NOTHING;

INSERT INTO "ContentSource" ("id", "contentId", "sourceType", "reference", "title")
VALUES
${sources}
ON CONFLICT ("id") DO NOTHING;

INSERT INTO "DailyContent" ("id", "contentId", "publishDate", "category", "weekStart", "weekEnd", "priority")
VALUES
${slots}
ON CONFLICT ("id") DO NOTHING;
`;
}

export function spreadWeeks(start: number, end: number, count: number): number[] {
  const weeks: number[] = [];
  for (let week = start; week <= end; week += 1) {
    weeks.push(week);
  }
  const base = Math.floor(count / weeks.length);
  let extra = count % weeks.length;
  const assigned: number[] = [];
  for (const week of weeks) {
    const amount = base + (extra > 0 ? 1 : 0);
    if (extra > 0) {
      extra -= 1;
    }
    for (let index = 0; index < amount; index += 1) {
      assigned.push(week);
    }
  }
  return assigned;
}

function journeyId(group: '8002' | '8003' | '8004', sequence: number): string {
  return `66666666-0000-4000-${group}-${sequence.toString(16).padStart(12, '0')}`;
}

function journeyDate(index: number): string {
  const date = new Date(Date.UTC(2025, 8, 8) + index * 86_400_000);
  return date.toISOString().slice(0, 10);
}

function firstSentence(body: string): string {
  const cut = body.split('. ')[0] ?? body;
  return cut.endsWith('.') ? cut : `${cut}.`;
}

function validWeek(value: number): boolean {
  return Number.isInteger(value) && value >= 1 && value <= 40;
}

function validDay(start: number | null, end: number | null): boolean {
  if (start === null && end === null) {
    return true;
  }
  if (start === null || end === null) {
    return false;
  }
  return Number.isInteger(start) && Number.isInteger(end) && start >= 0 && end <= 6 && start <= end;
}

function sqlText(value: string): string {
  return value.replaceAll("'", "''");
}

function isConflict(error: unknown): boolean {
  return error instanceof Error && (error.name === 'DailyJourneyConflict' || error.message === 'unique');
}
