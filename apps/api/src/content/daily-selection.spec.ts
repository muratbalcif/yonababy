import {
  DAILY_DEFAULT_SLOT_ID,
  claimDailyAssignment,
  dailySlotsConflict,
  formatIsoDate,
  istanbulToday,
  listDailyReadings,
  selectDailyContent,
  selectDailyNotification,
  type DailyCandidate,
  type DailyShowing,
} from '@yonababy/shared';

const today = '2026-10-03';
const open = {};

function row(overrides: Partial<DailyCandidate> = {}): DailyCandidate {
  return {
    id: 'slot-b',
    category: 'message',
    status: 'published',
    publishDate: '2026-10-01',
    weekStart: null,
    weekEnd: null,
    dayStart: null,
    dayEnd: null,
    priority: 0,
    title: 'Günün notu',
    body: 'Kısa bir karşılama.',
    sourceCount: 0,
    ...overrides,
  };
}

function fallback(): DailyCandidate {
  return row({
    id: DAILY_DEFAULT_SLOT_ID,
    category: 'general',
    publishDate: '2020-01-01',
    title: 'Bugünün notu',
    body: 'Bugün için ayrıca bir yayın seçilmedi.',
  });
}

describe('daily selection policy', () => {
  it('keeps the same result for the same inputs', () => {
    const rows = [row({ id: 'a', priority: 2, weekStart: 12, weekEnd: 12 }), row({ id: 'b', priority: 1, weekStart: 12, weekEnd: 12 })];
    expect(selectDailyContent(rows, today, 12, 3, open)?.id).toBe(selectDailyContent(rows, today, 12, 3, open)?.id);
  });

  it('matches an inclusive pregnancy week and day window', () => {
    const rows = [
      row({ id: 'early', weekStart: 12, weekEnd: 12, dayStart: 0, dayEnd: 2 }),
      row({ id: 'today', weekStart: 12, weekEnd: 12, dayStart: 3, dayEnd: 6 }),
    ];
    expect(selectDailyContent(rows, today, 12, 3, open)?.id).toBe('today');
    expect(selectDailyContent(rows, today, 12, 2, open)?.id).toBe('early');
  });

  it('uses a preferred unbounded item before the general fallback', () => {
    const rows = [row({ id: 'open-message' }), row({ id: 'week', category: 'growth', weekStart: 4, weekEnd: 4, sourceCount: 1 }), fallback()];
    expect(selectDailyContent(rows, today, 12, 1, open)?.id).toBe('open-message');
  });

  it('skips a closed category and still shows general content when every category is closed', () => {
    const closed = {
      message: false,
      growth: false,
      advice: false,
      care: false,
      spirit: false,
      motivation: false,
      rest: false,
      caution: false,
    };
    const rows = [row({ id: 'message' }), row({ id: 'general-slot', category: 'general' }), fallback()];
    expect(selectDailyContent(rows, today, 12, 1, closed)?.id).toBe('general-slot');
  });

  it('uses the predetermined default when nothing else is published', () => {
    expect(selectDailyContent([fallback(), row({ id: 'future', publishDate: '2026-10-04' })], today, null, null, open)?.id).toBe(DAILY_DEFAULT_SLOT_ID);
  });

  it('does not repeat an item shown in the last 7 days while another exists', () => {
    const rows = [row({ id: 'old', priority: 5 }), row({ id: 'fresh', priority: 1 })];
    const shown: DailyShowing[] = [{ id: 'old', shownOn: '2026-10-01' }];
    expect(selectDailyContent(rows, today, 10, 0, open, shown)?.id).toBe('fresh');
  });

  it('allows a repeat when no alternative remains', () => {
    const rows = [row({ id: 'only' })];
    const shown: DailyShowing[] = [{ id: 'only', shownOn: '2026-09-30' }];
    expect(selectDailyContent(rows, today, 10, 0, open, shown)?.id).toBe('only');
  });

  it('orders by priority, then oldest showing, then id', () => {
    const rows = [
      row({ id: 'b', priority: 3 }),
      row({ id: 'a', priority: 3 }),
      row({ id: 'c', priority: 9 }),
    ];
    const shown: DailyShowing[] = [
      { id: 'a', shownOn: '2026-09-01' },
      { id: 'b', shownOn: '2026-09-20' },
    ];
    expect(selectDailyContent(rows, today, 10, 0, open, shown)?.id).toBe('c');
    expect(selectDailyContent(rows.filter((item) => item.id !== 'c'), today, 10, 0, open, shown)?.id).toBe('a');
  });

  it('skips week-bound rows when the pregnancy week is unknown', () => {
    const rows = [row({ id: 'week-only', weekStart: 12, weekEnd: 12 }), row({ id: 'open-message' })];
    expect(selectDailyContent(rows, today, null, null, open)?.id).toBe('open-message');
  });

  it('hides archived rows and returns null when nothing is published', () => {
    expect(selectDailyContent([row({ id: 'old', status: 'archived' }), fallback()], today, 10, 0, open)?.id).toBe(DAILY_DEFAULT_SLOT_ID);
    expect(selectDailyContent([], today, 10, 0, open)).toBeNull();
  });

  it('flags overlapping windows on the same day and category', () => {
    const left = row({ publishDate: today, weekStart: 10, weekEnd: 12 });
    const overlap = row({ publishDate: today, weekStart: 12, weekEnd: 14 });
    const otherCategory = row({ category: 'rest', publishDate: today, weekStart: 10, weekEnd: 12 });
    expect(dailySlotsConflict(left, overlap)).toBe(true);
    expect(dailySlotsConflict(left, otherCategory)).toBe(false);
  });

  it('hides drafts, future dates and unsourced health text', () => {
    const rows = [
      row({ id: 'draft', status: 'draft' }),
      row({ id: 'tomorrow', publishDate: '2026-10-04' }),
      row({ id: 'health', category: 'growth', sourceCount: 0, body: 'Uydurma ölçü.' }),
      fallback(),
    ];
    expect(selectDailyContent(rows, today, 12, 0, open)?.id).toBe(DAILY_DEFAULT_SLOT_ID);
  });

  it('keeps the first assignment when a second choice arrives for the same user and date', () => {
    const key = 'guest-user:2026-10-03:home';
    const store = new Map<string, string>();
    const first = claimDailyAssignment(store.get(key) ?? null, 'slot-a');
    store.set(key, first!);
    const second = claimDailyAssignment(store.get(key) ?? null, 'slot-b');
    expect(first).toBe('slot-a');
    expect(second).toBe('slot-a');
    expect(claimDailyAssignment(store.get('other-user:2026-10-03:home') ?? null, 'slot-b')).toBe('slot-b');
    expect(claimDailyAssignment(store.get('guest-user:2026-10-03:notification') ?? null, 'slot-b')).toBe('slot-b');
  });

  it('keeps the Istanbul calendar when UTC is still the previous day', () => {
    expect(formatIsoDate(istanbulToday(new Date('2026-10-03T20:30:00.000Z')))).toBe('2026-10-03');
    expect(formatIsoDate(istanbulToday(new Date('2026-10-03T21:30:00.000Z')))).toBe('2026-10-04');
  });

  it('treats the next local date as a new assignment', () => {
    const store = new Map<string, string>();
    store.set('user:2026-10-03:home', 'slot-a');
    expect(claimDailyAssignment(store.get('user:2026-10-04:home') ?? null, 'slot-b')).toBe('slot-b');
  });

  it('lists published pregnancy writings and leaves the placeholder out', () => {
    const rows = [
      fallback(),
      row({ id: 'future', publishDate: '2026-10-05', title: 'İleri tarih' }),
      row({ id: 'draft', status: 'draft', title: 'Taslak' }),
      row({ id: 'early', category: 'growth', weekStart: 0, weekEnd: 13, sourceCount: 1, priority: 2, title: 'İlk aylar' }),
      row({ id: 'late', category: 'care', weekStart: 28, weekEnd: 41, sourceCount: 1, priority: 3, title: 'Son aylar' }),
      row({ id: 'rest', category: 'rest', priority: 1, title: 'Mola' }),
      row({ id: 'unsourced', category: 'advice', sourceCount: 0, title: 'Kaynaksız' }),
    ];
    expect(listDailyReadings(rows, today, 8, 2).map((item) => item.id)).toEqual(['early', 'rest']);
    expect(listDailyReadings(rows, today, null, null).map((item) => item.id)).toEqual(['rest']);
  });

  it('can choose a notification that is not the pinned home fallback', () => {
    const rows = [row({ id: 'closed-growth', category: 'growth', weekStart: 12, weekEnd: 12, sourceCount: 1 }), fallback()];
    const closedGrowth = { growth: false };
    expect(selectDailyContent(rows, today, 12, 2, closedGrowth)?.id).toBe(DAILY_DEFAULT_SLOT_ID);
    expect(selectDailyNotification(rows, today, 12, 2, closedGrowth)).toBeNull();
  });
});
