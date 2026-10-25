import { Injectable, Logger, Optional, type OnModuleDestroy, type OnModuleInit } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import {
  formatIsoDate,
  istanbulToday,
  parseIsoDate,
  pregnancyTimeline,
  type CalendarDate,
} from '@yonababy/shared';
import { PrismaService } from '../prisma/prisma.service.js';
import { assertStaffPermission } from '../access/assert-staff.js';
import { NotificationService, type NoticeDraft } from './notification.service.js';
import { NotificationScheduleRunner } from './notification-schedule.runner.js';
import { SpouseInviteReminderService } from './spouse-invite-reminder.js';
import { PrenatalReminderService, prenatalReminderCopy } from '../prenatal/prenatal-reminder.js';

@Injectable()
export class NotificationJobs implements OnModuleInit, OnModuleDestroy {
  private readonly logger = new Logger(NotificationJobs.name);
  private timer: NodeJS.Timeout | null = null;
  private lastDaily = '';

  constructor(
    private readonly config: ConfigService,
    private readonly prisma: PrismaService,
    private readonly notices: NotificationService,
    private readonly schedules: NotificationScheduleRunner,
    @Optional() private readonly spouseReminders: SpouseInviteReminderService | null = null,
    @Optional() private readonly prenatal: PrenatalReminderService | null = null,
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
    try {
      await this.spouseReminders?.dispatch(now);
    } catch (error) {
      this.logger.error(error instanceof Error ? error.message : 'spouse_invite_reminder_failed');
    }
    try {
      await this.prenatal?.dispatch(now, async (input) => {
        const result = await this.notices.publish({
          userId: input.userId,
          type: 'CARE',
          title: prenatalReminderCopy.title,
          body: prenatalReminderCopy.body,
          deepLink: 'nur://prenatal',
          referenceId: `prenatal:${input.userTestId}:${input.reminderAt}`,
          deduplicationKey: `prenatal:${input.userTestId}:${input.reminderAt}`,
        });
        return result.outcome === 'created';
      });
    } catch (error) {
      this.logger.error(error instanceof Error ? error.message : 'prenatal_reminder_failed');
    }
    const date = formatIsoDate(istanbulToday(now));
    if (this.lastDaily !== date) {
      this.lastDaily = date;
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
