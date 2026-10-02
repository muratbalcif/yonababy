import { describe, expect, it } from 'vitest';
import { daysInMonth, formatChosenDate, isAfterDate, mondayOffset } from './date-format';

describe('date format', () => {
  it('writes the day, Turkish month, and year', () => {
    expect(formatChosenDate({ year: 2026, month: 3, day: 12 })).toBe('12 Mart 2026');
  });

  it('counts February in a leap year and starts Monday', () => {
    expect(daysInMonth(2028, 2)).toBe(29);
    expect(mondayOffset(2026, 3)).toBe(6);
  });

  it('treats the next day as after the limit and the same day as allowed', () => {
    const today = { year: 2026, month: 10, day: 2 };
    expect(isAfterDate({ year: 2026, month: 10, day: 3 }, today)).toBe(true);
    expect(isAfterDate(today, today)).toBe(false);
  });
});
