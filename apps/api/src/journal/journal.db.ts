import type { JournalEntryType, JournalMood } from '@yonababy/shared';

export type JournalRow = {
  id: string;
  userId: string;
  title: string | null;
  body: string;
  entryDate: string;
  pregnancyWeek: number | null;
  pregnancyDay: number | null;
  mood: JournalMood | null;
  entryType: JournalEntryType;
  createdAt: string;
  updatedAt: string;
};

export type JournalListQuery = {
  from?: string;
  to?: string;
  entryType?: JournalEntryType;
  week?: number;
  page: number;
  limit: number;
};

export type JournalInsert = {
  id: string;
  userId: string;
  title: string | null;
  body: string;
  entryDate: string;
  pregnancyWeek: number | null;
  pregnancyDay: number | null;
  mood: JournalMood | null;
  entryType: JournalEntryType;
  createdAt: string;
};

export type JournalPatch = {
  title: string | null;
  body: string;
  entryDate: string;
  pregnancyWeek: number | null;
  pregnancyDay: number | null;
  mood: JournalMood | null;
  entryType: JournalEntryType;
  updatedAt: string;
};

export interface JournalDb {
  activeStartDate(userId: string): Promise<string | null>;
  list(userId: string, query: JournalListQuery): Promise<{ rows: JournalRow[]; hasMore: boolean }>;
  findOwned(userId: string, id: string): Promise<JournalRow | null>;
  findBabyNote(userId: string, entryDate: string): Promise<JournalRow | null>;
  insert(input: JournalInsert): Promise<JournalRow>;
  update(userId: string, id: string, patch: JournalPatch): Promise<JournalRow | null>;
  remove(userId: string, id: string): Promise<boolean>;
}
