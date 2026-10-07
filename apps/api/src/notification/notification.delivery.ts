import { Logger } from '@nestjs/common';
import type { PrismaService } from '../prisma/prisma.service.js';
import { deliveryLog, deliveryPatch, maxDeliveryAttempts, pairByIndex, recoverStaleSending, staleSendingMs } from './delivery-attempt.js';
import type { PushProvider } from './push-provider.js';

const logger = new Logger('NotificationDelivery');
const batchSize = 100;
const maxBatches = 5;

type NoticeSend = {
  id: string;
  title: string;
  body: string;
  deepLink: string;
  type: string;
  referenceId: string;
};

type DeviceSend = { id: string; token: string; isActive: boolean };

export async function sendNewDeliveries(
  prisma: PrismaService,
  outbound: PushProvider,
  notice: NoticeSend,
  devices: DeviceSend[],
  now = new Date(),
): Promise<'sent' | 'failed'> {
  const existing = await prisma.notificationDelivery.count({ where: { notificationId: notice.id } });
  if (existing > 0) {
    return 'sent';
  }
  let created: { id: string; deviceId: string | null }[];
  try {
    created = await prisma.notificationDelivery.createManyAndReturn({
      data: devices.map((device) => ({
        notificationId: notice.id,
        deviceId: device.id,
        status: 'PENDING',
        provider: 'FCM',
        attemptCount: 0,
      })),
      select: { id: true, deviceId: true },
    });
  } catch (error) {
    if (isUnique(error)) {
      return 'sent';
    }
    throw error;
  }
  const claimed: { id: string; deviceId: string; token: string }[] = [];
  for (const row of created) {
    const device = devices.find((item) => item.id === row.deviceId);
    if (!device || !row.deviceId) {
      continue;
    }
    const taken = await prisma.notificationDelivery.updateMany({
      where: { id: row.id, status: 'PENDING', attemptCount: 0 },
      data: { status: 'SENDING', attemptCount: 1 },
    });
    if (taken.count === 1) {
      claimed.push({ id: row.id, deviceId: row.deviceId, token: device.token });
    }
  }
  const results = await outbound.send(
    claimed.map((row) => row.token),
    {
      title: notice.title,
      body: notice.body,
      link: notice.deepLink,
      type: notice.type,
      notificationId: notice.id,
      referenceId: notice.referenceId,
    },
  );
  let opened = false;
  for (const { item: row, result } of pairByIndex(claimed, results)) {
    const patch = deliveryPatch({
      ok: result?.ok === true,
      code: result?.errorCode ?? 'fcm_failed',
      message: result?.error ?? null,
      messageId: result?.id ?? null,
      attemptCount: 1,
      now,
      token: row.token,
    });
    if (!patch) {
      continue;
    }
    const saved = await prisma.notificationDelivery.updateMany({
      where: { id: row.id, status: 'SENDING', attemptCount: 1 },
      data: {
        status: patch.status,
        attemptCount: patch.attemptCount,
        nextRetryAt: patch.nextRetryAt,
        providerMessageId: patch.providerMessageId,
        lastErrorCode: patch.lastErrorCode,
        lastErrorMessage: patch.lastErrorMessage,
        sentAt: patch.sentAt,
      },
    });
    if (saved.count !== 1) {
      continue;
    }
    if (patch.deactivateDevice) {
      await prisma.pushDevice.update({ where: { id: row.deviceId }, data: { isActive: false } });
    }
    if (patch.status === 'SENT' || patch.status === 'RETRYING') {
      opened = true;
    }
    logger.log(deliveryLog({
      notificationId: notice.id,
      deliveryId: row.id,
      deviceId: row.deviceId,
      attemptCount: patch.attemptCount,
      status: patch.status,
      fcmErrorCode: patch.lastErrorCode,
      deactivateDevice: patch.deactivateDevice,
    }));
  }
  return opened ? 'sent' : 'failed';
}

export async function retryDueDeliveries(prisma: PrismaService, outbound: PushProvider, now = new Date()): Promise<number> {
  await releaseStaleSending(prisma, now);
  let handled = 0;
  for (let batch = 0; batch < maxBatches; batch += 1) {
    const due = await prisma.notificationDelivery.findMany({
      where: { status: 'RETRYING', nextRetryAt: { lte: now } },
      orderBy: { nextRetryAt: 'asc' },
      take: batchSize,
      include: { notification: true, device: true },
    });
    if (due.length === 0) {
      break;
    }
    for (const row of due) {
      if (!row.device?.isActive) {
        await prisma.notificationDelivery.updateMany({
          where: { id: row.id, status: 'RETRYING' },
          data: { status: 'FAILED', nextRetryAt: null, lastErrorCode: 'device_inactive', lastErrorMessage: null },
        });
        continue;
      }
      const claimed = await prisma.notificationDelivery.updateMany({
        where: { id: row.id, status: 'RETRYING', nextRetryAt: { lte: now }, attemptCount: { lt: maxDeliveryAttempts } },
        data: { status: 'SENDING', attemptCount: { increment: 1 } },
      });
      if (claimed.count !== 1) {
        await prisma.notificationDelivery.updateMany({
          where: { id: row.id, status: 'RETRYING', attemptCount: { gte: maxDeliveryAttempts } },
          data: { status: 'FAILED', nextRetryAt: null },
        });
        continue;
      }
      const owned = await prisma.notificationDelivery.findUnique({ where: { id: row.id } });
      if (!owned || owned.status !== 'SENDING' || owned.attemptCount > maxDeliveryAttempts) {
        continue;
      }
      handled += 1;
      const [result] = await outbound.send([row.device.token], {
        title: row.notification.title,
        body: row.notification.body,
        link: row.notification.deepLink,
        type: row.notification.type,
        notificationId: row.notificationId,
        referenceId: row.notification.referenceId,
      });
      const patch = deliveryPatch({
        ok: result?.ok === true,
        code: result?.errorCode ?? 'fcm_failed',
        message: result?.error ?? null,
        messageId: result?.id ?? null,
        attemptCount: owned.attemptCount,
        now,
        token: row.device.token,
      });
      if (!patch) {
        await prisma.notificationDelivery.updateMany({
          where: { id: row.id, status: 'SENDING' },
          data: { status: 'FAILED', nextRetryAt: null, lastErrorCode: 'attempt_out_of_range' },
        });
        continue;
      }
      const saved = await prisma.notificationDelivery.updateMany({
        where: { id: row.id, status: 'SENDING', updatedAt: owned.updatedAt },
        data: {
          status: patch.status,
          attemptCount: patch.attemptCount,
          nextRetryAt: patch.nextRetryAt,
          providerMessageId: patch.providerMessageId,
          lastErrorCode: patch.lastErrorCode,
          lastErrorMessage: patch.lastErrorMessage,
          sentAt: patch.sentAt,
        },
      });
      if (saved.count !== 1) {
        continue;
      }
      if (patch.deactivateDevice) {
        await prisma.pushDevice.update({ where: { id: row.device.id }, data: { isActive: false } });
      }
      if (patch.status === 'SENT') {
        await prisma.notification.update({ where: { id: row.notificationId }, data: { status: 'sent', sentAt: now } });
      }
      logger.log(deliveryLog({
        notificationId: row.notificationId,
        deliveryId: row.id,
        deviceId: row.deviceId,
        attemptCount: patch.attemptCount,
        status: patch.status,
        fcmErrorCode: patch.lastErrorCode,
        deactivateDevice: patch.deactivateDevice,
      }));
    }
    if (due.length < batchSize) {
      break;
    }
  }
  return handled;
}

async function releaseStaleSending(prisma: PrismaService, now: Date): Promise<void> {
  const staleBefore = new Date(now.getTime() - staleSendingMs);
  const stale = await prisma.notificationDelivery.findMany({
    where: { status: 'SENDING', updatedAt: { lt: staleBefore } },
    select: { id: true, attemptCount: true },
    take: batchSize,
  });
  for (const row of stale) {
    const next = recoverStaleSending(row.attemptCount, now);
    await prisma.notificationDelivery.updateMany({
      where: { id: row.id, status: 'SENDING', updatedAt: { lt: staleBefore } },
      data: { status: next.status, nextRetryAt: next.nextRetryAt },
    });
  }
}

function isUnique(error: unknown): boolean {
  return typeof error === 'object' && error !== null && 'code' in error && error.code === 'P2002';
}
