import { Injectable } from '@nestjs/common';
import {
  DAILY_USER_CATEGORIES,
  addCalendarDays,
  formatIsoDate,
  isDailyCategory,
  istanbulToday,
  parseIsoDate,
  SPIRIT_TYPES,
  listDailyReadings,
  selectDailyContent,
  selectDailyNotification,
  type DailyCategoryPreferences,
  type DailyShowing,
} from '@yonababy/shared';
import { ApiError } from '../common/api-error.js';
import { PregnancyService } from '../pregnancy/pregnancy.service.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { toDailyCandidate, toDailyView, type DailyView } from './daily-row.js';

const uuidPattern = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;
const timePattern = /^([01]\d|2[0-3]):[0-5]\d$/;

@Injectable()
export class DailyService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly pregnancy: PregnancyService,
  ) {}

  async today(userId: string): Promise<{ date: string; item: DailyView | null; readings: DailyView[] }> {
    const today = formatIsoDate(istanbulToday(new Date()));
    const slotId = await this.assign(userId, today, 'home');
    return {
      date: today,
      item: slotId ? await this.view(slotId) : null,
      readings: await this.readings(userId, today),
    };
  }

  async notification(userId: string): Promise<{ date: string; item: DailyView | null }> {
    const today = formatIsoDate(istanbulToday(new Date()));
    const preference = await this.readNotification(userId);
    if (!preference.enabled) {
      return { date: today, item: null };
    }
    const slotId = await this.assign(userId, today, 'notification');
    return { date: today, item: slotId ? await this.view(slotId) : null };
  }

  async read(userId: string, id: string): Promise<DailyView> {
    if (!uuidPattern.test(id)) {
      throw new ApiError(404, 'content_not_found', 'İçerik yok.');
    }
    const today = formatIsoDate(istanbulToday(new Date()));
    const row = await this.prisma.dailyContent.findUnique({ where: { id }, include: { content: { include: { sources: true } } } });
    if (!row || row.content.type !== 'daily' || row.content.status !== 'published' || toDailyCandidate(row).publishDate > today) {
      throw new ApiError(404, 'content_not_found', 'İçerik yok.');
    }
    return toDailyView(row);
  }

  async readCategories(userId: string): Promise<{ categories: Record<string, boolean> }> {
    return { categories: await this.categoryPreferences(userId) };
  }

  async saveCategories(userId: string, categories: Record<string, boolean>): Promise<{ categories: Record<string, boolean> }> {
    const entries = Object.entries(categories);
    if (entries.some(([key, value]) => !isDailyCategory(key) || key === 'general' || typeof value !== 'boolean')) {
      throw new ApiError(400, 'validation_error', 'Kategori tercihleri geçersiz.');
    }
    await this.prisma.$transaction(
      entries.map(([key, enabled]) =>
        this.prisma.userPreference.upsert({
          where: { userId_key: { userId, key: `daily.${key}` } },
          create: { userId, key: `daily.${key}`, enabled },
          update: { enabled },
        }),
      ),
    );
    return this.readCategories(userId);
  }

  async readNotification(userId: string): Promise<{ enabled: boolean; time: string | null }> {
    const row = await this.prisma.notificationPreference.findUnique({
      where: { userId_type: { userId, type: 'daily' } },
    });
    return { enabled: row?.enabled !== false, time: row?.time ?? null };
  }

  async saveNotification(
    userId: string,
    enabled: boolean,
    time: string | null,
  ): Promise<{ enabled: boolean; time: string | null }> {
    if (time !== null && !timePattern.test(time)) {
      throw new ApiError(400, 'validation_error', 'Bildirim saati SS:dd biçiminde olmalı.');
    }
    const storedTime = enabled ? time ?? '09:00' : time;
    await this.prisma.notificationPreference.upsert({
      where: { userId_type: { userId, type: 'daily' } },
      create: { userId, type: 'daily', enabled, time: storedTime },
      update: { enabled, time: storedTime },
    });
    return { enabled, time: storedTime };
  }

  private async assign(userId: string, today: string, purpose: 'home' | 'notification'): Promise<string | null> {
    const date = utcDate(today);
    const key = { userId, localDate: date, purpose };
    const existing = await this.prisma.dailyAssignment.findUnique({ where: { userId_localDate_purpose: key } });
    if (existing) {
      return existing.slotId;
    }
    const [profile, preferences, rows, history] = await Promise.all([
      this.pregnancy.read(userId),
      this.categoryPreferences(userId),
        this.prisma.dailyContent.findMany({
          where: {
            publishDate: { lte: date },
            OR: [
              { content: { type: 'daily', status: 'published' } },
              { category: 'spirit', content: { status: 'published', type: { in: [...SPIRIT_TYPES] } } },
            ],
          },
          include: { content: { include: { sources: true } } },
        }),
      this.prisma.dailyAssignment.findMany({
        where: { userId, purpose, localDate: { lt: date } },
        orderBy: { localDate: 'desc' },
        take: 14,
      }),
    ]);
    const shown: DailyShowing[] = history.map((entry) => ({
      id: entry.slotId,
      shownOn: formatIsoDate({
        year: entry.localDate.getUTCFullYear(),
        month: entry.localDate.getUTCMonth() + 1,
        day: entry.localDate.getUTCDate(),
      }),
    }));
    const choose = purpose === 'home' ? selectDailyContent : selectDailyNotification;
    const selected = choose(
      rows.map((row) => toDailyCandidate(row)),
      today,
      profile?.week ?? null,
      profile?.day ?? null,
      preferences,
      shown,
    );
    if (!selected) {
      return null;
    }
    try {
      const created = await this.prisma.dailyAssignment.create({
        data: { userId, localDate: date, purpose, slotId: selected.id },
      });
      return created.slotId;
    } catch (error) {
      if (!isUniqueViolation(error)) {
        throw error;
      }
      const winner = await this.prisma.dailyAssignment.findUnique({ where: { userId_localDate_purpose: key } });
      return winner?.slotId ?? selected.id;
    }
  }

  private async categoryPreferences(userId: string): Promise<DailyCategoryPreferences> {
    const rows = await this.prisma.userPreference.findMany({
      where: { userId, key: { in: DAILY_USER_CATEGORIES.map((category) => `daily.${category}`) } },
    });
    const preferences: DailyCategoryPreferences = {};
    for (const category of DAILY_USER_CATEGORIES) {
      const row = rows.find((item) => item.key === `daily.${category}`);
      preferences[category] = row ? row.enabled : true;
    }
    return preferences;
  }

  private async readings(userId: string, today: string): Promise<DailyView[]> {
    const date = utcDate(today);
    const [profile, rows] = await Promise.all([
      this.pregnancy.read(userId),
      this.prisma.dailyContent.findMany({
        where: {
          publishDate: { lte: date },
          content: { type: 'daily', status: 'published' },
        },
        include: { content: { include: { sources: true } } },
      }),
    ]);
    const chosen = listDailyReadings(
      rows.map((row) => toDailyCandidate(row)),
      today,
      profile?.week ?? null,
      profile?.day ?? null,
    );
    const byId = new Map(rows.map((row) => [row.id, row]));
    return chosen.flatMap((candidate) => {
      const row = byId.get(candidate.id);
      return row ? [toDailyView(row)] : [];
    });
  }

  private view(id: string): Promise<DailyView | null> {
    return this.prisma.dailyContent
      .findUnique({ where: { id }, include: { content: { include: { sources: true } } } })
      .then((row) => (row ? toDailyView(row) : null));
  }
}

function isUniqueViolation(error: unknown): boolean {
  return typeof error === 'object' && error !== null && 'code' in error && error.code === 'P2002';
}

export function utcDate(iso: string): Date {
  return new Date(`${iso}T00:00:00.000Z`);
}

export function daysBefore(iso: string, days: number): Date {
  const parsed = parseIsoDate(iso);
  return utcDate(parsed ? formatIsoDate(addCalendarDays(parsed, -days)) : iso);
}
