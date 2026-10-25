import { journalDisplayTitle, prepareJournalWrite, prepareReminder } from '@yonababy/shared';
import { ApiError } from '../common/api-error.js';
import type { CoupleDb, CoupleMemoryRow, CoupleReminderRow } from './couple.db.js';

type MemoryInput = { title?: string | null; body?: string | null; entryDate?: string | null };

export class CoupleRecords {
  constructor(private readonly db: CoupleDb) {}

  async views(sharingId: string) {
    return {
      memories: (await this.db.listMemories(sharingId)).map(toMemory),
      reminders: (await this.db.listReminders(sharingId)).map(toReminder),
    };
  }

  async addMemory(sharingId: string, userId: string, input: MemoryInput, now = new Date()) {
    const prepared = prepareJournalWrite({ ...input, today: isoDay(now), entryType: 'moment' });
    if (!prepared.ok) {
      throw new ApiError(400, prepared.code, prepared.message);
    }
    return toMemory(await this.db.insertMemory({
      id: crypto.randomUUID(),
      sharingId,
      createdByUserId: userId,
      title: prepared.value.title,
      body: prepared.value.body,
      memoryDate: prepared.value.entryDate,
    }));
  }

  async changeMemory(sharingId: string, userId: string, id: string, input: MemoryInput) {
    const existing = await this.ownedMemory(sharingId, id, userId);
    const prepared = prepareJournalWrite({
      title: input.title === undefined ? existing.title : input.title,
      body: input.body === undefined ? existing.body : input.body,
      entryDate: input.entryDate === undefined ? existing.memoryDate : input.entryDate,
      today: isoDay(new Date()),
      entryType: 'moment',
    });
    if (!prepared.ok) {
      throw new ApiError(400, prepared.code, prepared.message);
    }
    return toMemory(await this.db.updateMemory(id, {
      title: prepared.value.title,
      body: prepared.value.body,
      memoryDate: prepared.value.entryDate,
    }));
  }

  async removeMemory(sharingId: string, userId: string, id: string) {
    await this.ownedMemory(sharingId, id, userId);
    await this.db.deleteMemory(id);
  }

  async addReminder(sharingId: string, userId: string, input: Parameters<typeof prepareReminder>[0]) {
    const prepared = prepareReminder(input);
    if (!prepared.ok) {
      throw new ApiError(400, prepared.code, prepared.message);
    }
    return toReminder(await this.db.insertReminder({
      id: crypto.randomUUID(),
      sharingId,
      createdByUserId: userId,
      title: prepared.value.title,
      description: prepared.value.description,
      time: prepared.value.time,
      recurrenceType: prepared.value.recurrenceType,
      recurrenceDays: prepared.value.recurrenceDays,
      onceDate: prepared.value.onceDate,
      isEnabled: prepared.value.isEnabled,
    }));
  }

  async changeReminder(sharingId: string, userId: string, id: string, input: Parameters<typeof prepareReminder>[0]) {
    const existing = await this.ownedReminder(sharingId, id, userId);
    const prepared = prepareReminder({
      title: input.title === undefined ? existing.title : input.title,
      description: input.description === undefined ? existing.description : input.description,
      time: input.time === undefined ? existing.time : input.time,
      recurrenceType: input.recurrenceType === undefined ? existing.recurrenceType : input.recurrenceType,
      recurrenceDays: input.recurrenceDays === undefined ? existing.recurrenceDays : input.recurrenceDays,
      onceDate: input.onceDate === undefined ? existing.onceDate : input.onceDate,
      isEnabled: input.isEnabled === undefined ? existing.isEnabled : input.isEnabled,
      localNow: input.localNow,
      type: 'custom',
    });
    if (!prepared.ok) {
      throw new ApiError(400, prepared.code, prepared.message);
    }
    return toReminder(await this.db.updateReminder(id, {
      title: prepared.value.title,
      description: prepared.value.description,
      time: prepared.value.time,
      recurrenceType: prepared.value.recurrenceType,
      recurrenceDays: prepared.value.recurrenceDays,
      onceDate: prepared.value.onceDate,
      isEnabled: prepared.value.isEnabled,
    }));
  }

  async removeReminder(sharingId: string, userId: string, id: string) {
    await this.ownedReminder(sharingId, id, userId);
    await this.db.deleteReminder(id);
  }

  private async ownedMemory(sharingId: string, id: string, userId: string) {
    const row = await this.db.findMemory(id);
    if (!row || row.sharingId !== sharingId || row.createdByUserId !== userId) {
      throw new ApiError(404, 'couple_not_found', 'Anı bulunamadı.');
    }
    return row;
  }

  private async ownedReminder(sharingId: string, id: string, userId: string) {
    const row = await this.db.findReminder(id);
    if (!row || row.sharingId !== sharingId || row.createdByUserId !== userId) {
      throw new ApiError(404, 'couple_not_found', 'Hatırlatma bulunamadı.');
    }
    return row;
  }
}

function isoDay(now: Date): string {
  return now.toISOString().slice(0, 10);
}

function toMemory(row: CoupleMemoryRow) {
  return {
    id: row.id,
    title: row.title,
    displayTitle: journalDisplayTitle(row.title, row.body, row.memoryDate),
    body: row.body,
    memoryDate: row.memoryDate,
    createdByUserId: row.createdByUserId,
  };
}

function toReminder(row: CoupleReminderRow) {
  return {
    id: row.id,
    title: row.title,
    description: row.description,
    time: row.time,
    recurrenceType: row.recurrenceType,
    recurrenceDays: row.recurrenceDays,
    onceDate: row.onceDate,
    isEnabled: row.isEnabled,
    createdByUserId: row.createdByUserId,
  };
}
