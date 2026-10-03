export const COUPLE_READERS = Symbol('COUPLE_READERS');

export type CoupleAccount = {
  email: string | null;
  status: string;
  displayName: string | null;
};

export type CouplePregnancyView = {
  id: string;
  week: number | null;
  day: number | null;
  dueDate: string;
};

export type CoupleDailyView = {
  date: string;
  title: string;
  summary: string;
  body: string;
};

export type CoupleJournalView = {
  id: string;
  displayTitle: string;
  body: string;
  entryDate: string;
  pregnancyWeek: number | null;
};

export interface CoupleReaders {
  account(userId: string): Promise<CoupleAccount | null>;
  activePregnancy(userId: string): Promise<CouplePregnancyView | null>;
  daily(userId: string): Promise<CoupleDailyView | null>;
  journal(userId: string): Promise<CoupleJournalView[]>;
}
