import {
  addCalendarDays,
  gestationalTrimester,
  istanbulToday,
  onboardingRequestsNotificationPermission,
  pregnancyProfileFromDates,
  pregnancyTimeline,
} from '@yonababy/shared';

describe('pregnancy timeline', () => {
  const today = { year: 2026, month: 10, day: 3 };

  it('counts completed weeks from the last period', () => {
    const result = pregnancyTimeline(
      { kind: 'lastPeriod', date: addCalendarDays(today, -10) },
      today,
    );
    expect(result.ok).toBe(true);
    if (result.ok) {
      expect(result.timeline.week).toBe(1);
      expect(result.timeline.day).toBe(3);
      expect(result.timeline.dueDate).toEqual(addCalendarDays(result.timeline.startDate, 280));
    }
  });

  it('derives the last period from a due date', () => {
    const due = addCalendarDays(today, 270);
    const result = pregnancyTimeline({ kind: 'due', date: due }, today);
    expect(result.ok).toBe(true);
    if (result.ok) {
      expect(result.timeline.totalDays).toBe(10);
      expect(result.timeline.week).toBe(1);
      expect(result.timeline.day).toBe(3);
    }
  });

  it('lands on week 0 day 0 and week 41 day 6 at the edges', () => {
    const start = pregnancyTimeline({ kind: 'lastPeriod', date: today }, today);
    const end = pregnancyTimeline(
      { kind: 'lastPeriod', date: addCalendarDays(today, -293) },
      today,
    );
    expect(start.ok && start.timeline.week === 0 && start.timeline.day === 0).toBe(true);
    expect(end.ok && end.timeline.week === 41 && end.timeline.day === 6).toBe(true);
  });

  it('changes the week when the seventh day completes', () => {
    const daySix = pregnancyTimeline(
      { kind: 'lastPeriod', date: addCalendarDays(today, -6) },
      today,
    );
    const daySeven = pregnancyTimeline(
      { kind: 'lastPeriod', date: addCalendarDays(today, -7) },
      today,
    );
    expect(daySix.ok && daySix.timeline).toMatchObject({ week: 0, day: 6 });
    expect(daySeven.ok && daySeven.timeline).toMatchObject({ week: 1, day: 0 });
  });

  it('rejects a future last period and a date past 41 weeks and 6 days', () => {
    expect(pregnancyTimeline({ kind: 'lastPeriod', date: addCalendarDays(today, 1) }, today)).toEqual({
      ok: false,
      error: 'notStarted',
    });
    expect(
      pregnancyTimeline({ kind: 'lastPeriod', date: addCalendarDays(today, -294) }, today),
    ).toEqual({ ok: false, error: 'outOfRange' });
    expect(pregnancyTimeline({ kind: 'lastPeriod', date: { year: 2026, month: 2, day: 31 } }, today)).toEqual({
      ok: false,
      error: 'invalid',
    });
  });

  it('keeps 29 February when adding gestation days', () => {
    const result = pregnancyTimeline(
      { kind: 'lastPeriod', date: { year: 2024, month: 2, day: 29 } },
      { year: 2024, month: 3, day: 10 },
    );
    expect(result.ok).toBe(true);
    if (result.ok) {
      expect(result.timeline.totalDays).toBe(10);
      expect(result.timeline.dueDate).toEqual({ year: 2024, month: 12, day: 5 });
    }
  });

  it('groups weeks into trimesters and counts days until the due date', () => {
    expect(gestationalTrimester(0)).toBe(1);
    expect(gestationalTrimester(13)).toBe(1);
    expect(gestationalTrimester(14)).toBe(2);
    expect(gestationalTrimester(27)).toBe(2);
    expect(gestationalTrimester(28)).toBe(3);
    expect(gestationalTrimester(41)).toBe(3);
    const profile = pregnancyProfileFromDates(
      addCalendarDays(today, -10),
      addCalendarDays(today, 270),
      today,
    );
    expect(profile).toMatchObject({ week: 1, day: 3, totalDays: 10, daysRemaining: 270, trimester: 1 });
  });

  it('uses the Istanbul calendar day', () => {
    expect(istanbulToday(new Date('2026-10-02T21:30:00.000Z'))).toEqual({
      year: 2026,
      month: 10,
      day: 3,
    });
  });

  it('does not ask for notification permission during onboarding', () => {
    expect(onboardingRequestsNotificationPermission).toBe(false);
  });
});
