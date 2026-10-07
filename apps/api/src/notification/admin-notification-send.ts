import { ApiError } from '../common/api-error.js';
import type { Prisma } from '../generated/prisma/client.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { activeUserWhere, tallyDeliveries, userChunk, type AdminSendInput, type AdminSendResult } from './admin-notification.js';
import type { NotificationService } from './notification.service.js';

export async function deliverAdminSend(
  prisma: PrismaService,
  notices: NotificationService,
  actorId: string,
  replayKey: string,
  input: AdminSendInput,
): Promise<AdminSendResult> {
  const ids: string[] = [];
  let skipped = 0;
  let targetDevices = 0;
  const sendUser = async (userId: string, deviceIds: string[]) => {
    targetDevices += deviceIds.length;
    const result = await notices.publish({
      userId,
      type: input.type,
      title: input.title,
      body: input.body,
      deepLink: input.deepLink,
      referenceId: input.referenceId || replayKey,
      deduplicationKey: `admin:${replayKey}`,
      source: 'ADMIN',
      createdById: actorId,
      deviceIds,
    });
    if (result.created && result.id) {
      ids.push(result.id);
    } else {
      skipped += 1;
    }
  };
  if (input.target.type === 'PLATFORM' || input.target.type === 'ALL_ACTIVE') {
    const platform = input.target.type === 'PLATFORM' ? input.target.platform : null;
    let cursor: string | undefined;
    for (;;) {
      const users = await prisma.user.findMany({
        where: activeUserWhere(platform, cursor) as Prisma.UserWhereInput,
        orderBy: { id: 'asc' },
        take: userChunk,
        select: { id: true },
      });
      for (const user of users) {
        const devices = await prisma.pushDevice.findMany({
          where: { userId: user.id, isActive: true, ...(platform ? { platform } : {}) },
          select: { id: true },
        });
        if (devices.length > 0) {
          await sendUser(user.id, devices.map((device) => device.id));
        }
      }
      if (users.length < userChunk) {
        break;
      }
      cursor = users[users.length - 1]?.id;
    }
  } else {
    const groups = await fixedTargets(prisma, input.target);
    for (const group of groups) {
      await sendUser(group.userId, group.deviceIds);
    }
  }
  const grouped = ids.length === 0
    ? []
    : await prisma.notificationDelivery.groupBy({
      by: ['status', 'lastErrorCode', 'lastErrorMessage'],
      where: { notificationId: { in: ids } },
      _count: { _all: true },
    });
  const errors = new Map<string, number>();
  for (const row of grouped) {
    if (row.status === 'FAILED' && row.lastErrorCode) {
      errors.set(row.lastErrorCode, (errors.get(row.lastErrorCode) ?? 0) + row._count._all);
    }
  }
  return {
    targetDevices,
    notifications: ids.length,
    skipped,
    idempotent: false,
    ...tallyDeliveries(grouped.map((row) => ({
      status: row.status,
      code: row.lastErrorCode,
      message: row.lastErrorMessage,
      count: row._count._all,
    }))),
    errors: [...errors].map(([code, count]) => ({ code, count })),
  };
}

async function fixedTargets(
  prisma: PrismaService,
  target: { type: 'DEVICE'; deviceId: string } | { type: 'USER'; userId: string } | { type: 'SELECTED_DEVICES'; deviceIds: string[] },
) {
  if (target.type === 'DEVICE') {
    const row = await prisma.pushDevice.findUnique({ where: { id: target.deviceId }, select: { id: true, userId: true, isActive: true } });
    if (!row || !row.isActive) {
      throw new ApiError(400, 'validation_error', 'Cihaz bulunamadı veya aktif değil.');
    }
    return [{ userId: row.userId, deviceIds: [row.id] }];
  }
  if (target.type === 'USER') {
    const user = await prisma.user.findUnique({ where: { id: target.userId }, select: { id: true, status: true } });
    if (!user || user.status === 'deleted') {
      throw new ApiError(400, 'validation_error', 'Kullanıcı bulunamadı.');
    }
    const devices = await prisma.pushDevice.findMany({
      where: { userId: user.id, isActive: true },
      select: { id: true },
    });
    return [{ userId: user.id, deviceIds: devices.map((device) => device.id) }];
  }
  const rows = await prisma.pushDevice.findMany({
    where: { id: { in: target.deviceIds } },
    select: { id: true, userId: true, isActive: true },
  });
  if (rows.length !== target.deviceIds.length || rows.some((row) => !row.isActive)) {
    throw new ApiError(400, 'validation_error', 'Seçilen cihazlardan biri yok veya aktif değil.');
  }
  const grouped = new Map<string, string[]>();
  for (const row of rows) {
    grouped.set(row.userId, [...(grouped.get(row.userId) ?? []), row.id]);
  }
  return [...grouped.entries()].map(([userId, deviceIds]) => ({ userId, deviceIds }));
}
