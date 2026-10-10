import { Injectable, Logger, type OnModuleDestroy, type OnModuleInit } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import {
  careNote,
  formatIsoDate,
  istanbulToday,
  pregnancyTimeline,
  parseIsoDate,
  type CalendarDate,
} from '@yonababy/shared';
import { ContentService } from '../content/content.service.js';
import { DailyService } from '../content/daily.service.js';
import { PregnancyService } from '../pregnancy/pregnancy.service.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { assertStaffPermission } from '../access/assert-staff.js';
import { NotificationService, type NoticeDraft } from './notification.service.js';
import { NotificationScheduleRunner } from './notification-schedule.runner.js';

@Injectable()
export class NotificationJobs implements OnModuleInit, OnModuleDestroy {
  private readonly logger = new Logger(NotificationJobs.name);
  private timer: NodeJS.Timeout | null = null;
  private lastDaily = '';

  constructor(
    private readonly config: ConfigService,
    private readonly prisma: PrismaService,
    private readonly notices: NotificationService,
    private readonly daily: DailyService,
    private readonly content: ContentService,
    private readonly pregnancy: PregnancyService,
    private readonly schedules: NotificationScheduleRunner,
  ) {}

  onModuleInit(): void {
    if (this.config.get<string>('NOTIFICATION_JOBS') !== 'true') {
      this.logger.warn('SCHEDULER_STARTED skipped reason=NOTIFICATION_JOBS');
      return;
    }
    this.logger.log('SCHEDULER_STARTED');
    void this.run().catch((error: unknown) => {
      this.logger.error(error instanceof Error ? error.message : 'notification_job_failed');
    });
    this.timer = setInterval(() => {
      void this.run().catch((error: unknown) => {
        this.logger.error(error instanceof Error ? error.message : 'notification_job_failed');
      });
    }, 60_000);
  }

  onModuleDestroy(): void {
    if (this.timer) {
      clearInterval(this.timer);
    }
  }

  async run(now = new Date()): Promise<void> {
    try {
      await this.schedules.tick(now);
    } catch (error) {
      this.logger.error(error instanceof Error ? error.message : 'notification_schedule_failed');
    }
    const date = formatIsoDate(istanbulToday(now));
    if (this.lastDaily !== date) {
      this.lastDaily = date;
      await this.dailyContent();
      await this.weekly();
      await this.spiritual();
      await this.care(now);
      await this.subscriptions(now);
      await this.notices.prune(now, Number(this.config.get<string>('NOTIFICATION_RETENTION_DAYS') ?? '90'));
    }
    await this.notices.dispatchDue(now);
    await this.notices.retryDeliveries(now);
  }

  private queue(draft: NoticeDraft) {
    return this.notices.publish({ ...draft, source: draft.source ?? 'SYSTEM' });
  }

  async broadcast(actorId: string, input: { title: string; body: string; deepLink: string; week?: number | null; userId?: string }) {
    await assertStaffPermission(this.prisma, actorId, 'content.publish');
    const referenceId = `system:${input.title}:${formatIsoDate(istanbulToday(new Date()))}`;
    let count = 0;
    const send = async (userId: string) => {
      await this.queue({
        userId,
        type: 'SYSTEM',
        title: input.title,
        body: input.body,
        deepLink: input.deepLink || 'nur://notifications',
        referenceId,
        source: 'ADMIN',
        createdById: actorId,
      });
      count += 1;
    };
    if (input.userId) {
      await send(input.userId);
    } else if (input.week == null) {
      await this.eachUser(send);
    } else {
      const today = istanbulToday(new Date());
      await this.eachPregnancy(async (row) => {
        const timeline = pregnancyTimeline({ kind: 'lastPeriod', date: dateOnly(row.startDate) }, today);
        if (timeline.ok && timeline.timeline.week === input.week) {
          await send(row.userId);
        }
      });
    }
    return { count };
  }

  private async dailyContent() {
    await this.eachEnabled('daily', async (userId) => {
      const page = await this.daily.notification(userId);
      const item = page.item;
      if (!item) {
        return;
      }
      const slot = await this.prisma.dailyContent.findUnique({ where: { id: item.id }, select: { contentId: true } });
      if (!slot) {
        return;
      }
      const seen = await this.prisma.contentView.findUnique({
        where: { userId_contentId: { userId, contentId: slot.contentId } },
      });
      await this.queue({
        userId,
        type: 'DAILY_CONTENT',
        title: 'Bugün',
        body: '🌱 Bugün seni ve bebeğini neler bekliyor?',
        deepLink: `nur://daily-content/${item.id}`,
        referenceId: `daily:${slot.contentId}`,
        seen: Boolean(seen),
      });
    });
  }

  private async weekly() {
    await this.eachEnabled('WEEKLY_PREGNANCY', async (userId) => {
      const profile = await this.pregnancy.read(userId);
      const week = profile?.week;
      if (week == null) {
        return;
      }
      await this.queue({
        userId,
        type: 'WEEKLY_PREGNANCY',
        title: `${week}. hafta`,
        body: `🤰 ${week}. haftaya hoş geldin. Bebeğinin bu haftaki gelişimini keşfet.`,
        deepLink: `nur://pregnancy/week/${week}`,
        referenceId: `week:${week}`,
      });
    });
  }

  private async spiritual() {
    await this.eachEnabled('SPIRITUAL', async (userId) => {
      const anchor = await this.content.spiritNotificationAnchor(userId);
      if (!anchor) {
        return;
      }
      await this.queue({
        userId,
        type: 'SPIRITUAL',
        title: 'Manevi yolculuk',
        body: '🤍 Bugünün manevi yolculuğunda sana eşlik edecek bir içerik var.',
        deepLink: `nur://spiritual/${anchor.contentId}`,
        referenceId: `spirit:${anchor.date}`,
        data: { contentId: anchor.contentId },
      });
    });
  }

  private async care(now: Date) {
    const date = formatIsoDate(istanbulToday(now));
    const note = careNote(date);
    await this.eachEnabled('CARE', async (userId) => {
      await this.queue({
        userId,
        type: 'CARE',
        title: note.title,
        body: note.body,
        deepLink: `nur://care/${date}`,
        referenceId: `care:${date}`,
      });
    });
  }

  private async subscriptions(now: Date) {
    const today = istanbulToday(now);
    let cursor: string | undefined;
    for (;;) {
      const rows = await this.prisma.subscription.findMany({
        ...(cursor ? { cursor: { id: cursor }, skip: 1 } : {}),
        orderBy: { id: 'asc' },
        take: batchSize,
      });
      for (const row of rows) {
        if (row.status === 'active') {
          await this.queue({
            userId: row.userId,
            type: 'SUBSCRIPTION',
            title: 'Premium',
            body: '✨ Premium üyeliğin başladı.',
            deepLink: 'nur://subscription',
            referenceId: `subscription:${row.id}:active`,
          });
        }
        if (row.expiresAt) {
          const left = calendarDays(today, dateOnly(row.expiresAt));
          if (row.status === 'trial' && left === 2) {
            await this.queue({
              userId: row.userId,
              type: 'SUBSCRIPTION',
              title: 'Deneme',
              body: '⏳ Deneme sürenin bitmesine 2 gün kaldı.',
              deepLink: 'nur://subscription',
              referenceId: `subscription:${row.id}:trial:${formatIsoDate(today)}`,
            });
          }
          if (row.status === 'expired') {
            await this.queue({
              userId: row.userId,
              type: 'SUBSCRIPTION',
              title: 'Premium',
              body: 'Premium üyeliğin sona erdi.',
              deepLink: 'nur://subscription',
              referenceId: `subscription:${row.id}:ended`,
            });
          }
        }
      }
      if (rows.length < batchSize) {
        return;
      }
      cursor = rows[rows.length - 1]?.id;
    }
  }

  private async eachEnabled(type: string, handle: (userId: string) => Promise<void>) {
    let cursor: string | undefined;
    for (;;) {
      const rows = await this.prisma.user.findMany({
        where: {
          status: { not: 'deleted' },
          notificationPreferences: { none: { type, enabled: false } },
          ...(cursor ? { id: { gt: cursor } } : {}),
        },
        select: { id: true },
        orderBy: { id: 'asc' },
        take: batchSize,
      });
      for (const row of rows) {
        await handle(row.id);
      }
      if (rows.length < batchSize) {
        return;
      }
      cursor = rows[rows.length - 1]?.id;
    }
  }

  private async eachUser(handle: (userId: string) => Promise<void>) {
    let cursor: string | undefined;
    for (;;) {
      const rows = await this.prisma.user.findMany({
        where: { status: { not: 'deleted' }, ...(cursor ? { id: { gt: cursor } } : {}) },
        select: { id: true },
        orderBy: { id: 'asc' },
        take: batchSize,
      });
      for (const row of rows) {
        await handle(row.id);
      }
      if (rows.length < batchSize) {
        return;
      }
      cursor = rows[rows.length - 1]?.id;
    }
  }

  private async eachPregnancy(handle: (row: { userId: string; startDate: Date }) => Promise<void>) {
    let cursor: string | undefined;
    for (;;) {
      const rows = await this.prisma.pregnancy.findMany({
        where: { status: 'active', ...(cursor ? { id: { gt: cursor } } : {}) },
        select: { id: true, userId: true, startDate: true },
        orderBy: { id: 'asc' },
        take: batchSize,
      });
      for (const row of rows) {
        await handle(row);
      }
      if (rows.length < batchSize) {
        return;
      }
      cursor = rows[rows.length - 1]?.id;
    }
  }
}

const batchSize = 100;

function dateOnly(value: Date): CalendarDate {
  return parseIsoDate(value.toISOString().slice(0, 10)) ?? {
    year: value.getUTCFullYear(),
    month: value.getUTCMonth() + 1,
    day: value.getUTCDate(),
  };
}

function calendarDays(from: CalendarDate, to: CalendarDate): number {
  const start = Date.UTC(from.year, from.month - 1, from.day);
  const end = Date.UTC(to.year, to.month - 1, to.day);
  return Math.round((end - start) / 86_400_000);
}
