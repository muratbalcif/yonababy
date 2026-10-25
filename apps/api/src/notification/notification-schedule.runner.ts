import { Injectable, Logger } from '@nestjs/common';
import { isNotificationType, istanbulParts, preferenceType, type NotificationType } from '@yonababy/shared';
import { ContentService } from '../content/content.service.js';
import { DailyService } from '../content/daily.service.js';
import { PregnancyService } from '../pregnancy/pregnancy.service.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { fillWeek, istanbulClock, scheduleBatchSize, scheduleIsDue, scheduleSlotKey, type ScheduleSkip, type SkipReasonCode } from './notification-schedule.js';
import { NotificationService, type NoticeDraft } from './notification.service.js';

export type ScheduleRecord = {
  id: string;
  time: string;
  type: NotificationType;
  title: string;
  body: string;
  enabled: boolean;
  priority: number;
};

export type ScheduleTick = {
  clock: string;
  schedules: number;
  sent: number;
  failed: number;
  skipped: number;
  duplicate: number;
  batches: number;
  skipReasons: ScheduleSkip[];
};

type Composed = { draft: NoticeDraft } | { draft: null; reason: SkipReasonCode; message: string };

type ScheduleRuntime = {
  due(clock: string, date: string): Promise<ScheduleRecord[]>;
  finish?(row: ScheduleRecord, date: string): void;
  recordRun?(row: ScheduleRecord, date: string, result: ScheduleTick, startedAt: Date, error?: string): Promise<void>;
  schedule(id: string): Promise<ScheduleRecord | null>;
  countEligible(type: NotificationType): Promise<number>;
  pageEligible(type: NotificationType, cursor?: string): Promise<string[]>;
  compose(userId: string, row: ScheduleRecord, date: string, manual: boolean): Promise<Composed>;
  publish(draft: NoticeDraft): Promise<{ outcome: 'created' | 'skipped' | 'duplicate'; id?: string; reason?: SkipReasonCode; message?: string }>;
  status(id: string): Promise<string | null>;
  log(line: string): void;
};

export async function runNotificationSchedules(runtime: ScheduleRuntime, now: Date, onlyId?: string): Promise<ScheduleTick> {
  const clock = istanbulClock(now);
  const date = istanbulParts(now).date;
  const rows = onlyId ? compact(await runtime.schedule(onlyId)) : await runtime.due(clock, date);
  const totals = empty(clock);
  if (rows.length === 0) {
    return totals;
  }
  runtime.log(`${clock} schedule found: ${rows.length}`);
  totals.schedules = rows.length;
  for (const row of rows) {
    const startedAt = new Date();
    let part: ScheduleTick;
    try {
      part = await runSchedule(runtime, row, date, Boolean(onlyId));
      await runtime.recordRun?.(row, date, part, startedAt);
    } catch (error) {
      await runtime.recordRun?.(row, date, empty(row.time), startedAt, error instanceof Error ? error.message : 'unknown');
      throw error;
    }
    totals.sent += part.sent;
    totals.failed += part.failed;
    totals.skipped += part.skipped;
    totals.duplicate += part.duplicate;
    totals.batches += part.batches;
    totals.skipReasons.push(...part.skipReasons);
  }
  runtime.log(
    `DAILY_NOTIFICATION_COMPLETED clock=${clock} schedules=${totals.schedules} sent=${totals.sent} failed=${totals.failed} skipped=${totals.skipped} duplicate=${totals.duplicate}`,
  );
  return totals;
}

async function runSchedule(runtime: ScheduleRuntime, row: ScheduleRecord, date: string, manual: boolean): Promise<ScheduleTick> {
  const totals = empty(row.time);
  const eligible = await runtime.countEligible(row.type);
  const pages = Math.ceil(eligible / scheduleBatchSize);
  runtime.log(`Schedule ${row.type}`);
  runtime.log(`Eligible users: ${eligible}`);
  let cursor: string | undefined;
  for (let page = 0; page < pages; page += 1) {
    const users = await runtime.pageEligible(row.type, cursor);
    if (users.length === 0) {
      break;
    }
    cursor = users[users.length - 1];
    for (const userId of users) {
      await countUser(runtime, totals, row, userId, date, manual);
    }
    totals.batches += 1;
    runtime.log(`Batch ${page + 1}/${pages} processed`);
    if (users.length < scheduleBatchSize) {
      break;
    }
  }
  runtime.log(`Sent: ${totals.sent}`);
  runtime.log(`Failed: ${totals.failed}`);
  runtime.log(`Skipped: ${totals.skipped}`);
  runtime.log(`Duplicate: ${totals.duplicate}`);
  if (!manual && !retrySameDay(totals)) {
    runtime.finish?.(row, date);
  }
  return totals;
}

function retrySameDay(totals: ScheduleTick): boolean {
  if (totals.sent > 0 || totals.failed > 0 || totals.duplicate > 0 || totals.skipped === 0) {
    return false;
  }
  return totals.skipReasons.every((item) => item.reason === 'NO_DAILY_CONTENT' || item.reason === 'NO_TARGET_USER');
}

async function countUser(
  runtime: ScheduleRuntime,
  totals: ScheduleTick,
  row: ScheduleRecord,
  userId: string,
  date: string,
  manual: boolean,
) {
  const composed = await runtime.compose(userId, row, date, manual);
  if (!composed.draft) {
    note(runtime, totals, row, composed.reason, composed.message);
    return;
  }
  const result = await runtime.publish(composed.draft);
  if (result.outcome === 'created') {
    runtime.log(`NOTIFICATION_CREATED type=${row.type} id=${result.id ?? ''}`);
  }
  if (result.outcome === 'duplicate') {
    totals.duplicate += 1;
    return;
  }
  if (result.outcome === 'skipped' || !result.id) {
    note(runtime, totals, row, result.reason ?? 'OTHER', result.message ?? 'Yayın kuralı bildirimi yazmadı');
    return;
  }
  const status = await runtime.status(result.id);
  if (status === 'sent') {
    totals.sent += 1;
  } else if (status === 'failed') {
    totals.failed += 1;
  } else {
    note(runtime, totals, row, result.reason ?? 'OTHER', result.message ?? heldMessage(status));
  }
}

function note(runtime: ScheduleRuntime, totals: ScheduleTick, row: ScheduleRecord, reason: SkipReasonCode, message: string) {
  totals.skipped += 1;
  totals.skipReasons.push({ scheduleId: row.id, reason, message });
  runtime.log(`NOTIFICATION_SKIPPED schedule=${row.id} reason=${reason} message=${message}`);
}

function heldMessage(status: string | null): string {
  if (status === 'deferred') {
    return 'Sessiz saat; FCM ertelendi';
  }
  return `Bildirim durumu ${status ?? 'yok'}`;
}

function compact(row: ScheduleRecord | null): ScheduleRecord[] {
  return row ? [row] : [];
}

function empty(clock: string): ScheduleTick {
  return { clock, schedules: 0, sent: 0, failed: 0, skipped: 0, duplicate: 0, batches: 0, skipReasons: [] };
}

@Injectable()
export class NotificationScheduleRunner {
  private readonly logger = new Logger('NotificationScheduler');
  private readonly finished = new Set<string>();

  constructor(
    private readonly prisma: PrismaService,
    private readonly notices: NotificationService,
    private readonly daily: DailyService,
    private readonly content: ContentService,
    private readonly pregnancy: PregnancyService,
  ) {}

  tick(now = new Date()): Promise<ScheduleTick> {
    return runNotificationSchedules(this.runtime(), now);
  }

  runOne(id: string, now = new Date()): Promise<ScheduleTick> {
    return runNotificationSchedules(this.runtime(), now, id);
  }

  private runtime(): ScheduleRuntime {
    return {
      due: (clock, date) => this.due(clock, date),
      recordRun: (row, date, result, startedAt, error) => this.recordRun(row, date, result, startedAt, error),
      finish: (row, date) => {
        this.finished.add(`${date}:${row.id}:${row.time}`);
      },
      schedule: (id) => this.one(id),
      countEligible: (type) => this.countEligible(type),
      pageEligible: (type, cursor) => this.pageEligible(type, cursor),
      compose: (userId, row, date, manual) => this.compose(userId, row, date, manual),
      publish: (draft) => this.notices.publish(draft),
      status: async (id) => {
        const row = await this.prisma.notification.findUnique({ where: { id }, select: { status: true } });
        return row?.status ?? null;
      },
      log: (line) => this.logger.log(line),
    };
  }

  private async recordRun(row: ScheduleRecord, date: string, result: ScheduleTick, startedAt: Date, error?: string): Promise<void> {
    await this.prisma.notificationScheduleRun.create({
      data: {
        scheduleId: row.id,
        scheduleDate: date,
        scheduledTime: row.time,
        startedAt,
        finishedAt: new Date(),
        status: error ? 'failed' : 'completed',
        sent: result.sent,
        failed: result.failed,
        skipped: result.skipped,
        duplicate: result.duplicate,
        skipReasons: result.skipReasons,
        error: error?.slice(0, 1000) ?? null,
      },
    });
  }

  private async due(clock: string, date: string): Promise<ScheduleRecord[]> {
    const rows = await this.prisma.notificationSchedule.findMany({
      where: { enabled: true, time: { lte: clock } },
      orderBy: [{ priority: 'desc' }, { id: 'asc' }],
    });
    return rows.flatMap((row) => {
      if (!scheduleIsDue(row.time, clock) || this.finished.has(`${date}:${row.id}:${row.time}`)) {
        return [];
      }
      return this.record(row);
    });
  }

  private async one(id: string): Promise<ScheduleRecord | null> {
    const row = await this.prisma.notificationSchedule.findUnique({ where: { id } });
    return row ? this.record(row)[0] ?? null : null;
  }

  private record(row: { id: string; time: string; type: string; title: string; body: string; enabled: boolean; priority: number }): ScheduleRecord[] {
    if (!isNotificationType(row.type)) {
      return [];
    }
    return [{ ...row, type: row.type }];
  }

  private async countEligible(type: NotificationType): Promise<number> {
    const key = preferenceType(type);
    if (key === null) {
      return this.prisma.user.count({ where: { status: { not: 'deleted' } } });
    }
    return this.prisma.user.count({
      where: {
        status: { not: 'deleted' },
        notificationPreferences: { none: { type: key, enabled: false } },
      },
    });
  }

  private async pageEligible(type: NotificationType, cursor?: string): Promise<string[]> {
    const key = preferenceType(type);
    if (key === null) {
      const rows = await this.prisma.user.findMany({
        where: { status: { not: 'deleted' }, ...(cursor ? { id: { gt: cursor } } : {}) },
        select: { id: true },
        orderBy: { id: 'asc' },
        take: scheduleBatchSize,
      });
      return rows.map((row) => row.id);
    }
    const rows = await this.prisma.user.findMany({
      where: {
        status: { not: 'deleted' },
        notificationPreferences: { none: { type: key, enabled: false } },
        ...(cursor ? { id: { gt: cursor } } : {}),
      },
      select: { id: true },
      orderBy: { id: 'asc' },
      take: scheduleBatchSize,
    });
    return rows.map((row) => row.id);
  }

  private async compose(userId: string, row: ScheduleRecord, date: string, manual: boolean): Promise<Composed> {
    const draft: NoticeDraft = {
      userId,
      type: row.type,
      title: row.title,
      body: row.body,
      deepLink: 'nur://notifications',
      referenceId: scheduleSlotKey(row.id, date, row.time, manual),
      deduplicationKey: scheduleSlotKey(row.id, date, row.time, manual),
      source: 'SYSTEM',
    };
    if (row.type === 'DAILY_CONTENT') {
      return this.dailyDraft(draft);
    }
    if (row.type === 'WEEKLY_PREGNANCY') {
      return this.weekDraft(draft);
    }
    if (row.type === 'SPIRITUAL') {
      const anchor = await this.content.spiritNotificationAnchor(userId);
      return anchor
        ? { draft: { ...draft, deepLink: `nur://spiritual/${anchor.contentId}` } }
        : { draft: null, reason: 'NO_TARGET_USER', message: 'Manevi içerik bulunamadı' };
    }
    if (row.type === 'CARE') {
      return { draft: { ...draft, deepLink: `nur://care/${date}` } };
    }
    if (row.type === 'SPOUSE_INVITE_REMINDER') {
      return { draft: null, reason: 'NO_TARGET_USER', message: 'Eş hatırlatması günlük programa yazılmaz' };
    }
    return { draft };
  }

  private async dailyDraft(draft: NoticeDraft): Promise<Composed> {
    const page = await this.daily.notification(draft.userId);
    const item = page.item;
    if (!item) {
      this.logger.log(`DAILY_NOTIFICATION_SELECTED date=${page.date} item=none`);
      return { draft: null, reason: 'NO_DAILY_CONTENT', message: 'Bugün için günlük içerik bulunamadı' };
    }
    this.logger.log(`DAILY_NOTIFICATION_SELECTED date=${page.date} item=${item.id}`);
    const slot = await this.prisma.dailyContent.findUnique({ where: { id: item.id }, select: { contentId: true } });
    if (!slot) {
      return { draft: null, reason: 'NO_DAILY_CONTENT', message: 'Günlük içerik kaydı bulunamadı' };
    }
    const seen = await this.prisma.contentView.findUnique({
      where: { userId_contentId: { userId: draft.userId, contentId: slot.contentId } },
    });
    return { draft: { ...draft, deepLink: `nur://daily-content/${item.id}`, seen: Boolean(seen) } };
  }

  private async weekDraft(draft: NoticeDraft): Promise<Composed> {
    const profile = await this.pregnancy.read(draft.userId);
    const week = profile?.week;
    if (week == null) {
      return { draft: null, reason: 'NO_TARGET_USER', message: 'Gebelik haftası yok' };
    }
    return {
      draft: {
        ...draft,
        title: fillWeek(draft.title, week),
        body: fillWeek(draft.body, week),
        deepLink: `nur://pregnancy/week/${week}`,
      },
    };
  }
}
