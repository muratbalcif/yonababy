import { utcDate } from '../content/daily.service.js';
import type { PrismaService } from '../prisma/prisma.service.js';
import type { ReminderDb, ReminderPatch, ReminderRow } from './reminder.db.js';
import type { ReminderRecurrence, ReminderType } from '@yonababy/shared';

export class PrismaReminderDb implements ReminderDb {
  constructor(private readonly prisma: PrismaService) {}

  async list(userId: string): Promise<ReminderRow[]> {
    const rows = await this.prisma.reminder.findMany({
      where: { userId },
      orderBy: [{ isEnabled: 'desc' }, { onceDate: 'asc' }, { time: 'asc' }, { id: 'asc' }],
    });
    return rows.map(toRow);
  }

  async count(userId: string): Promise<number> {
    return this.prisma.reminder.count({ where: { userId } });
  }

  async findOwned(userId: string, id: string): Promise<ReminderRow | null> {
    const row = await this.prisma.reminder.findFirst({ where: { id, userId } });
    return row ? toRow(row) : null;
  }

  async insert(row: ReminderRow): Promise<ReminderRow> {
    const saved = await this.prisma.reminder.create({ data: toData(row) });
    return toRow(saved);
  }

  async update(userId: string, id: string, patch: ReminderPatch): Promise<ReminderRow | null> {
    const existing = await this.prisma.reminder.findFirst({ where: { id, userId }, select: { id: true } });
    if (!existing) {
      return null;
    }
    const data = toData({ ...patch, id, userId, createdAt: patch.updatedAt });
    const saved = await this.prisma.reminder.update({
      where: { id },
      data: {
        title: data.title,
        description: data.description,
        type: data.type,
        time: data.time,
        recurrenceType: data.recurrenceType,
        recurrenceDays: data.recurrenceDays,
        onceDate: data.onceDate,
        startDate: data.startDate,
        endDate: data.endDate,
        isEnabled: data.isEnabled,
        updatedAt: new Date(patch.updatedAt),
      },
    });
    return toRow(saved);
  }

  async remove(userId: string, id: string): Promise<boolean> {
    const existing = await this.prisma.reminder.findFirst({ where: { id, userId }, select: { id: true } });
    if (!existing) {
      return false;
    }
    await this.prisma.reminder.delete({ where: { id } });
    return true;
  }
}

function toData(row: ReminderRow | (ReminderPatch & { id: string; userId: string; createdAt: string })) {
  return {
    id: row.id,
    userId: row.userId,
    title: row.title,
    description: row.description,
    type: row.type,
    time: row.time,
    recurrenceType: row.recurrenceType,
    recurrenceDays: row.recurrenceDays,
    onceDate: row.onceDate ? utcDate(row.onceDate) : null,
    startDate: row.startDate ? utcDate(row.startDate) : null,
    endDate: row.endDate ? utcDate(row.endDate) : null,
    isEnabled: row.isEnabled,
    createdAt: new Date(row.createdAt),
    updatedAt: new Date(row.updatedAt),
  };
}

type Stored = {
  id: string;
  userId: string;
  title: string;
  description: string | null;
  type: string;
  time: string;
  recurrenceType: string;
  recurrenceDays: number[];
  onceDate: Date | null;
  startDate: Date | null;
  endDate: Date | null;
  isEnabled: boolean;
  createdAt: Date;
  updatedAt: Date;
};

function toRow(row: Stored): ReminderRow {
  return {
    id: row.id,
    userId: row.userId,
    title: row.title,
    description: row.description,
    type: row.type as ReminderType,
    time: row.time,
    recurrenceType: row.recurrenceType as ReminderRecurrence,
    recurrenceDays: row.recurrenceDays,
    onceDate: row.onceDate ? row.onceDate.toISOString().slice(0, 10) : null,
    startDate: row.startDate ? row.startDate.toISOString().slice(0, 10) : null,
    endDate: row.endDate ? row.endDate.toISOString().slice(0, 10) : null,
    isEnabled: row.isEnabled,
    createdAt: row.createdAt.toISOString(),
    updatedAt: row.updatedAt.toISOString(),
  };
}
