import type { ContentPreferences, PregnancyProfile, WeekDevelopment } from '@yonababy/shared';

export const PREGNANCY_STORE = Symbol('PREGNANCY_STORE');

export type StoredPregnancy = {
  userId: string;
  startDate: string;
  dueDate: string;
};

export interface PregnancyStore {
  findActive(userId: string): Promise<StoredPregnancy | null>;
  saveActive(row: StoredPregnancy): Promise<void>;
  readPreferences(userId: string): Promise<ContentPreferences | null>;
  savePreferences(userId: string, preferences: ContentPreferences): Promise<void>;
  findPublishedWeek(week: number): Promise<WeekDevelopment | null>;
}

export type OnboardingRecord = {
  profile: PregnancyProfile | null;
  preferences: ContentPreferences;
};
