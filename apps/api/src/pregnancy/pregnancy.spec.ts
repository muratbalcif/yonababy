import {
  addCalendarDays,
  istanbulToday,
  onboardingRequestsNotificationPermission,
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
