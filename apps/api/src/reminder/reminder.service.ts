import { randomUUID } from 'node:crypto';
import { Injectable } from '@nestjs/common';
import { prepareReminder, REMINDER_LIST_MAX, type ReminderPlan } from '@yonababy/shared';
import { ApiError } from '../common/api-error.js';
import type { ReminderDb, ReminderRow } from './reminder.db.js';

export type ReminderView = ReminderPlan & {
  id: string;
  createdAt: string;
  updatedAt: string;
};

export type ReminderWrite = {
  title?: string | null;
  description?: string | null;
  type?: string | null;
  time?: string | null;
  recurrenceType?: string | null;
  recurrenceDays?: number[] | null;
  onceDate?: string | null;
  startDate?: string | null;
  endDate?: string | null;
  isEnabled?: boolean | null;
  localNow?: string | null;
};

@Injectable()
export class ReminderService {
  constructor(private readonly db: ReminderDb) {}

  async list(userId: string) {
    const rows = await this.db.list(userId);
    return { items: rows.slice(0, REMINDER_LIST_MAX).map(toView) };
  }

  async read(userId: string, id: string) {
    return toView(await this.owned(userId, id));
  }

  async create(userId: string, input: ReminderWrite, now = new Date()) {
    if ((await this.db.count(userId)) >= REMINDER_LIST_MAX) {
      throw new ApiError(400, 'reminder_limit', 'En fazla 30 hatırlatma kaydedilebilir.');
    }
    const prepared = this.prepare(input);
    const stamp = now.toISOString();
    const row = await this.db.insert({
      id: randomUUID(),
      userId,
      ...prepared,
      createdAt: stamp,
      updatedAt: stamp,
    });
    return toView(row);
  }

  async update(userId: string, id: string, input: ReminderWrite, now = new Date()) {
    const existing = await this.owned(userId, id);
    const prepared = this.prepare({
      title: input.title === undefined ? existing.title : input.title,
      description: input.description === undefined ? existing.description : input.description,
      type: input.type === undefined ? existing.type : input.type,
      time: input.time === undefined ? existing.time : input.time,
      recurrenceType: input.recurrenceType === undefined ? existing.recurrenceType : input.recurrenceType,
      recurrenceDays: input.recurrenceDays === undefined ? existing.recurrenceDays : input.recurrenceDays,
      onceDate: input.onceDate === undefined ? existing.onceDate : input.onceDate,
      startDate: input.startDate === undefined ? existing.startDate : input.startDate,
      endDate: input.endDate === undefined ? existing.endDate : input.endDate,
      isEnabled: input.isEnabled === undefined ? existing.isEnabled : input.isEnabled,
      localNow: input.localNow,
    });
    const row = await this.db.update(userId, id, { ...prepared, updatedAt: now.toISOString() });
    if (!row) {
      throw new ApiError(404, 'reminder_not_found', 'Hatırlatma bulunamadı.');
    }
    return toView(row);
  }

  async remove(userId: string, id: string) {
    if (!(await this.db.remove(userId, id))) {
      throw new ApiError(404, 'reminder_not_found', 'Hatırlatma bulunamadı.');
    }
  }

  private async owned(userId: string, id: string) {
    const row = await this.db.findOwned(userId, id);
    if (!row) {
      throw new ApiError(404, 'reminder_not_found', 'Hatırlatma bulunamadı.');
    }
    return row;
  }

  private prepare(input: ReminderWrite) {
    const result = prepareReminder(input);
    if (!result.ok) {
      throw new ApiError(400, result.code, result.message);
    }
    return result.value;
  }
}

function toView(row: ReminderRow): ReminderView {
  return {
    id: row.id,
    title: row.title,
    description: row.description,
    type: row.type,
    time: row.time,
    recurrenceType: row.recurrenceType,
    recurrenceDays: row.recurrenceDays,
    onceDate: row.onceDate,
    startDate: row.startDate,
    endDate: row.endDate,
    isEnabled: row.isEnabled,
    createdAt: row.createdAt,
    updatedAt: row.updatedAt,
  };
}
