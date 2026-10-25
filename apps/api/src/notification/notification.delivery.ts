import { Logger } from '@nestjs/common';
import type { PrismaService } from '../prisma/prisma.service.js';
import { deliveryLog, deliveryPatch, pairByIndex, recoverStaleSending, staleSendingMs, type DeliveryPatch, type DeliveryPolicy, defaultDeliveryPolicy } from './delivery-attempt.js';
import type { PushGate } from './notification-config.js';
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

export type RetryDecision = (input: { userId: string; type: string }) => Promise<PushGate>;

export async function sendNewDeliveries(
  prisma: PrismaService,
  outbound: PushProvider,
  notice: NoticeSend,
  devices: DeviceSend[],
  now = new Date(),
  policy: DeliveryPolicy = defaultDeliveryPolicy,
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
      policy,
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
    writeDeliveryLog(notice.id, row.id, row.deviceId, patch);
  }
  return opened ? 'sent' : 'failed';
}

export async function retryDueDeliveries(
  prisma: PrismaService,
  outbound: PushProvider,
  now = new Date(),
  policy: DeliveryPolicy = defaultDeliveryPolicy,
  allow?: RetryDecision,
): Promise<number> {
  await releaseStaleSending(prisma, now, policy.maxAttempts);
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
      if (!policy.retryEnabled) {
        await closeRetry(prisma, row.id, 'retry_disabled');
        continue;
      }
      const gate = allow ? await allow({ userId: row.notification.userId, type: row.notification.type }) : 'send';
      if (gate !== 'send') {
        await closeRetry(prisma, row.id, gate);
        continue;
      }
      if (!row.device?.isActive) {
        await closeRetry(prisma, row.id, 'device_inactive');
        continue;
      }
      const claimed = await prisma.notificationDelivery.updateMany({
        where: { id: row.id, status: 'RETRYING', nextRetryAt: { lte: now }, attemptCount: { lt: policy.maxAttempts } },
        data: { status: 'SENDING', attemptCount: { increment: 1 } },
      });
      if (claimed.count !== 1) {
        await prisma.notificationDelivery.updateMany({
          where: { id: row.id, status: 'RETRYING', attemptCount: { gte: policy.maxAttempts } },
          data: { status: 'FAILED', nextRetryAt: null },
        });
        continue;
      }
      const owned = await prisma.notificationDelivery.findUnique({ where: { id: row.id } });
      if (!owned || owned.status !== 'SENDING' || owned.attemptCount > policy.maxAttempts) {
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
        policy,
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
      writeDeliveryLog(row.notificationId, row.id, row.deviceId, patch);
    }
    if (due.length < batchSize) {
      break;
    }
  }
  return handled;
}

async function closeRetry(prisma: PrismaService, id: string, code: string): Promise<void> {
  await prisma.notificationDelivery.updateMany({
    where: { id, status: 'RETRYING' },
    data: { status: 'FAILED', nextRetryAt: null, lastErrorCode: code, lastErrorMessage: null },
  });
}

function writeDeliveryLog(notificationId: string, deliveryId: string, deviceId: string | null, patch: DeliveryPatch): void {
  const line = deliveryLog({
    notificationId,
    deliveryId,
    deviceId,
    attemptCount: patch.attemptCount,
    status: patch.status,
    fcmErrorCode: patch.lastErrorCode,
    fcmErrorClass: patch.errorClass,
    deactivateDevice: patch.deactivateDevice,
  });
  if (patch.errorClass === 'CONFIG_ERROR') {
    logger.error(line);
    return;
  }
  if (patch.errorClass === 'UNKNOWN') {
    logger.warn(line);
    return;
  }
  logger.log(line);
}

async function releaseStaleSending(prisma: PrismaService, now: Date, maxAttempts: number): Promise<void> {
  const staleBefore = new Date(now.getTime() - staleSendingMs);
  const stale = await prisma.notificationDelivery.findMany({
    where: { status: 'SENDING', updatedAt: { lt: staleBefore } },
    select: { id: true, attemptCount: true },
    take: batchSize,
  });
  for (const row of stale) {
    const next = recoverStaleSending(row.attemptCount, now, maxAttempts);
    await prisma.notificationDelivery.updateMany({
      where: { id: row.id, status: 'SENDING', updatedAt: { lt: staleBefore } },
      data: { status: next.status, nextRetryAt: next.nextRetryAt },
    });
  }
}

function isUnique(error: unknown): boolean {
  return typeof error === 'object' && error !== null && 'code' in error && error.code === 'P2002';
}
