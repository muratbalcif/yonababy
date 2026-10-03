import { Injectable } from '@nestjs/common';
import { istanbulToday, journalDisplayTitle, parseIsoDate, pregnancyProfileFromDates } from '@yonababy/shared';
import { DailyService } from '../content/daily.service.js';
import { PrismaService } from '../prisma/prisma.service.js';
import type { CoupleReaders } from './couple.readers.js';

function day(value: Date): string {
  return value.toISOString().slice(0, 10);
}

@Injectable()
export class PrismaCoupleReaders implements CoupleReaders {
  constructor(
    private readonly prisma: PrismaService,
    private readonly dailyService: DailyService,
  ) {}

  async account(userId: string) {
    const user = await this.prisma.user.findUnique({
      where: { id: userId },
      select: { email: true, status: true, displayName: true },
    });
    return user;
  }

  async activePregnancy(userId: string) {
    const row = await this.prisma.pregnancy.findFirst({ where: { userId, status: 'active' } });
    if (!row) {
      return null;
    }
    const start = parseIsoDate(day(row.startDate));
    const due = parseIsoDate(day(row.dueDate));
    if (!start || !due) {
      return null;
    }
    const profile = pregnancyProfileFromDates(start, due, istanbulToday(new Date()));
    return { id: row.id, week: profile.week, day: profile.day, dueDate: profile.dueDate };
  }

  async daily(userId: string) {
    const today = await this.dailyService.today(userId);
    if (!today.item) {
      return null;
    }
    return {
      date: today.date,
      title: today.item.title,
      summary: today.item.summary,
      body: today.item.body,
    };
  }

  async journal(userId: string) {
    const rows = await this.prisma.journalEntry.findMany({
      where: { userId },
      orderBy: [{ entryDate: 'desc' }, { createdAt: 'desc' }],
      take: 20,
    });
    return rows.map((row) => ({
      id: row.id,
      displayTitle: journalDisplayTitle(row.title, row.body, day(row.entryDate)),
      body: row.body,
      entryDate: day(row.entryDate),
      pregnancyWeek: row.pregnancyWeek,
    }));
  }
}
