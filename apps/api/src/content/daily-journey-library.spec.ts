import { describe, expect, it } from 'vitest';
import { dailySlotsConflict } from '@yonababy/shared';
import { dailyLibrary } from './daily-library.js';
import {
  applyDailyJourneySeed,
  dailyJourneySql,
  journeyNoteProblem,
  type DailyJourneyNote,
  type DailyJourneyStore,
} from './daily-journey.js';
import { journeyNotes } from './daily-journey-library.js';

const blocked = /teşhis|tedavi|doz|miligram|santimetre|şifa|günah|sevap|ayet|hadis|kesin sonuç|mezhep|fetva|haram|helal/i;

describe('daily journey library', () => {
  const notes = journeyNotes();
  const existing = dailyLibrary();

  it('publishes 400 sourced notes across growth, care and spirit', () => {
    const audit = auditNotes(notes, existing.map((note) => ({ title: note.title, body: note.body })));
    expect(audit.total).toBe(400);
    expect(audit.byCategory).toEqual({ growth: 200, care: 100, spirit: 100 });
    expect(audit.duplicateTitles).toEqual([]);
    expect(audit.duplicateBodies).toEqual([]);
    expect(audit.empty).toBe(0);
    expect(audit.invalidWeek).toBe(0);
    expect(audit.invalidDay).toBe(0);
    expect(audit.invalidCategory).toBe(0);
    expect(audit.overlapTitles).toEqual([]);
    expect(audit.overlapBodies).toEqual([]);
    expect(audit.conflicts).toBe(0);
    expect(audit.bands.growth).toEqual({ early: 65, mid: 70, late: 65 });
    expect(audit.bands.care.early).toBeGreaterThan(0);
    expect(audit.bands.care.mid).toBeGreaterThan(0);
    expect(audit.bands.care.late).toBeGreaterThan(0);
    expect(audit.bands.spirit).toEqual(audit.bands.care);
    expect(notes.every((note) => note.weekStart >= 1 && note.weekStart <= 40)).toBe(true);
    expect(notes.every((note) => !blocked.test(`${note.title} ${note.body}`))).toBe(true);
    expect(notes.every((note) => note.publishDate <= '2026-10-09')).toBe(true);
    expect(new Set(notes.map((note) => note.key)).size).toBe(400);
  });

  it('creates the library once and leaves edited rows unchanged', async () => {
    const store = memoryStore();
    const first = await applyDailyJourneySeed(store, notes);
    expect(first).toEqual({ created: 400, unchanged: 0, skipped: 0, conflicts: 0, failed: 0 });
    const sample = notes[0]!;
    const saved = store.rows.get(sample.contentId);
    if (!saved) {
      throw new Error('missing');
    }
    saved.title = 'Yönetim değiştirdi';
    saved.body = 'Bu metin seed tarafından ezilmemeli.';
    saved.publishDate = '2030-01-01';
    const second = await applyDailyJourneySeed(store, notes);
    expect(second).toEqual({ created: 0, unchanged: 400, skipped: 0, conflicts: 0, failed: 0 });
    expect(store.rows.get(sample.contentId)).toMatchObject({
      title: 'Yönetim değiştirdi',
      body: 'Bu metin seed tarafından ezilmemeli.',
      publishDate: '2030-01-01',
    });
  });

  it('does not restore a deleted seed row', async () => {
    const store = memoryStore();
    await applyDailyJourneySeed(store, notes);
    const sample = notes[3]!;
    store.rows.delete(sample.contentId);
    const again = await applyDailyJourneySeed(store, [sample]);
    expect(again).toEqual({ created: 0, unchanged: 0, skipped: 1, conflicts: 0, failed: 0 });
    expect(store.rows.has(sample.contentId)).toBe(false);
  });

  it('skips an invalid note and records title conflicts and insert failures', async () => {
    const store = memoryStore();
    store.titles.set('Dolu başlık', 'other-id');
    const invalid = { ...notes[0]!, title: '   ', contentId: '66666666-0000-4000-8002-000000000999' };
    const clash = { ...notes[1]!, title: 'Dolu başlık', contentId: '66666666-0000-4000-8002-000000000998', key: 'daily-journey:growth:clash' };
    const broken = { ...notes[2]!, contentId: '66666666-0000-4000-8002-000000000997', key: 'daily-journey:growth:fail' };
    store.fail.add(broken.contentId);
    const result = await applyDailyJourneySeed(store, [invalid, clash, broken]);
    expect(journeyNoteProblem(invalid)).toBe('empty');
    expect(result).toEqual({ created: 0, unchanged: 0, skipped: 1, conflicts: 1, failed: 1 });
  });

  it('keeps the sql insert-only', () => {
    const sql = dailyJourneySql(notes);
    expect(sql).toContain('ON CONFLICT ("id") DO NOTHING');
    expect(sql).not.toContain('UPDATE');
    expect(sql.match(/INSERT INTO/g)).toHaveLength(3);
  });
});

function auditNotes(notes: DailyJourneyNote[], existing: Array<{ title: string; body: string }>) {
  const titles = new Map<string, number>();
  const bodies = new Map<string, number>();
  const byCategory = { growth: 0, care: 0, spirit: 0 };
  const bands = {
    growth: { early: 0, mid: 0, late: 0 },
    care: { early: 0, mid: 0, late: 0 },
    spirit: { early: 0, mid: 0, late: 0 },
  };
  let empty = 0;
  let invalidWeek = 0;
  let invalidDay = 0;
  let invalidCategory = 0;
  const existingTitles = new Set(existing.map((note) => note.title));
  const existingBodies = new Set(existing.map((note) => note.body));
  const overlapTitles: string[] = [];
  const overlapBodies: string[] = [];
  for (const note of notes) {
    titles.set(note.title, (titles.get(note.title) ?? 0) + 1);
    bodies.set(note.body, (bodies.get(note.body) ?? 0) + 1);
    if (note.category === 'growth' || note.category === 'care' || note.category === 'spirit') {
      byCategory[note.category] += 1;
      bands[note.category][bandOf(note.weekStart)] += 1;
    } else {
      invalidCategory += 1;
    }
    if (!note.title.trim() || !note.body.trim()) {
      empty += 1;
    }
    if (journeyNoteProblem(note) === 'week') {
      invalidWeek += 1;
    }
    if (journeyNoteProblem(note) === 'day') {
      invalidDay += 1;
    }
    if (existingTitles.has(note.title)) {
      overlapTitles.push(note.title);
    }
    if (existingBodies.has(note.body)) {
      overlapBodies.push(note.body);
    }
  }
  let conflicts = 0;
  for (let index = 0; index < notes.length; index += 1) {
    const left = notes[index]!;
    if (notes.slice(index + 1).some((right) => dailySlotsConflict(asCandidate(left), asCandidate(right)))) {
      conflicts += 1;
    }
  }
  return {
    total: notes.length,
    byCategory,
    bands,
    duplicateTitles: [...titles.entries()].filter((entry) => entry[1] > 1).map((entry) => entry[0]),
    duplicateBodies: [...bodies.entries()].filter((entry) => entry[1] > 1).map((entry) => entry[0]),
    empty,
    invalidWeek,
    invalidDay,
    invalidCategory,
    overlapTitles,
    overlapBodies,
    conflicts,
  };
}

function bandOf(week: number): 'early' | 'mid' | 'late' {
  if (week <= 13) {
    return 'early';
  }
  if (week <= 27) {
    return 'mid';
  }
  return 'late';
}

function asCandidate(note: DailyJourneyNote) {
  return {
    id: note.slotId,
    category: note.category,
    status: 'published',
    publishDate: note.publishDate,
    weekStart: note.weekStart,
    weekEnd: note.weekEnd,
    dayStart: note.dayStart,
    dayEnd: note.dayEnd,
    priority: note.priority,
    title: note.title,
    body: note.body,
    sourceCount: 1,
  };
}

function memoryStore(): DailyJourneyStore & {
  rows: Map<string, { title: string; body: string; publishDate: string }>;
  applied: Set<string>;
  titles: Map<string, string>;
  fail: Set<string>;
} {
  const rows = new Map<string, { title: string; body: string; publishDate: string }>();
  const applied = new Set<string>();
  const titles = new Map<string, string>();
  const fail = new Set<string>();
  const store: DailyJourneyStore & {
    rows: typeof rows;
    applied: typeof applied;
    titles: typeof titles;
    fail: typeof fail;
  } = {
    rows,
    applied,
    titles,
    fail,
    async findByContentId(contentId) {
      return rows.get(contentId) ?? null;
    },
    async findApplied(contentId) {
      return applied.has(contentId);
    },
    async findTitleOwner(title) {
      return titles.get(title) ?? null;
    },
    async insert(note) {
      if (fail.has(note.contentId)) {
        throw new Error('insert failed');
      }
      if (rows.has(note.contentId) || titles.has(note.title)) {
        const error = new Error('unique');
        error.name = 'DailyJourneyConflict';
        throw error;
      }
      rows.set(note.contentId, { title: note.title, body: note.body, publishDate: note.publishDate });
      titles.set(note.title, note.contentId);
    },
    async markApplied(contentId) {
      applied.add(contentId);
    },
  };
  return store;
}
