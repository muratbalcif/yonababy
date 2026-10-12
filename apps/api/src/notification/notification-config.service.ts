import { Injectable } from '@nestjs/common';
import { allows, isNotificationType, notificationTypes } from '@yonababy/shared';
import { assertStaffPermission } from '../access/assert-staff.js';
import { loadAccess } from '../access/prisma-access.store.js';
import { ApiError } from '../common/api-error.js';
import { PrismaService } from '../prisma/prisma.service.js';
import {
  ConfigCache,
  configCacheTtlMs,
  configChangeNote,
  defaultSystemValues,
  emptyTypes,
  pickSystemPatch,
  typeChangeNote,
  validateSystem,
  type NoticeRuntime,
  type SystemValues,
} from './notification-config.js';
import { notificationSummary } from './notification-summary.js';

const configId = 'default';

@Injectable()
export class NotificationConfigService {
  private readonly cache = new ConfigCache<NoticeRuntime>(configCacheTtlMs);

  constructor(private readonly prisma: PrismaService) {}

  async current(now = Date.now()): Promise<NoticeRuntime> {
    const hit = this.cache.get(now);
    if (hit) {
      return hit;
    }
    const loaded = await this.load();
    this.cache.set(now, loaded);
    return loaded;
  }

  invalidate(): void {
    this.cache.clear();
  }

  async view(actorId: string): Promise<SystemValues> {
    await assertStaffPermission(this.prisma, actorId, 'notifications.config.view');
    return systemValues(await this.current());
  }

  async updateSystem(actorId: string, patch: Partial<SystemValues>): Promise<SystemValues> {
    await assertStaffPermission(this.prisma, actorId, 'notifications.config.manage');
    const changes = pickSystemPatch(patch);
    if (Object.keys(changes).length === 0) {
      throw new ApiError(400, 'validation_error', 'Bildirim ayarı eksik.');
    }
    const before = await this.loadSystem();
    const next = { ...before, ...changes };
    const problem = validateSystem(next);
    if (problem) {
      throw new ApiError(400, 'validation_error', problem);
    }
    await this.prisma.notificationSystemConfig.upsert({
      where: { id: configId },
      create: { id: configId, ...next },
      update: next,
    });
    const note = configChangeNote(before, next);
    if (note) {
      await this.prisma.auditLog.create({
        data: {
          actorId,
          action: 'notification.config_updated',
          targetType: 'notification_config',
          targetId: configId,
          note,
        },
      });
    }
    this.invalidate();
    return systemValues(await this.current());
  }

  async types(actorId: string) {
    await assertStaffPermission(this.prisma, actorId, 'notifications.config.view');
    const runtime = await this.current();
    return { types: notificationTypes.map((type) => ({ type, enabled: runtime.types[type] })) };
  }

  async updateType(actorId: string, type: string, enabled: boolean) {
    await assertStaffPermission(this.prisma, actorId, 'notifications.config.manage');
    if (!isNotificationType(type)) {
      throw new ApiError(400, 'validation_error', 'Bildirim türü geçersiz.');
    }
    const before = (await this.load()).types[type];
    await this.prisma.notificationTypeConfig.upsert({
      where: { type },
      create: { type, enabled },
      update: { enabled },
    });
    const note = typeChangeNote(type, before, enabled);
    if (note) {
      await this.prisma.auditLog.create({
        data: {
          actorId,
          action: 'notification.type_updated',
          targetType: 'notification_type',
          targetId: type,
          note,
        },
      });
    }
    this.invalidate();
    return { type, enabled };
  }

  async summary(actorId: string, now = new Date()) {
    const snapshot = await loadAccess(this.prisma, actorId);
    const allowed = allows(snapshot, 'notifications.config.view')
      || allows(snapshot, 'notifications.devices.view')
      || allows(snapshot, 'notifications.send');
    if (!allowed) {
      throw new ApiError(403, 'forbidden', 'İçerik yetkisi yok. Sahte inceleyen kimliği açılmaz.');
    }
    return notificationSummary(this.prisma, now);
  }

  private async load(): Promise<NoticeRuntime> {
    const [system, rows] = await Promise.all([
      this.loadSystem(),
      this.prisma.notificationTypeConfig.findMany(),
    ]);
    const types = emptyTypes();
    for (const row of rows) {
      if (isNotificationType(row.type)) {
        types[row.type] = row.enabled;
      }
    }
    return { ...system, types };
  }

  private async loadSystem(): Promise<SystemValues> {
    const row = await this.prisma.notificationSystemConfig.findUnique({ where: { id: configId } });
    if (!row) {
      return { ...defaultSystemValues };
    }
    return {
      pushEnabled: row.pushEnabled,
      retryEnabled: row.retryEnabled,
      maxAttempts: row.maxAttempts,
      retryDelayFirstMinutes: row.retryDelayFirstMinutes,
      retryDelaySecondMinutes: row.retryDelaySecondMinutes,
      quietHoursEnabled: row.quietHoursEnabled,
      quietHoursStart: row.quietHoursStart,
      quietHoursEnd: row.quietHoursEnd,
      securityBypassQuietHours: row.securityBypassQuietHours,
      accountBypassQuietHours: row.accountBypassQuietHours,
      spouseInviteDelayHours: row.spouseInviteDelayHours,
    };
  }
}

function systemValues(runtime: NoticeRuntime): SystemValues {
  return {
    pushEnabled: runtime.pushEnabled,
    retryEnabled: runtime.retryEnabled,
    maxAttempts: runtime.maxAttempts,
    retryDelayFirstMinutes: runtime.retryDelayFirstMinutes,
    retryDelaySecondMinutes: runtime.retryDelaySecondMinutes,
    quietHoursEnabled: runtime.quietHoursEnabled,
    quietHoursStart: runtime.quietHoursStart,
    quietHoursEnd: runtime.quietHoursEnd,
    securityBypassQuietHours: runtime.securityBypassQuietHours,
    accountBypassQuietHours: runtime.accountBypassQuietHours,
    spouseInviteDelayHours: runtime.spouseInviteDelayHours,
  };
}
