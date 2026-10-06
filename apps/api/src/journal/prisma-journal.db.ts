import { utcDate } from '../content/daily.service.js';
import type { PrismaService } from '../prisma/prisma.service.js';
import type { JournalDb, JournalInsert, JournalListQuery, JournalPatch, JournalRow } from './journal.db.js';
import type { JournalEntryType, JournalMood } from '@yonababy/shared';

export class PrismaJournalDb implements JournalDb {
  constructor(private readonly prisma: PrismaService) {}

  async activeStartDate(userId: string): Promise<string | null> {
    const pregnancy = await this.prisma.pregnancy.findFirst({
      where: { userId, status: 'active' },
      select: { startDate: true },
    });
    return pregnancy ? isoDay(pregnancy.startDate) : null;
  }

  async list(userId: string, query: JournalListQuery): Promise<{ rows: JournalRow[]; hasMore: boolean }> {
    const rows = await this.prisma.journalEntry.findMany({
      where: {
        userId,
        entryType: query.entryType,
        pregnancyWeek: query.week,
        entryDate: query.from || query.to
          ? {
              gte: query.from ? utcDate(query.from) : undefined,
              lte: query.to ? utcDate(query.to) : undefined,
            }
          : undefined,
      },
      orderBy: [{ entryDate: 'desc' }, { createdAt: 'desc' }, { id: 'desc' }],
      skip: (query.page - 1) * query.limit,
      take: query.limit + 1,
    });
    return {
      rows: rows.slice(0, query.limit).map(toRow),
      hasMore: rows.length > query.limit,
    };
  }

  async findOwned(userId: string, id: string): Promise<JournalRow | null> {
    const row = await this.prisma.journalEntry.findFirst({ where: { id, userId } });
    return row ? toRow(row) : null;
  }

  async findBabyNote(userId: string, entryDate: string): Promise<JournalRow | null> {
    const row = await this.prisma.journalEntry.findFirst({
      where: { userId, entryDate: utcDate(entryDate), entryType: 'letter', title: 'Bebeğime Not' },
      orderBy: { createdAt: 'desc' },
    });
    return row ? toRow(row) : null;
  }

  async insert(input: JournalInsert): Promise<JournalRow> {
    const row = await this.prisma.journalEntry.create({
      data: {
        id: input.id,
        userId: input.userId,
        title: input.title,
        body: input.body,
        entryDate: utcDate(input.entryDate),
        pregnancyWeek: input.pregnancyWeek,
        pregnancyDay: input.pregnancyDay,
        mood: input.mood,
        entryType: input.entryType,
        createdAt: new Date(input.createdAt),
        updatedAt: new Date(input.createdAt),
      },
    });
    return toRow(row);
  }

  async update(userId: string, id: string, patch: JournalPatch): Promise<JournalRow | null> {
    const existing = await this.prisma.journalEntry.findFirst({ where: { id, userId }, select: { id: true } });
    if (!existing) {
      return null;
    }
    const row = await this.prisma.journalEntry.update({
      where: { id },
      data: {
        title: patch.title,
        body: patch.body,
        entryDate: utcDate(patch.entryDate),
        pregnancyWeek: patch.pregnancyWeek,
        pregnancyDay: patch.pregnancyDay,
        mood: patch.mood,
        entryType: patch.entryType,
        updatedAt: new Date(patch.updatedAt),
      },
    });
    return toRow(row);
  }

  async remove(userId: string, id: string): Promise<boolean> {
    const existing = await this.prisma.journalEntry.findFirst({ where: { id, userId }, select: { id: true } });
    if (!existing) {
      return false;
    }
    await this.prisma.journalEntry.delete({ where: { id } });
    return true;
  }
}

type StoredEntry = {
  id: string;
  userId: string;
  title: string | null;
  body: string;
  entryDate: Date;
  pregnancyWeek: number | null;
  pregnancyDay: number | null;
  mood: string | null;
  entryType: string;
  createdAt: Date;
  updatedAt: Date;
};

function toRow(row: StoredEntry): JournalRow {
  return {
    id: row.id,
    userId: row.userId,
    title: row.title,
    body: row.body,
    entryDate: isoDay(row.entryDate),
    pregnancyWeek: row.pregnancyWeek,
    pregnancyDay: row.pregnancyDay,
    mood: row.mood as JournalMood | null,
    entryType: row.entryType as JournalEntryType,
    createdAt: row.createdAt.toISOString(),
    updatedAt: row.updatedAt.toISOString(),
  };
}

function isoDay(value: Date): string {
  return value.toISOString().slice(0, 10);
}
