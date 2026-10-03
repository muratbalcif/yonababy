import type { ReminderPlan } from '@yonababy/shared';

export type ReminderRow = ReminderPlan & {
  id: string;
  userId: string;
  createdAt: string;
  updatedAt: string;
};

export type ReminderPatch = ReminderPlan & { updatedAt: string };

export interface ReminderDb {
  list(userId: string): Promise<ReminderRow[]>;
  count(userId: string): Promise<number>;
  findOwned(userId: string, id: string): Promise<ReminderRow | null>;
  insert(row: ReminderRow): Promise<ReminderRow>;
  update(userId: string, id: string, patch: ReminderPatch): Promise<ReminderRow | null>;
  remove(userId: string, id: string): Promise<boolean>;
}
