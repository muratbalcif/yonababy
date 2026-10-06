import type { ContentPreferences, StoredWeekSize, WeekDevelopment } from '@yonababy/shared';

export const PREGNANCY_STORE = Symbol('PREGNANCY_STORE');

export class ActivePregnancyConflict extends Error {
  constructor() {
    super('Aktif gebelik zaten var.');
  }
}

export type StoredPregnancy = {
  id: string;
  userId: string;
  startDate: string;
  dueDate: string;
  status: 'active' | 'closed';
  closedAt: string | null;
  babyName: string | null;
};

export type PregnancyAuditWrite = {
  actorId: string;
  action: string;
  targetId: string;
  note: string;
};

export interface PregnancyStore {
  findActive(userId: string): Promise<StoredPregnancy | null>;
  createActive(row: Pick<StoredPregnancy, 'userId' | 'startDate' | 'dueDate'>): Promise<StoredPregnancy>;
  updateActiveDates(
    id: string,
    userId: string,
    dates: Pick<StoredPregnancy, 'startDate' | 'dueDate'>,
    audit: PregnancyAuditWrite,
  ): Promise<void>;
  closeActive(id: string, userId: string, audit: PregnancyAuditWrite): Promise<boolean>;
  updateBabyName(id: string, userId: string, babyName: string | null): Promise<boolean>;
  readPreferences(userId: string): Promise<ContentPreferences | null>;
  savePreferences(userId: string, preferences: ContentPreferences): Promise<void>;
  hasActiveSpiritTheme(slug: string): Promise<boolean>;
  findPublishedWeek(week: number): Promise<WeekDevelopment | null>;
  findPublishedWeekSize(week: number): Promise<StoredWeekSize | null>;
}
