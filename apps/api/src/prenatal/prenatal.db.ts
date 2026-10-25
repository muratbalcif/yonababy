import type { PrenatalAttachment, PrenatalDefinition, PrenatalPregnancy, PrenatalUserRow } from './prenatal.model.js';

export type PrenatalReminderRow = {
  id: string;
  userId: string;
  reminderAt: string;
};

export interface PrenatalDb {
  definitions(): Promise<PrenatalDefinition[]>;
  rows(userId: string): Promise<PrenatalUserRow[]>;
  pregnancy(userId: string): Promise<PrenatalPregnancy | null>;
  save(row: PrenatalUserRow): Promise<void>;
  removeCustom(userId: string, id: string): Promise<boolean>;
  addAttachment(row: PrenatalAttachment): Promise<void>;
  findAttachment(userId: string, id: string): Promise<(PrenatalAttachment & { userId: string }) | null>;
  removeAttachment(userId: string, id: string): Promise<boolean>;
  dueReminders(now: Date): Promise<PrenatalReminderRow[]>;
  markReminderSent(id: string, sentAt: Date): Promise<void>;
}
