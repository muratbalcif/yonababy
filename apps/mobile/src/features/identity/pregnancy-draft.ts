import {
  defaultContentPreferences,
  isContentPreferences,
  type ContentPreferences,
  type PregnancyProfile,
} from '@yonababy/shared';

export type OnboardingCache = {
  profile: PregnancyProfile;
  preferences: ContentPreferences;
};

export function parseOnboardingCache(raw: string | null): OnboardingCache | null {
  if (!raw) {
    return null;
  }
  try {
    const value = JSON.parse(raw) as Partial<OnboardingCache>;
    if (!value.profile || !value.preferences || !isContentPreferences(value.preferences)) {
      return null;
    }
    if (value.profile.status !== 'active' || !isIso(value.profile.startDate) || !isIso(value.profile.dueDate)) {
      return null;
    }
    return {
      profile: {
        startDate: value.profile.startDate,
        dueDate: value.profile.dueDate,
        week: numberOrNull(value.profile.week),
        day: numberOrNull(value.profile.day),
        totalDays: numberOrNull(value.profile.totalDays),
        daysRemaining: numberOrNull(value.profile.daysRemaining),
        trimester: value.profile.trimester === 1 || value.profile.trimester === 2 || value.profile.trimester === 3 ? value.profile.trimester : null,
        status: 'active',
        birthDate: null,
        message: typeof value.profile.message === 'string' ? value.profile.message : null,
        babyName: typeof value.profile.babyName === 'string' ? value.profile.babyName : null,
      },
      preferences: value.preferences,
    };
  } catch {
    return null;
  }
}

export { defaultContentPreferences };

function isIso(value: unknown): value is string {
  return typeof value === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(value);
}

function numberOrNull(value: unknown): number | null {
  return typeof value === 'number' && Number.isInteger(value) ? value : null;
}
