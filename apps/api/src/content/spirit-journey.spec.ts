import { approachingBirth, refreshSpiritRole, reuseSpiritJourney, selectBirthPreparation, selectSpiritJourney, spiritContentGaps, spiritJourneyRole, spiritRefreshExclude, type SpiritJourneyCandidate, type SpiritJourneyRoles } from '@yonababy/shared';

const user = 'user-a';
const date = '2026-10-05';

function item(overrides: Partial<SpiritJourneyCandidate> = {}): SpiritJourneyCandidate {
  return {
    id: 'item-a',
    type: 'editorial',
    status: 'published',
    purpose: null,
    themeSlug: null,
    weekStart: null,
    weekEnd: null,
    priority: 0,
    sourceCount: 1,
    ...overrides,
  };
}

describe('spirit journey selection', () => {
  it('maps existing types without a stored purpose', () => {
    expect(spiritJourneyRole({ type: 'dua', purpose: null })).toBe('prayer');
    expect(spiritJourneyRole({ type: 'ayet', purpose: null })).toBe('verse');
    expect(spiritJourneyRole({ type: 'editorial', purpose: 'intention' })).toBe('intention');
    expect(spiritJourneyRole({ type: 'week_development', purpose: null })).toBeNull();
  });

  it('prefers the pregnancy week, then a general published item', () => {
    const picked = selectSpiritJourney({
      items: [
        item({ id: 'week', type: 'dua', weekStart: 18, weekEnd: 20 }),
        item({ id: 'other', type: 'dua', weekStart: 30, weekEnd: 32 }),
        item({ id: 'general', type: 'dua' }),
      ],
      userId: user,
      date,
      week: 18,
      themeSlug: null,
      recentIds: [],
    });
    expect(picked.prayer).toBe('week');
    const fallback = selectSpiritJourney({
      items: [
        item({ id: 'other', type: 'dua', weekStart: 30, weekEnd: 32 }),
        item({ id: 'general', type: 'dua' }),
      ],
      userId: user,
      date,
      week: 18,
      themeSlug: null,
      recentIds: [],
    });
    expect(fallback.prayer).toBe('general');
  });

  it('skips unpublished and sourceless rows and stays stable for the same user and day', () => {
    const items = [
      item({ id: 'draft', type: 'dua', status: 'draft', priority: 9 }),
      item({ id: 'bare', type: 'dua', sourceCount: 0, priority: 9 }),
      item({ id: 'one', type: 'dua', priority: 1 }),
      item({ id: 'two', type: 'dua', priority: 1 }),
    ];
    const input = { items, userId: user, date, week: null, themeSlug: null, recentIds: [] };
    const first = selectSpiritJourney(input);
    const second = selectSpiritJourney(input);
    expect(first).toEqual(second);
    expect(['one', 'two']).toContain(first.prayer);
    expect(first.prayer).not.toBe('draft');
    expect(first.prayer).not.toBe('bare');
  });

  it('avoids a recently shown item and does not reuse the verse as the reflection', () => {
    const picked = selectSpiritJourney({
      items: [
        item({ id: 'seen', type: 'dua' }),
        item({ id: 'fresh', type: 'dua' }),
        item({ id: 'verse', type: 'ayet' }),
        item({ id: 'thought', type: 'editorial' }),
      ],
      userId: user,
      date,
      week: null,
      themeSlug: 'sukur',
      recentIds: ['seen'],
    });
    expect(picked.prayer).toBe('fresh');
    expect(picked.reading).toBe('verse');
    expect(picked.reflection).toBe('thought');
    expect(picked.reading).not.toBe(picked.reflection);
  });

  it('prefers the chosen theme and the higher priority', () => {
    const themed = selectSpiritJourney({
      items: [
        item({ id: 'plain', type: 'dua' }),
        item({ id: 'themed', type: 'dua', themeSlug: 'sukur' }),
      ],
      userId: user,
      date,
      week: null,
      themeSlug: 'sukur',
      recentIds: [],
    });
    expect(themed.prayer).toBe('themed');
    const ranked = ['2026-10-05', '2026-10-06'].map((day) => selectSpiritJourney({
      items: [
        item({ id: 'low', type: 'zikir', priority: 1 }),
        item({ id: 'high', type: 'zikir', priority: 4 }),
      ],
      userId: user,
      date: day,
      week: 32,
      themeSlug: null,
      recentIds: [],
    }).dhikr);
    expect(new Set(ranked)).toEqual(new Set(['high', 'low']));
  });

  it('keeps the same day assignment when the theme changes and opens a new one on the next day', () => {
    const locked: SpiritJourneyRoles = {
      intention: 'keep',
      prayer: 'keep-prayer',
      reading: null,
      reflection: null,
      dhikr: null,
      babyPrompt: null,
    };
    const next: SpiritJourneyRoles = {
      intention: 'other',
      prayer: 'other-prayer',
      reading: 'verse',
      reflection: null,
      dhikr: null,
      babyPrompt: null,
    };
    expect(reuseSpiritJourney(locked, next)).toEqual(locked);
    expect(reuseSpiritJourney(null, next)).toEqual(next);
    expect(reuseSpiritJourney({ ...locked, intention: null, prayer: null }, next)).toEqual(next);
  });

  it('prefers a week match over a themed item from another week', () => {
    const picked = selectSpiritJourney({
      items: [
        item({ id: 'week-plain', type: 'dua', weekStart: 18, weekEnd: 20 }),
        item({ id: 'theme-general', type: 'dua', themeSlug: 'huzur' }),
        item({ id: 'week-theme', type: 'dua', weekStart: 18, weekEnd: 20, themeSlug: 'huzur' }),
      ],
      userId: user,
      date,
      week: 18,
      themeSlug: 'huzur',
      recentIds: [],
    });
    expect(picked.prayer).toBe('week-theme');
    const weekOnly = selectSpiritJourney({
      items: [
        item({ id: 'week-plain', type: 'dua', weekStart: 18, weekEnd: 20 }),
        item({ id: 'theme-general', type: 'dua', themeSlug: 'huzur' }),
      ],
      userId: user,
      date,
      week: 18,
      themeSlug: 'huzur',
      recentIds: [],
    });
    expect(weekOnly.prayer).toBe('week-plain');
  });

  it('keeps birth preparation on the existing birth theme', () => {
    const input = {
      items: [
        item({ id: 'birth-prayer', type: 'dua', themeSlug: 'dogum-hazirlik' }),
        item({ id: 'other-prayer', type: 'dua', themeSlug: 'huzur' }),
        item({ id: 'draft', type: 'dua', themeSlug: 'dogum-hazirlik', status: 'draft' }),
        item({ id: 'bare', type: 'dua', themeSlug: 'dogum-hazirlik', sourceCount: 0 }),
        item({ id: 'birth-verse', type: 'ayet', themeSlug: 'dogum-hazirlik', purpose: 'verse' }),
        item({ id: 'birth-dhikr', type: 'zikir', themeSlug: 'dogum-hazirlik' }),
        item({ id: 'birth-intention', type: 'editorial', themeSlug: 'dogum-hazirlik', purpose: 'intention' }),
      ],
      userId: user,
      date,
      week: 36,
      themeSlug: null,
      recentIds: [],
    };
    const first = selectBirthPreparation(input);
    const second = selectBirthPreparation(input);
    expect(first).toEqual(second);
    expect(first.prayer).toBe('birth-prayer');
    expect(first.reading).toBe('birth-verse');
    expect(first.dhikr).toBe('birth-dhikr');
    expect(first.intention).toBe('birth-intention');
    expect(Object.values(first)).not.toContain('other-prayer');
    expect(Object.values(first)).not.toContain('draft');
    expect(Object.values(first)).not.toContain('bare');
  });

  it('skips a recently shown birth item when another published one exists', () => {
    const picked = selectBirthPreparation({
      items: [
        item({ id: 'shown', type: 'dua', themeSlug: 'dogum-hazirlik', priority: 2 }),
        item({ id: 'fresh', type: 'dua', themeSlug: 'dogum-hazirlik', priority: 2 }),
      ],
      userId: user,
      date,
      week: 36,
      themeSlug: null,
      recentIds: ['shown'],
    });
    expect(picked.prayer).toBe('fresh');
  });

  it('refreshes one role without repeating the current item until the pool wraps', () => {
    const duas = [
      item({ id: '11111111-1111-4111-8111-111111111111', type: 'dua', priority: 1 }),
      item({ id: '22222222-2222-4222-8222-222222222222', type: 'dua', priority: 1 }),
      item({ id: '33333333-3333-4333-8333-333333333333', type: 'dua', priority: 1 }),
    ];
    const verse = item({ id: '44444444-4444-4444-8444-444444444444', type: 'ayet' });
    const thought = item({ id: '55555555-5555-4555-8555-555555555555', type: 'editorial' });
    const draft = item({ id: '66666666-6666-4666-8666-666666666666', type: 'dua', status: 'draft', priority: 9 });
    const items = [...duas, verse, thought, draft];
    const base = { items, userId: user, date, week: null, themeSlug: null, recentIds: [] as string[], reservedIds: [] as string[] };
    const first = refreshSpiritRole({ ...base, role: 'prayer', excludeIds: [duas[0].id] });
    expect(first).not.toBe(duas[0].id);
    expect(duas.map((row) => row.id)).toContain(first);
    const second = refreshSpiritRole({ ...base, role: 'prayer', excludeIds: [duas[0].id, first!] });
    expect(second).not.toBe(first);
    expect(second).not.toBe(duas[0].id);
    const wrapped = refreshSpiritRole({
      ...base,
      role: 'prayer',
      excludeIds: duas.map((row) => row.id),
    });
    expect(duas.map((row) => row.id)).toContain(wrapped);
    expect(refreshSpiritRole({ ...base, role: 'verse', excludeIds: [verse.id] })).toBe(verse.id);
    const weekOnly = item({ id: '77777777-7777-4777-8777-777777777777', type: 'dua', weekStart: 20, weekEnd: 24 });
    const general = item({ id: '88888888-8888-4888-8888-888888888888', type: 'dua' });
    expect(refreshSpiritRole({
      ...base,
      items: [weekOnly, general],
      week: 22,
      role: 'prayer',
      excludeIds: [weekOnly.id],
    })).toBe(general.id);
    const themed = item({ id: '99999999-9999-4999-8999-999999999999', type: 'dua', themeSlug: 'sabir' });
    const otherTheme = item({ id: 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', type: 'dua', themeSlug: 'sukur' });
    expect(refreshSpiritRole({
      ...base,
      items: [themed, otherTheme],
      themeSlug: 'sabir',
      role: 'prayer',
      excludeIds: [themed.id],
    })).toBe(otherTheme.id);
    expect(refreshSpiritRole({ ...base, role: 'reflection', excludeIds: [], reservedIds: [verse.id] })).toBe(thought.id);
    expect(refreshSpiritRole({ ...base, role: 'prayer', excludeIds: [duas[0].id] })).not.toBe(verse.id);
  });

  it('keeps today\'s published intention and does not repeat it on refresh', () => {
    const stored = item({
      id: '350bfb3a-5b87-48b6-890e-e5ea479a8519',
      type: 'editorial',
      purpose: 'intention',
      themeSlug: 'huzur',
      weekStart: 0,
      weekEnd: 41,
      priority: 10,
    });
    const otherDay = item({
      id: 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
      type: 'editorial',
      purpose: 'intention',
      publishDate: '2026-10-08',
    });
    const today = item({
      id: 'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
      type: 'editorial',
      purpose: 'intention',
      publishDate: '2026-10-09',
    });
    const draft = item({
      id: 'cccccccc-cccc-4ccc-8ccc-cccccccccccc',
      type: 'editorial',
      purpose: 'intention',
      status: 'draft',
      publishDate: '2026-10-09',
      priority: 9,
    });
    const base = {
      items: [stored, otherDay, today, draft, item({ id: 'reflection', type: 'editorial', purpose: 'reflection' })],
      userId: user,
      date: '2026-10-09',
      week: 20,
      themeSlug: 'aile',
      recentIds: [] as string[],
    };
    expect(selectSpiritJourney(base).intention).toBe(today.id);
    expect(selectSpiritJourney({ ...base, items: [stored, otherDay, draft] }).intention).toBe(stored.id);
    expect(selectSpiritJourney({ ...base, week: null, items: [stored] }).intention).toBe(stored.id);
    expect(selectSpiritJourney({ ...base, items: [otherDay] }).intention).toBeNull();
    const second = item({
      id: 'dddddddd-dddd-4ddd-8ddd-dddddddddddd',
      type: 'editorial',
      purpose: 'intention',
      publishDate: '2026-10-09',
    });
    expect(refreshSpiritRole({
      ...base,
      items: [today, second],
      role: 'intention',
      excludeIds: [today.id],
      reservedIds: [],
    })).toBe(second.id);
    expect(refreshSpiritRole({
      ...base,
      items: [stored],
      role: 'intention',
      excludeIds: [stored.id],
      reservedIds: [],
    })).toBeNull();
  });

  it('keeps one day stable and walks the pool on the next days', () => {
    const prayers = Array.from({ length: 8 }, (_, index) => item({
      id: `prayer-${index}`,
      type: 'dua',
      priority: index === 0 ? 9 : 0,
      themeSlug: 'sukur',
    }));
    const outsider = item({ id: 'other-theme', type: 'dua', themeSlug: 'huzur' });
    const input = {
      items: [...prayers, outsider],
      userId: user,
      week: 18,
      themeSlug: 'sukur',
    };
    const firstDay = Array.from({ length: 10 }, () => selectSpiritJourney({
      ...input,
      date,
      recentIds: [],
    }).prayer);
    expect(new Set(firstDay).size).toBe(1);
    const seen: string[] = [];
    for (let day = 1; day <= 7; day += 1) {
      const picked = selectSpiritJourney({
        ...input,
        date: `2026-10-${String(day).padStart(2, '0')}`,
        recentIds: seen,
      }).prayer;
      expect(picked).toBeTruthy();
      expect(seen).not.toContain(picked);
      expect(picked).not.toBe(outsider.id);
      seen.push(picked!);
    }
    expect(new Set(seen).size).toBe(7);
    expect(selectSpiritJourney({
      ...input,
      items: [prayers[0]!],
      date: '2026-10-03',
      recentIds: [prayers[0]!.id],
    }).prayer).toBe(prayers[0]!.id);
  });

  it('keeps a real week band and treats 0-41 as general', () => {
    const wide = item({ id: 'wide', type: 'dua', weekStart: 0, weekEnd: 41, priority: 9 });
    const general = item({ id: 'general', type: 'dua' });
    const week = item({ id: 'week', type: 'dua', weekStart: 18, weekEnd: 20 });
    const open = ['2026-10-05', '2026-10-06'].map((day) => selectSpiritJourney({
      items: [wide, general],
      userId: user,
      date: day,
      week: 18,
      themeSlug: null,
      recentIds: [],
    }).prayer);
    expect(new Set(open)).toEqual(new Set(['wide', 'general']));
    expect(selectSpiritJourney({
      items: [wide, general, week],
      userId: user,
      date,
      week: 18,
      themeSlug: null,
      recentIds: [],
    }).prayer).toBe('week');
    expect(selectSpiritJourney({
      items: [item({ id: 'featured', type: 'dua', priority: 9 }), item({ id: 'other', type: 'dua' })],
      userId: user,
      date,
      week: 18,
      themeSlug: null,
      recentIds: ['featured'],
    }).prayer).toBe('other');
  });

  it('keeps only a short list of content ids to exclude', () => {
    expect(spiritRefreshExclude('not-an-id,11111111-1111-4111-8111-111111111111', null)).toEqual([
      '11111111-1111-4111-8111-111111111111',
    ]);
    expect(spiritRefreshExclude(undefined, '22222222-2222-4222-8222-222222222222')).toEqual([
      '22222222-2222-4222-8222-222222222222',
    ]);
  });

  it('shows the home card in the third trimester', () => {
    expect(approachingBirth(1)).toBe(false);
    expect(approachingBirth(2)).toBe(false);
    expect(approachingBirth(3)).toBe(true);
    expect(approachingBirth(null)).toBe(false);
  });

  it('still requires a meal source and ayah identity for a verse', () => {
    expect(
      spiritContentGaps({
        type: 'ayet',
        title: 'Sure',
        body: 'Meal',
        summary: '',
        arabicText: 'بِسْمِ',
        mealSource: '',
        surahName: '',
        surahNumber: null,
        ayahNumber: null,
        sources: [{ title: 'Kur\'an', reference: '1/1', url: '' }],
      }).join(' '),
    ).toMatch(/Meal kaynağı/);
  });
});
