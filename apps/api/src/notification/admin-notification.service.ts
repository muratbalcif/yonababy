import { Injectable } from '@nestjs/common';
import { allows } from '@yonababy/shared';
import { assertStaffPermission } from '../access/assert-staff.js';
import { loadAccess } from '../access/prisma-access.store.js';
import { ApiError } from '../common/api-error.js';
import type { Prisma } from '../generated/prisma/client.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { deliverAdminSend } from './admin-notification-send.js';
import {
  adminPage,
  deviceListWhere,
  devicePageMax,
  historyWhere,
  idempotencyKey,
  isUuid,
  maskDeviceToken,
  parseAdminSend,
  type AdminSendResult,
} from './admin-notification.js';
import type { AdminSendDto } from './dto/notification.dto.js';
import { NotificationService } from './notification.service.js';

const deviceUser = { select: { id: true, displayName: true, email: true } };

@Injectable()
export class AdminNotificationService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly notices: NotificationService,
  ) {}

  async devices(actorId: string, query: Record<string, string | undefined>) {
    await assertStaffPermission(this.prisma, actorId, 'notifications.devices.view');
    const page = adminPage(query.page, query.limit, devicePageMax);
    const filter = deviceListWhere(query);
    if (!page || !filter.ok) {
      throw new ApiError(400, 'validation_error', filter.ok ? 'Sayfa ölçüsü geçersiz.' : filter.message);
    }
    const where = filter.where as Prisma.PushDeviceWhereInput;
    const [total, rows] = await Promise.all([
      this.prisma.pushDevice.count({ where }),
      this.prisma.pushDevice.findMany({
        where,
        orderBy: { lastSeenAt: 'desc' },
        skip: page.skip,
        take: page.limit,
        select: {
          id: true,
          installationId: true,
          platform: true,
          isActive: true,
          lastSeenAt: true,
          createdAt: true,
          updatedAt: true,
          user: deviceUser,
        },
      }),
    ]);
    return {
      items: rows.map((row) => ({
        ...row,
        lastSeenAt: row.lastSeenAt.toISOString(),
        createdAt: row.createdAt.toISOString(),
        updatedAt: row.updatedAt.toISOString(),
      })),
      page: page.page,
      limit: page.limit,
      total,
      hasNext: page.skip + rows.length < total,
    };
  }

  async device(actorId: string, id: string) {
    await assertStaffPermission(this.prisma, actorId, 'notifications.devices.view');
    if (!isUuid(id)) {
      throw new ApiError(404, 'not_found', 'Cihaz bulunamadı.');
    }
    const row = await this.prisma.pushDevice.findUnique({ where: { id }, include: { user: deviceUser } });
    if (!row) {
      throw new ApiError(404, 'not_found', 'Cihaz bulunamadı.');
    }
    return {
      id: row.id,
      installationId: row.installationId,
      platform: row.platform,
      isActive: row.isActive,
      lastSeenAt: row.lastSeenAt.toISOString(),
      createdAt: row.createdAt.toISOString(),
      updatedAt: row.updatedAt.toISOString(),
      tokenMasked: maskDeviceToken(row.token),
      user: row.user,
    };
  }

  async deliveries(actorId: string, id: string, query: Record<string, string | undefined>) {
    await assertStaffPermission(this.prisma, actorId, 'notifications.devices.view');
    const page = adminPage(query.page, query.limit, 50);
    if (!page || !isUuid(id)) {
      throw new ApiError(page ? 404 : 400, page ? 'not_found' : 'validation_error', page ? 'Cihaz bulunamadı.' : 'Sayfa ölçüsü geçersiz.');
    }
    const device = await this.prisma.pushDevice.findUnique({ where: { id }, select: { id: true } });
    if (!device) {
      throw new ApiError(404, 'not_found', 'Cihaz bulunamadı.');
    }
    const where = { deviceId: id };
    const [total, rows] = await Promise.all([
      this.prisma.notificationDelivery.count({ where }),
      this.prisma.notificationDelivery.findMany({
        where,
        orderBy: { createdAt: 'desc' },
        skip: page.skip,
        take: page.limit,
        select: {
          id: true,
          status: true,
          attemptCount: true,
          lastErrorCode: true,
          lastErrorMessage: true,
          createdAt: true,
          sentAt: true,
          notification: { select: { id: true, type: true, title: true } },
        },
      }),
    ]);
    return {
      items: rows.map((row) => ({
        ...row,
        createdAt: row.createdAt.toISOString(),
        sentAt: row.sentAt?.toISOString() ?? null,
      })),
      page: page.page,
      limit: page.limit,
      total,
      hasNext: page.skip + rows.length < total,
    };
  }

  async history(actorId: string, query: Record<string, string | undefined>) {
    await this.assertRead(actorId);
    const page = adminPage(query.page, query.limit, 50);
    const filter = historyWhere(query);
    if (!page || !filter.ok) {
      throw new ApiError(400, 'validation_error', filter.ok ? 'Sayfa ölçüsü geçersiz.' : filter.message);
    }
    const where = filter.where as Prisma.NotificationWhereInput;
    const [total, rows] = await Promise.all([
      this.prisma.notification.count({ where }),
      this.prisma.notification.findMany({
        where,
        orderBy: { createdAt: 'desc' },
        skip: page.skip,
        take: page.limit,
        select: {
          id: true,
          createdAt: true,
          type: true,
          title: true,
          source: true,
          status: true,
          user: deviceUser,
          createdBy: { select: { id: true, displayName: true } },
        },
      }),
    ]);
    const grouped = rows.length === 0
      ? []
      : await this.prisma.notificationDelivery.groupBy({
        by: ['notificationId', 'status'],
        where: { notificationId: { in: rows.map((row) => row.id) } },
        _count: { _all: true },
      });
    return {
      items: rows.map((row) => {
        const counts = { sent: 0, retrying: 0, failed: 0 };
        for (const group of grouped) {
          if (group.notificationId !== row.id) {
            continue;
          }
          if (group.status === 'SENT') {
            counts.sent += group._count._all;
          } else if (group.status === 'FAILED') {
            counts.failed += group._count._all;
          } else {
            counts.retrying += group._count._all;
          }
        }
        return {
          id: row.id,
          createdAt: row.createdAt.toISOString(),
          type: row.type,
          title: row.title,
          source: row.source,
          status: row.status,
          user: row.user,
          createdBy: row.createdBy,
          ...counts,
        };
      }),
      page: page.page,
      limit: page.limit,
      total,
      hasNext: page.skip + rows.length < total,
    };
  }

  async send(actorId: string, key: string | undefined, dto: AdminSendDto): Promise<AdminSendResult> {
    await assertStaffPermission(this.prisma, actorId, 'notifications.send');
    const parsed = parseAdminSend(dto);
    const replayKey = idempotencyKey(key);
    if (!parsed.ok) {
      throw new ApiError(400, 'validation_error', parsed.message);
    }
    if (!replayKey) {
      throw new ApiError(400, 'validation_error', 'Idempotency-Key gerekli.');
    }
    const prior = await this.prisma.adminNotificationSend.findUnique({
      where: { actorId_idempotencyKey: { actorId, idempotencyKey: replayKey } },
    });
    if (prior) {
      return { ...(prior.result as AdminSendResult), idempotent: true };
    }
    const sent = await deliverAdminSend(this.prisma, this.notices, actorId, replayKey, parsed.value);
    try {
      await this.prisma.adminNotificationSend.create({
        data: { actorId, idempotencyKey: replayKey, result: sent },
      });
    } catch (error) {
      if (!isUnique(error)) {
        throw error;
      }
      const stored = await this.prisma.adminNotificationSend.findUnique({
        where: { actorId_idempotencyKey: { actorId, idempotencyKey: replayKey } },
      });
      if (stored) {
        return { ...(stored.result as AdminSendResult), idempotent: true };
      }
    }
    await this.prisma.auditLog.create({
      data: {
        actorId,
        action: 'notification_send',
        targetType: parsed.value.target.type,
        targetId: actorId,
        note: `${parsed.value.type} ${sent.targetDevices}`,
      },
    });
    return sent;
  }

  private async assertRead(actorId: string) {
    const snapshot = await loadAccess(this.prisma, actorId);
    if (!allows(snapshot, 'notifications.devices.view') && !allows(snapshot, 'notifications.send')) {
      throw new ApiError(403, 'forbidden', 'İçerik yetkisi yok. Sahte inceleyen kimliği açılmaz.');
    }
  }
}

function isUnique(error: unknown): boolean {
  return typeof error === 'object' && error !== null && 'code' in error && error.code === 'P2002';
}
