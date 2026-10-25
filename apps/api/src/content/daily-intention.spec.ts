import {
  allows,
  copyDailyIntentions,
  planDailyIntentionSeed,
  refreshDailyIntention,
  selectDailyIntention,
  spiritualNoticeContentId,
  type DailyIntentionCandidate,
} from '@yonababy/shared';
import { DAILY_INTENTION_SEEDS, applyDailyIntentionSync, pendingDailyIntentionSeeds, seedDailyIntentions } from './daily-intention-seed.js';

const date = '2026-10-10';
const user = 'user-a';

function row(overrides: Partial<DailyIntentionCandidate> = {}): DailyIntentionCandidate {
  return {
    id: '11111111-1111-4111-8111-111111111111',
    title: 'Niyet',
    text: 'Bugün yumuşak olmayı niyet ediyorum.',
    publishDate: null,
    status: 'published',
    priority: 0,
    ...overrides,
  };
}

describe('daily intention selection', () => {
  it('uses today\'s published intention and keeps an undated one in the general pool', () => {
    const today = row({ id: 'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb', publishDate: date, priority: 1 });
    const undated = row({ id: 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa' });
    const yesterday = row({ id: 'cccccccc-cccc-4ccc-8ccc-cccccccccccc', publishDate: '2026-10-09', priority: 9 });
    const tomorrow = row({ id: 'dddddddd-dddd-4ddd-8ddd-dddddddddddd', publishDate: '2026-10-11', priority: 9 });
    const draft = row({ id: 'eeeeeeee-eeee-4eee-8eee-eeeeeeeeeeee', publishDate: date, status: 'draft', priority: 9 });
    expect(selectDailyIntention([undated, today, yesterday, tomorrow, draft], user, date)).toBe(today.id);
    expect(selectDailyIntention([undated, yesterday, draft], user, date)).toBe(undated.id);
    expect(selectDailyIntention([yesterday, tomorrow, draft], user, date)).toBeNull();
  });

  it('selects the same intention without a pregnancy week', () => {
    const first = row({ id: 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', priority: 2 });
    const second = row({ id: 'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb', priority: 2 });
    const picked = selectDailyIntention([second, first], user, date);
    expect(picked).toBe(selectDailyIntention([first, second], user, date));
    expect([first.id, second.id]).toContain(picked);
  });

  it('stays on the same intention for one day and changes across the next week', () => {
    const items = Array.from({ length: 40 }, (_, index) => row({
      id: `aaaaaaaa-aaaa-4aaa-8aaa-${(index + 1).toString(16).padStart(12, '0')}`,
      priority: index === 0 ? 8 : 0,
    }));
    const same = Array.from({ length: 10 }, () => selectDailyIntention(items, user, date));
    expect(new Set(same).size).toBe(1);
    const seen: string[] = [];
    for (let day = 1; day <= 7; day += 1) {
      const picked = selectDailyIntention(items, user, `2026-10-${String(day).padStart(2, '0')}`, seen);
      expect(picked).toBeTruthy();
      expect(seen).not.toContain(picked);
      seen.push(picked!);
    }
    expect(new Set(seen).size).toBe(7);
    const only = row();
    expect(selectDailyIntention([only], user, date, [only.id])).toBe(only.id);
  });

  it('refreshes to another intention and does not invent one when the pool has a single row', () => {
    const first = row({ id: 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa' });
    const second = row({ id: 'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb' });
    expect(refreshDailyIntention([first, second], user, date, [first.id])).toBe(second.id);
    expect(refreshDailyIntention([first], user, date, [first.id])).toBeNull();
    expect(refreshDailyIntention([], user, date, [])).toBeNull();
  });

  it('copies only intention rows and skips a second copy of the same id', () => {
    const result = copyDailyIntentions([
      { id: 'keep', title: ' Niyet ', text: ' Metin ', publishDate: null, status: 'published', priority: 3, source: ' Not ', purpose: 'intention' },
      { id: 'keep', title: 'Niyet', text: 'Metin', publishDate: null, status: 'published', priority: 3, source: null, purpose: 'intention' },
      { id: 'blank', title: ' ', text: 'Metin', publishDate: null, status: 'published', priority: 0, source: null, purpose: 'intention' },
      { id: 'prayer', title: 'Dua', text: 'Metin', publishDate: null, status: 'published', priority: 0, source: null, purpose: 'prayer' },
    ]);
    expect(result.copied).toEqual([
      { id: 'keep', title: 'Niyet', text: 'Metin', publishDate: null, status: 'published', priority: 3, source: 'Not' },
    ]);
    expect(result.skipped).toEqual(['keep', 'blank']);
  });

  it('plans a seed insert only for missing ids', () => {
    const rows = [
      { id: 'old', title: 'Eski', text: 'Metin' },
      { id: 'new', title: 'Yeni', text: 'Metin' },
    ];
    expect(planDailyIntentionSeed(new Set(['old']), rows).map((row) => row.id)).toEqual(['new']);
    expect(planDailyIntentionSeed(new Set(['old', 'new']), rows)).toEqual([]);
  });

  it('sends the assigned intention and skips a stale content intention', () => {
    const stops = { prayer: 'prayer', reading: 'verse', reflection: 'note', dhikr: 'dhikr' };
    expect(spiritualNoticeContentId('daily-intention', stops)).toBe('daily-intention');
    expect(spiritualNoticeContentId(null, stops)).toBe('prayer');
    expect(spiritualNoticeContentId(null, { prayer: null, reading: null, reflection: null, dhikr: null })).toBeNull();
  });

  it('seeds the original intentions once and leaves an edited row alone', async () => {
    expect(DAILY_INTENTION_SEEDS).toHaveLength(240);
    expect(new Set(DAILY_INTENTION_SEEDS.map((row) => row.id)).size).toBe(240);
    expect(new Set(DAILY_INTENTION_SEEDS.map((row) => row.title)).size).toBe(240);
    expect(new Set(DAILY_INTENTION_SEEDS.map((row) => row.text)).size).toBe(240);
    expect(DAILY_INTENTION_SEEDS.every((row) => row.status === 'published' && row.publishDate === null && row.source === 'Özgün editoryal niyet')).toBe(true);
    const firstId = DAILY_INTENTION_SEEDS[0]?.id ?? '';
    expect(pendingDailyIntentionSeeds([firstId]).some((row) => row.id === firstId)).toBe(false);
    const created: string[] = [];
    const store = {
      dailyIntention: {
        findMany: async () => [{ id: firstId }],
        create: async (args: { data: { id: string; title: string } }) => {
          created.push(args.data.title);
        },
      },
    };
    expect(await seedDailyIntentions(store)).toBe(239);
    expect(created).not.toContain(DAILY_INTENTION_SEEDS[0]?.title);
    const previous = process.env.NODE_ENV;
    process.env.NODE_ENV = 'production';
    try {
      expect(await seedDailyIntentions(store)).toBe(0);
    } finally {
      process.env.NODE_ENV = previous;
    }
    expect(created).toHaveLength(239);
    const present = {
      dailyIntention: {
        findMany: async () => DAILY_INTENTION_SEEDS.map((row) => ({ id: row.id })),
        create: async () => {
          throw new Error('Var olan niyet yeniden yazıldı.');
        },
      },
    };
    await expect(applyDailyIntentionSync(present)).resolves.toEqual({ added: 0, skipped: 240, total: 240 });
  });

  it('does not let a viewer edit intentions', () => {
    const viewer = { roleKeys: [], direct: ['content.view'], granted: [] };
    const editor = { roleKeys: [], direct: ['content.edit'], granted: [] };
    expect(allows(viewer, 'content.edit')).toBe(false);
    expect(allows(viewer, 'content.publish')).toBe(false);
    expect(allows(editor, 'content.edit')).toBe(true);
  });
});
