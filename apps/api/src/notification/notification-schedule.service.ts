import { Injectable } from '@nestjs/common';
import { ApiError } from '../common/api-error.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { assertStaffPermission } from '../access/assert-staff.js';
import { isUuid } from './admin-notification.js';
import { parseSchedule, type ScheduleInput } from './notification-schedule.js';
import { NotificationScheduleRunner } from './notification-schedule.runner.js';

@Injectable()
export class NotificationScheduleService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly runner: NotificationScheduleRunner,
  ) {}

  async list(actorId: string) {
    await assertStaffPermission(this.prisma, actorId, 'notifications.config.view');
    const rows = await this.prisma.notificationSchedule.findMany({ orderBy: [{ time: 'asc' }, { priority: 'desc' }] });
    return { items: await Promise.all(rows.map((row) => this.present(row))) };
  }

  async create(actorId: string, input: ScheduleInput) {
    await assertStaffPermission(this.prisma, actorId, 'notifications.config.manage');
    const parsed = parseSchedule(input);
    if (!parsed.ok) {
      throw new ApiError(400, 'validation_error', parsed.message);
    }
    try {
      const row = await this.prisma.notificationSchedule.create({ data: parsed.value });
      await this.audit(actorId, 'notification_schedule_created', row.id, `${row.time} ${row.type}`);
      return this.present(row);
    } catch (error) {
      if (isUnique(error)) {
        throw new ApiError(400, 'validation_error', 'Bu saat ve tür zaten kayıtlı.');
      }
      throw error;
    }
  }

  async update(actorId: string, id: string, input: Partial<ScheduleInput>) {
    await assertStaffPermission(this.prisma, actorId, 'notifications.config.manage');
    const current = await this.require(id);
    const parsed = parseSchedule({
      time: input.time ?? current.time,
      type: input.type ?? current.type,
      title: input.title ?? current.title,
      body: input.body ?? current.body,
      priority: input.priority ?? current.priority,
      enabled: input.enabled ?? current.enabled,
    });
    if (!parsed.ok) {
      throw new ApiError(400, 'validation_error', parsed.message);
    }
    try {
      const row = await this.prisma.notificationSchedule.update({ where: { id }, data: parsed.value });
      await this.audit(actorId, 'notification_schedule_updated', id, `${row.time} ${row.type}`);
      return this.present(row);
    } catch (error) {
      if (isUnique(error)) {
        throw new ApiError(400, 'validation_error', 'Bu saat ve tür zaten kayıtlı.');
      }
      throw error;
    }
  }

  async toggle(actorId: string, id: string) {
    await assertStaffPermission(this.prisma, actorId, 'notifications.config.manage');
    const current = await this.require(id);
    const row = await this.prisma.notificationSchedule.update({ where: { id }, data: { enabled: !current.enabled } });
    await this.audit(actorId, 'notification_schedule_updated', id, row.enabled ? 'aktif' : 'pasif');
    return this.present(row);
  }

  async remove(actorId: string, id: string) {
    await assertStaffPermission(this.prisma, actorId, 'notifications.config.manage');
    await this.require(id);
    await this.prisma.notificationSchedule.delete({ where: { id } });
    await this.audit(actorId, 'notification_schedule_deleted', id, null);
    return { id };
  }

  async run(actorId: string, id: string) {
    await assertStaffPermission(this.prisma, actorId, 'notifications.send');
    await this.require(id);
    return this.runner.runOne(id);
  }

  private async require(id: string) {
    if (!isUuid(id)) {
      throw new ApiError(404, 'not_found', 'Zamanlama bulunamadı.');
    }
    const row = await this.prisma.notificationSchedule.findUnique({ where: { id } });
    if (!row) {
      throw new ApiError(404, 'not_found', 'Zamanlama bulunamadı.');
    }
    return row;
  }

  private async present(row: {
    id: string;
    time: string;
    type: string;
    title: string;
    body: string;
    enabled: boolean;
    priority: number;
    createdAt: Date;
    updatedAt: Date;
  }) {
    const prefix = `schedule:${row.id}:`;
    const [groups, latest, lastExecution] = await Promise.all([
      this.prisma.notification.groupBy({
        by: ['status'],
        where: { deduplicationKey: { startsWith: prefix } },
        _count: { _all: true },
      }),
      this.prisma.notification.aggregate({
        where: { deduplicationKey: { startsWith: prefix } },
        _max: { createdAt: true },
      }),
      this.prisma.notificationScheduleRun.findFirst({
        where: { scheduleId: row.id },
        orderBy: { startedAt: 'desc' },
      }),
    ]);
    const counts = { sent: 0, failed: 0, skipped: 0 };
    for (const group of groups) {
      const count = group._count._all;
      if (group.status === 'sent') {
        counts.sent += count;
      } else if (group.status === 'failed') {
        counts.failed += count;
      } else {
        counts.skipped += count;
      }
    }
    return {
      id: row.id,
      time: row.time,
      type: row.type,
      title: row.title,
      body: row.body,
      enabled: row.enabled,
      priority: row.priority,
      createdAt: row.createdAt.toISOString(),
      updatedAt: row.updatedAt.toISOString(),
      lastRunAt: lastExecution?.startedAt.toISOString() ?? null,
      lastRun: lastExecution ? {
        status: lastExecution.status,
        finishedAt: lastExecution.finishedAt.toISOString(),
        sent: lastExecution.sent,
        failed: lastExecution.failed,
        skipped: lastExecution.skipped,
        duplicate: lastExecution.duplicate,
        skipReasons: lastExecution.skipReasons,
        error: lastExecution.error,
      } : null,
      lastNotificationCreatedAt: latest._max.createdAt?.toISOString() ?? null,
      ...counts,
    };
  }

  private audit(actorId: string, action: string, targetId: string, note: string | null) {
    return this.prisma.auditLog.create({
      data: { actorId, action, targetType: 'NotificationSchedule', targetId, note },
    });
  }
}

function isUnique(error: unknown): boolean {
  return typeof error === 'object' && error !== null && 'code' in error && error.code === 'P2002';
}
