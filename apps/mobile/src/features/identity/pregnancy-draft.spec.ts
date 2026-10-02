import { describe, expect, it } from 'vitest';
import { homePregnancyCopy } from '@yonababy/shared';
import { parseOnboardingCache } from './pregnancy-draft';

describe('onboarding cache', () => {
  it('shows the calculated week on the home copy', () => {
    expect(homePregnancyCopy(null).title).toBe('Tarihini eklediğinde');
    expect(
      homePregnancyCopy({
        week: 1,
        day: 3,
        dueDate: '2027-07-10',
        message: null,
      }).title,
    ).toBe('1. hafta, 3. gün');
  });

  it('keeps a saved profile and rejects a partial cache', () => {
    const raw = JSON.stringify({
      profile: {
        startDate: '2026-09-23',
        dueDate: '2027-06-30',
        week: 1,
        day: 3,
        status: 'active',
        message: null,
      },
      preferences: { growth: true, spirit: false, care: true, journal: false },
    });
    expect(parseOnboardingCache(raw)?.preferences.spirit).toBe(false);
    expect(parseOnboardingCache('{"profile":{}}')).toBeNull();
  });
});
