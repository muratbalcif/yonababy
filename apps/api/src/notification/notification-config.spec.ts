import { ValidationPipe } from '@nestjs/common';
import { allows } from '@yonababy/shared';
import { describe, expect, it } from 'vitest';
import { ApiError } from '../common/api-error.js';
import { assertStaffPermission } from '../access/assert-staff.js';
import type { PrismaService } from '../prisma/prisma.service.js';
import { PatchNotificationConfigDto } from './dto/notification.dto.js';
import { mapFcmError } from './fcm-error-mapper.js';
import {
  ConfigCache,
  configChangeNote,
  defaultSystemValues,
  deliveryPolicy,
  pushGate,
  typeChangeNote,
  validateSystem,
  type SystemValues,
} from './notification-config.js';
import { NotificationConfigService } from './notification-config.service.js';
import { deliveryRates, tallyErrorClasses } from './notification-summary.js';

describe('notification admin config', () => {
  it('rejects attempt and delay values outside the safe range', () => {
    expect(validateSystem({ ...defaultSystemValues, maxAttempts: 0 })).toBeTruthy();
    expect(validateSystem({ ...defaultSystemValues, maxAttempts: 6 })).toBeTruthy();
    expect(validateSystem({ ...defaultSystemValues, maxAttempts: -1 })).toBeTruthy();
    expect(validateSystem({ ...defaultSystemValues, retryDelayFirstMinutes: 0 })).toBeTruthy();
    expect(validateSystem({ ...defaultSystemValues, retryDelaySecondMinutes: 1441 })).toBeTruthy();
    expect(validateSystem({ ...defaultSystemValues, quietHoursStart: '08:00', quietHoursEnd: '08:00' })).toBeTruthy();
    expect(validateSystem({ ...defaultSystemValues, spouseInviteDelayHours: 0 })).toBeTruthy();
    expect(validateSystem({ ...defaultSystemValues, spouseInviteDelayHours: 169 })).toBeTruthy();
    expect(validateSystem({ ...defaultSystemValues, spouseInviteDelayHours: 24 })).toBeNull();
    expect(validateSystem({ ...defaultSystemValues, maxAttempts: 4, retryDelayFirstMinutes: 8 })).toBeNull();
  });

  it('records only changed fields and drops the cache', () => {
    expect(configChangeNote(defaultSystemValues, { ...defaultSystemValues, maxAttempts: 4 })).toBe('maxAttempts 3 → 4');
    expect(configChangeNote(defaultSystemValues, { ...defaultSystemValues, retryDelayFirstMinutes: 8, retryDelaySecondMinutes: 40 }))
      .toBe('retryDelayFirstMinutes 5 → 8; retryDelaySecondMinutes 30 → 40');
    expect(typeChangeNote('DAILY_CONTENT', true, false)).toBe('DAILY_CONTENT enabled → disabled');
    expect(typeChangeNote('CARE', true, true)).toBeNull();
    const cache = new ConfigCache<number>(1_000);
    cache.set(0, 1);
    expect(cache.get(999)).toBe(1);
    expect(cache.get(1_000)).toBeNull();
    cache.set(1_000, 2);
    cache.clear();
    expect(cache.get(1_500)).toBeNull();
  });

  it('requires both the admin type and the user preference before an ordinary send', () => {
    const base = { type: 'DAILY_CONTENT', systemTypeEnabled: true, systemPushEnabled: true, userTypeEnabled: true, userPushEnabled: true };
    expect(pushGate(base)).toBe('send');
    expect(pushGate({ ...base, userTypeEnabled: false })).toBe('preference_disabled');
    expect(pushGate({ ...base, userPushEnabled: false })).toBe('preference_disabled');
    expect(pushGate({ ...base, systemTypeEnabled: false })).toBe('system_disabled');
    expect(pushGate({ ...base, systemPushEnabled: false })).toBe('system_disabled');
    expect(pushGate({ ...base, type: 'SECURITY', systemPushEnabled: false, userTypeEnabled: false, userPushEnabled: false })).toBe('send');
    expect(pushGate({ ...base, type: 'SECURITY', systemTypeEnabled: false })).toBe('system_disabled');
    expect(pushGate({ ...base, type: 'ACCOUNT', systemTypeEnabled: false })).toBe('system_disabled');
  });

  it('counts FCM classes without treating a closed preference as an unknown Firebase error', () => {
    const errors = tallyErrorClasses([
      { code: 'messaging/registration-token-not-registered', count: 1 },
      { code: 'messaging/invalid-payload', count: 2 },
      { code: 'messaging/server-unavailable', count: 3 },
      { code: 'messaging/mismatched-credential', count: 4 },
      { code: 'messaging/not-a-documented-code', count: 5 },
      { code: 'preference_disabled', count: 9 },
    ]);
    expect(errors).toMatchObject({
      PERMANENT_TOKEN: 1,
      PERMANENT_REQUEST: 2,
      TEMPORARY: 3,
      CONFIG_ERROR: 4,
      UNKNOWN: 5,
    });
    expect(mapFcmError('preference_disabled', null).class).toBe('UNKNOWN');
    expect(deliveryRates(96, 4)).toEqual({ successRate: 0.96, failureRate: 0.04 });
    expect(deliveryRates(0, 0)).toEqual({ successRate: null, failureRate: null });
  });

  it('applies a saved attempt cap on the next read and writes an audit note', async () => {
    const world = harness(['notifications.config.manage']);
    const service = new NotificationConfigService(world.prisma);
    expect((await service.current(1_000)).maxAttempts).toBe(3);
    await service.updateSystem('admin-1', { maxAttempts: 4, retryDelayFirstMinutes: 8, retryDelaySecondMinutes: 40 });
    const next = await service.current(1_500);
    expect(next.maxAttempts).toBe(4);
    expect(deliveryPolicy(next)).toMatchObject({ delayFirstMs: 8 * 60_000, delaySecondMs: 40 * 60_000, maxAttempts: 4 });
    expect(world.audits[0]).toMatchObject({
      actorId: 'admin-1',
      action: 'notification.config_updated',
      targetType: 'notification_config',
    });
    expect(world.audits[0]?.note).toContain('maxAttempts 3 → 4');
    expect(world.audits[0]?.note).toContain('retryDelayFirstMinutes 5 → 8');
    await service.updateType('admin-1', 'DAILY_CONTENT', false);
    expect((await service.current(2_000)).types.DAILY_CONTENT).toBe(false);
    expect(world.audits.at(-1)?.note).toBe('DAILY_CONTENT enabled → disabled');
    expect((await code(service.updateSystem('admin-1', { maxAttempts: 9 }))).code).toBe('validation_error');
    expect((await code(service.updateSystem('admin-1', { quietHoursStart: '09:00', quietHoursEnd: '09:00' }))).code).toBe('validation_error');
  });

  it('returns 403 when the admin permission is missing', async () => {
    const world = harness([]);
    const service = new NotificationConfigService(world.prisma);
    expect((await code(service.view('user-1'))).code).toBe('forbidden');
    expect((await code(service.summary('user-1'))).code).toBe('forbidden');
    expect((await code(assertStaffPermission(world.prisma, 'user-1', 'notifications.config.manage'))).status).toBe(403);
    expect(allows({ direct: ['notifications.config.manage'], roleKeys: [], granted: [] }, 'notifications.config.view')).toBe(true);
    expect(allows({ direct: [], roleKeys: [], granted: [] }, 'notifications.config.view')).toBe(false);
    expect(world.audits).toHaveLength(0);
  });

  it('refuses an error-mapping override in the config body', async () => {
    const pipe = new ValidationPipe({ whitelist: true, forbidNonWhitelisted: true, transform: true });
    const meta = { type: 'body' as const, metatype: PatchNotificationConfigDto };
    await expect(pipe.transform({ maxAttempts: 0 }, meta)).rejects.toBeTruthy();
    await expect(pipe.transform({ maxAttempts: 6 }, meta)).rejects.toBeTruthy();
    await expect(pipe.transform({ retryInvalidToken: true }, meta)).rejects.toBeTruthy();
    await expect(pipe.transform({ deactivateInvalidToken: false }, meta)).rejects.toBeTruthy();
    await expect(pipe.transform({ maxAttempts: 4 }, meta)).resolves.toMatchObject({ maxAttempts: 4 });
  });
});

function harness(granted: string[]) {
  let system: (SystemValues & { id: string }) | null = null;
  const types = new Map<string, boolean>();
  const audits: Array<{ actorId: string; action: string; targetType: string; note: string | null }> = [];
  const prisma = {
    staffPermission: { findMany: async () => granted.map((permission) => ({ permission })) },
    userRole: { findMany: async () => [] },
    notificationSystemConfig: {
      findUnique: async () => system,
      upsert: async (input: { create: SystemValues & { id: string }; update: SystemValues }) => {
        system = { ...input.create, ...input.update };
        return system;
      },
    },
    notificationTypeConfig: {
      findMany: async () => [...types].map(([type, enabled]) => ({ type, enabled })),
      upsert: async (input: { where: { type: string }; create: { enabled: boolean }; update: { enabled: boolean } }) => {
        types.set(input.where.type, input.update.enabled);
        return { type: input.where.type, enabled: input.update.enabled };
      },
    },
    auditLog: {
      create: async (input: { data: { actorId: string; action: string; targetType: string; note: string | null } }) => {
        audits.push(input.data);
      },
    },
  };
  return { prisma: prisma as unknown as PrismaService, audits };
}

async function code(promise: Promise<unknown>): Promise<{ code: string; status: number }> {
  try {
    await promise;
    return { code: '', status: 200 };
  } catch (error) {
    expect(error).toBeInstanceOf(ApiError);
    const failure = error as ApiError;
    return { ...(failure.getResponse() as { code: string }), status: failure.getStatus() };
  }
}
