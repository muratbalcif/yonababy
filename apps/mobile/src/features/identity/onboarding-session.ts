import { formatIsoDate, type CalendarDate, type ContentPreferences, type PregnancyDateKind } from '@yonababy/shared';
import {
  fetchPreferences,
  fetchPregnancy,
  saveContentPreferences,
  savePregnancy,
  AuthRequestError,
} from './auth-api';
import { cacheOnboarding, clearCachedOnboarding, readCachedOnboarding } from './pregnancy-store';
import { defaultContentPreferences } from './pregnancy-draft';
import type { OnboardingCache } from './pregnancy-draft';

export type OnboardingView = {
  onboarded: boolean;
  pregnancy: OnboardingCache['profile'] | null;
  preferences: ContentPreferences;
};

export async function loadOnboarding(token: string, userId: string, role: string): Promise<OnboardingView> {
  try {
    const profile = await fetchPregnancy(token);
    const preferences = await fetchPreferences(token);
    if (profile) {
      await cacheOnboarding(userId, { profile, preferences });
    } else {
      await clearCachedOnboarding(userId);
    }
    return {
      onboarded: role !== 'guest' || profile !== null,
      pregnancy: profile,
      preferences,
    };
  } catch (error) {
    if (!(error instanceof AuthRequestError) || error.status !== null) {
      throw error;
    }
    const cached = await readCachedOnboarding(userId);
    if (cached) {
      return { onboarded: true, pregnancy: cached.profile, preferences: cached.preferences };
    }
    return {
      onboarded: role !== 'guest',
      pregnancy: null,
      preferences: defaultContentPreferences,
    };
  }
}

export async function storeOnboarding(
  token: string,
  userId: string,
  input: { kind: PregnancyDateKind; date: CalendarDate; preferences: ContentPreferences },
): Promise<OnboardingView> {
  const profile = await savePregnancy(token, {
    kind: input.kind,
    date: formatIsoDate(input.date),
  });
  const preferences = await saveContentPreferences(token, input.preferences);
  await cacheOnboarding(userId, { profile, preferences });
  return { onboarded: true, pregnancy: profile, preferences };
}
