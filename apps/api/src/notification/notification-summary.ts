import { istanbulParts } from '@yonababy/shared';
import type { PrismaService } from '../prisma/prisma.service.js';
import { fcmErrorClasses, mapFcmError, type FcmErrorClass } from './fcm-error-mapper.js';

const operationalCodes = new Set([
  'preference_disabled',
  'system_disabled',
  'retry_disabled',
  'device_inactive',
  'attempt_out_of_range',
]);

export function istanbulDayStart(now: Date): Date {
  const { date } = istanbulParts(now);
  const [year, month, day] = date.split('-').map(Number);
  return new Date(Date.UTC(year, month - 1, day, -3, 0, 0));
}

export function tallyErrorClasses(rows: { code: string | null; count: number }[]): Record<FcmErrorClass, number> {
  const totals = Object.fromEntries(fcmErrorClasses.map((name) => [name, 0])) as Record<FcmErrorClass, number>;
  for (const row of rows) {
    if (!row.code || operationalCodes.has(row.code)) {
      continue;
    }
    totals[mapFcmError(row.code, null).class] += row.count;
  }
  return totals;
}

export function deliveryRates(sent: number, failed: number): { successRate: number | null; failureRate: number | null } {
  const total = sent + failed;
  if (total === 0) {
    return { successRate: null, failureRate: null };
  }
  return {
    successRate: Math.round((sent / total) * 10_000) / 10_000,
    failureRate: Math.round((failed / total) * 10_000) / 10_000,
  };
}

export async function notificationSummary(prisma: PrismaService, now: Date) {
  const start = istanbulDayStart(now);
  const [notificationsToday, sent, retrying, failed, grouped, activeDevices, inactiveDevices, androidDevices, iosDevices] = await Promise.all([
    prisma.notification.count({ where: { createdAt: { gte: start } } }),
    prisma.notificationDelivery.count({ where: { status: 'SENT', sentAt: { gte: start } } }),
    prisma.notificationDelivery.count({ where: { status: 'RETRYING' } }),
    prisma.notificationDelivery.count({ where: { status: 'FAILED', updatedAt: { gte: start } } }),
    prisma.notificationDelivery.groupBy({
      by: ['lastErrorCode'],
      where: { status: 'FAILED', updatedAt: { gte: start } },
      _count: { _all: true },
    }),
    prisma.pushDevice.count({ where: { isActive: true } }),
    prisma.pushDevice.count({ where: { isActive: false } }),
    prisma.pushDevice.count({ where: { platform: 'ANDROID' } }),
    prisma.pushDevice.count({ where: { platform: 'IOS' } }),
  ]);
  const rows = grouped.map((row) => ({ code: row.lastErrorCode, count: row._count._all }));
  const errors = tallyErrorClasses(rows);
  return {
    notificationsToday,
    sent,
    retrying,
    failed,
    invalidTokens: errors.PERMANENT_TOKEN,
    activeDevices,
    inactiveDevices,
    androidDevices,
    iosDevices,
    ...deliveryRates(sent, failed),
    errors,
    configErrors: rows
      .filter((row) => row.code !== null && mapFcmError(row.code, null).class === 'CONFIG_ERROR')
      .map((row) => ({ code: row.code as string, count: row.count })),
  };
}
