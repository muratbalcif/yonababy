import { ValidationPipe } from '@nestjs/common';
import { allows } from '@yonababy/shared';
import { describe, expect, it } from 'vitest';
import { ApiError } from '../common/api-error.js';
import type { PrismaService } from '../prisma/prisma.service.js';
import {
  activeUserWhere,
  adminPage,
  deviceListWhere,
  historyWhere,
  idempotencyKey,
  maskDeviceToken,
  parseAdminSend,
  tallyDeliveries,
  userChunk,
} from './admin-notification.js';
import { AdminNotificationService } from './admin-notification.service.js';
import { AdminSendDto } from './dto/notification.dto.js';
import type { NotificationService } from './notification.service.js';

const deviceId = '11111111-1111-4111-8111-111111111111';
const otherDevice = '33333333-3333-4333-8333-333333333333';
const userId = '22222222-2222-4222-8222-222222222222';
const actorId = '44444444-4444-4444-8444-444444444444';

const sendBody = {
  type: 'DAILY_CONTENT' as const,
  title: 'Bugün',
  body: 'Kısa bir not.',
  deepLink: 'nur://home',
  referenceId: '123',
  target: { type: 'DEVICE' as const, deviceId },
};

describe('admin notification contract', () => {
  it('pages devices and rejects an oversized page', () => {
    expect(adminPage(undefined, undefined, 100)).toEqual({ page: 1, limit: 20, skip: 0 });
    expect(adminPage('2', '20', 100)).toEqual({ page: 2, limit: 20, skip: 20 });
    expect(adminPage('1', '100', 100)?.limit).toBe(100);
    expect(adminPage('1', '101', 100)).toBeNull();
  });

  it('filters platform, activity, user and installation search', () => {
    const active = deviceListWhere({ platform: 'ANDROID', isActive: 'true', userId, search: 'murat', installationId: 'install-1' });
    expect(active.ok).toBe(true);
    if (active.ok) {
      expect(active.where).toMatchObject({
        platform: 'ANDROID',
        isActive: true,
        userId,
        installationId: { contains: 'install-1', mode: 'insensitive' },
      });
      expect(active.where.OR).toBeTruthy();
    }
    expect(deviceListWhere({ platform: 'WEB' }).ok).toBe(false);
    expect(deviceListWhere({ isActive: 'maybe' }).ok).toBe(false);
    const seen = deviceListWhere({ lastSeenFrom: '2026-10-01', lastSeenTo: '2026-10-07' });
    expect(seen.ok).toBe(true);
  });

  it('masks a token and never returns the middle', () => {
    expect(maskDeviceToken('abc123456789xyz789')).toBe('abc123...xyz789');
    expect(maskDeviceToken('short')).toBe('••••••••');
    expect(maskDeviceToken('abc123456789xyz789').includes('456789')).toBe(false);
  });

  it('accepts a canonical link and rejects foreign schemes', () => {
    expect(parseAdminSend(sendBody).ok).toBe(true);
    for (const deepLink of ['https://evil.test', 'http://evil.test', 'javascript:alert(1)', 'file:///tmp', 'intent://open', 'nur://unknown', 'nur://care']) {
      expect(parseAdminSend({ ...sendBody, deepLink }).ok).toBe(false);
    }
    expect(parseAdminSend({ ...sendBody, deepLink: 'nur://care/123' }).ok).toBe(true);
    expect(parseAdminSend({ ...sendBody, deepLink: 'nur://pregnancy/week/22' }).ok).toBe(true);
    expect(parseAdminSend({ ...sendBody, type: 'NOT_A_TYPE' }).ok).toBe(false);
    expect(parseAdminSend({ ...sendBody, target: { type: 'ALL_ACTIVE' } }).ok).toBe(false);
    expect(parseAdminSend({ ...sendBody, confirmAllActive: true, target: { type: 'ALL_ACTIVE' } }).ok).toBe(true);
    expect(parseAdminSend({ ...sendBody, target: { type: 'PLATFORM', platform: 'IOS' } }).ok).toBe(true);
    expect(idempotencyKey('short')).toBeNull();
    expect(idempotencyKey('idem-key-1')).toBe('idem-key-1');
  });

  it('keeps an iOS filter on the server query', () => {
    expect(activeUserWhere('IOS')).toMatchObject({
      pushDevices: { some: { isActive: true, platform: 'IOS' } },
    });
    expect(activeUserWhere(null, userId)).toMatchObject({ id: { gt: userId } });
    expect(userChunk).toBe(100);
  });

  it('filters history and maps delivery classes', () => {
    const history = historyWhere({ type: 'SYSTEM', source: 'ADMIN', status: 'sent', adminId: actorId });
    expect(history.ok).toBe(true);
    expect(tallyDeliveries([
      { status: 'SENT', code: null, count: 96 },
      { status: 'RETRYING', code: 'messaging/server-unavailable', count: 3 },
      { status: 'FAILED', code: 'messaging/registration-token-not-registered', count: 1 },
      { status: 'FAILED', code: 'messaging/invalid-payload', count: 2 },
      { status: 'FAILED', code: 'messaging/invalid-argument', message: 'The registration token is not a valid FCM registration token', count: 1 },
    ])).toEqual({
      accepted: 96,
      retrying: 3,
      failed: 4,
      invalidTokens: 2,
      temporaryErrors: 3,
      permanentErrors: 2,
    });
  });

  it('refuses an fcm token field on the send body', async () => {
    const pipe = new ValidationPipe({ whitelist: true, forbidNonWhitelisted: true, transform: true });
    await expect(pipe.transform({ ...sendBody, fcmToken: 'secret-token-value' }, { type: 'body', metatype: AdminSendDto })).rejects.toThrow();
  });
});

describe('admin notification send', () => {
  it('hides devices and send from an admin without those permissions', async () => {
    const service = harness(null);
    expect(await failureStatus(service.devices(actorId, {}))).toBe(403);
    expect(await failureStatus(service.send(actorId, 'idem-key-1', sendBody))).toBe(403);
    expect(await failureStatus(service.history(actorId, {}))).toBe(403);
  });

  it('does not imply send from device view', () => {
    const view = { direct: ['notifications.devices.view'], roleKeys: [], granted: [] };
    expect(allows(view, 'notifications.devices.view')).toBe(true);
    expect(allows(view, 'notifications.send')).toBe(false);
    expect(allows({ direct: ['notifications.config.manage'], roleKeys: [], granted: [] }, 'notifications.send')).toBe(false);
  });

  it('sends one active device through the notification pipeline', async () => {
    const published: Array<{ source?: string; deviceIds?: string[]; deduplicationKey?: string }> = [];
    const audits: Array<{ action: string; note: string | null }> = [];
    const service = harness('notifications.send', {
      publish: async (draft) => {
        published.push(draft);
        return { created: true, id: 'notice-1' };
      },
      audits,
      device: { id: deviceId, userId, isActive: true },
      deliveries: [{ status: 'SENT', lastErrorCode: null, _count: { _all: 1 } }],
    });
    const result = await service.send(actorId, 'idem-key-1', sendBody);
    expect(published).toEqual([expect.objectContaining({ source: 'ADMIN', deviceIds: [deviceId], createdById: actorId })]);
    expect(result).toMatchObject({ targetDevices: 1, notifications: 1, accepted: 1, idempotent: false });
    expect(audits[0]?.action).toBe('notification_send');
    expect(audits[0]?.note).not.toContain('token');
  });

  it('rejects an inactive or unknown device', async () => {
    const service = harness('notifications.send', { device: { id: deviceId, userId, isActive: false } });
    await expect(service.send(actorId, 'idem-key-1', sendBody)).rejects.toBeInstanceOf(ApiError);
    const missing = harness('notifications.send', { device: null });
    expect(await failureStatus(missing.send(actorId, 'idem-key-1', sendBody))).toBe(400);
  });

  it('fans one notification out to each active device of a user', async () => {
    const published: string[][] = [];
    const service = harness('notifications.send', {
      user: { id: userId, status: 'active' },
      devices: [{ id: deviceId }, { id: otherDevice }],
      publish: async (draft) => {
        published.push(draft.deviceIds ?? []);
        return { created: true, id: 'notice-user' };
      },
    });
    await service.send(actorId, 'idem-key-1', { ...sendBody, target: { type: 'USER', userId } });
    expect(published).toEqual([[deviceId, otherDevice]]);
  });

  it('groups selected devices by user and rejects an inactive one', async () => {
    const published: string[][] = [];
    const service = harness('notifications.send', {
      devices: [
        { id: deviceId, userId, isActive: true },
        { id: otherDevice, userId: actorId, isActive: true },
      ],
      publish: async (draft) => {
        published.push(draft.deviceIds ?? []);
        return { created: true, id: draft.userId };
      },
    });
    await service.send(actorId, 'idem-key-1', {
      ...sendBody,
      target: { type: 'SELECTED_DEVICES', deviceIds: [deviceId, otherDevice] },
    });
    expect(published).toHaveLength(2);
    const inactive = harness('notifications.send', {
      devices: [{ id: deviceId, userId, isActive: false }],
    });
    await expect(inactive.send(actorId, 'idem-key-1', {
      ...sendBody,
      target: { type: 'SELECTED_DEVICES', deviceIds: [deviceId] },
    })).rejects.toBeInstanceOf(ApiError);
    expect(await failureStatus(inactive.send(actorId, 'idem-key-1', {
      ...sendBody,
      target: { type: 'SELECTED_DEVICES', deviceIds: [deviceId] },
    }))).toBe(400);
  });

  it('refilters Android and iOS on the server and chunks every active user', async () => {
    const queries: unknown[] = [];
    let calls = 0;
    const service = harness('notifications.send', {
      onUsers: (where) => {
        queries.push(where);
        calls += 1;
        if (calls === 1) {
          return Array.from({ length: userChunk }, (_, index) => ({ id: `user-${index}` }));
        }
        return [{ id: 'user-last' }];
      },
      devices: [{ id: deviceId }],
      publish: async () => ({ created: true, id: 'notice' }),
    });
    await service.send(actorId, 'idem-key-1', { ...sendBody, target: { type: 'PLATFORM', platform: 'ANDROID' } });
    expect(calls).toBe(2);
    expect(queries[0]).toMatchObject({ pushDevices: { some: { isActive: true, platform: 'ANDROID' } } });
    const ios = harness('notifications.send', {
      onUsers: (where) => {
        queries.push(where);
        return [];
      },
    });
    await ios.send(actorId, 'idem-key-2', { ...sendBody, target: { type: 'PLATFORM', platform: 'IOS' } });
    expect(queries.at(-1)).toMatchObject({ pushDevices: { some: { platform: 'IOS' } } });
  });

  it('requires confirmation before every active device and replays the same key', async () => {
    const service = harness('notifications.send');
    expect(await failureStatus(service.send(actorId, 'idem-key-1', { ...sendBody, target: { type: 'ALL_ACTIVE' } }))).toBe(400);
    const stored = { targetDevices: 4, notifications: 4, accepted: 4, retrying: 0, failed: 0, skipped: 0, invalidTokens: 0, temporaryErrors: 0, permanentErrors: 0, idempotent: false };
    let publishes = 0;
    const replay = harness('notifications.send', {
      prior: stored,
      publish: async () => {
        publishes += 1;
        return { created: true, id: 'again' };
      },
    });
    const result = await replay.send(actorId, 'idem-key-1', { ...sendBody, confirmAllActive: true, target: { type: 'ALL_ACTIVE' } });
    expect(result.idempotent).toBe(true);
    expect(publishes).toBe(0);
    expect(result.targetDevices).toBe(4);
  });

  it('lists a device without its token and pages history', async () => {
    const service = harness('notifications.devices.view', {
      list: [{
        id: deviceId,
        installationId: 'install-1',
        platform: 'ANDROID',
        isActive: true,
        lastSeenAt: new Date('2026-10-07T08:00:00Z'),
        createdAt: new Date('2026-10-01T08:00:00Z'),
        updatedAt: new Date('2026-10-07T08:00:00Z'),
        user: { id: userId, displayName: 'Murat', email: 'murat@example.com' },
      }],
    });
    const page = await service.devices(actorId, { platform: 'IOS', isActive: 'false', page: '1', limit: '20' });
    expect(page.items[0]).not.toHaveProperty('token');
    expect(page.limit).toBe(20);
    expect(page.hasNext).toBe(false);
    const detail = harness('notifications.devices.view', {
      detail: {
        id: deviceId,
        installationId: 'install-1',
        platform: 'IOS',
        isActive: true,
        token: 'abc123456789xyz789',
        lastSeenAt: new Date('2026-10-07T08:00:00Z'),
        createdAt: new Date('2026-10-01T08:00:00Z'),
        updatedAt: new Date('2026-10-07T08:00:00Z'),
        user: { id: userId, displayName: 'Zeynep', email: 'zeynep@example.com' },
      },
    });
    const row = await detail.device(actorId, deviceId);
    expect(row.tokenMasked).toBe('abc123...xyz789');
    expect(row).not.toHaveProperty('token');
    const past = harness('notifications.send', {
      notices: [{
        id: 'notice-1',
        createdAt: new Date('2026-10-07T08:00:00Z'),
        type: 'SYSTEM',
        title: 'Bugün',
        source: 'ADMIN',
        status: 'sent',
        user: { id: userId, displayName: 'Murat', email: null },
        createdBy: { id: actorId, displayName: 'Admin' },
      }],
      historyGroups: [{ notificationId: 'notice-1', status: 'SENT', _count: { _all: 2 } }],
    });
    const history = await past.history(actorId, { source: 'ADMIN' });
    expect(history.items[0]).toMatchObject({ source: 'ADMIN', sent: 2, createdBy: { id: actorId } });
  });
});

async function failureStatus(promise: Promise<unknown>): Promise<number> {
  try {
    await promise;
    return 200;
  } catch (error) {
    return error instanceof ApiError ? error.getStatus() : 0;
  }
}

function harness(permission: string | null, options: Harness = {}) {
  const prisma = {
    staffPermission: { findMany: async () => (permission ? [{ permission }] : []) },
    userRole: { findMany: async () => [] },
    pushDevice: {
      count: async () => options.list?.length ?? 0,
      findMany: async (args: { where?: { id?: { in?: string[] }; userId?: string } }) => {
        if (args.where?.id?.in) {
          return options.devices ?? [];
        }
        if (args.where?.userId) {
          return options.devices ?? [];
        }
        return options.list ?? [];
      },
      findUnique: async () => options.detail ?? options.device ?? null,
    },
    user: {
      findMany: async (args: { where?: unknown }) => options.onUsers?.(args.where) ?? [],
      findUnique: async () => options.user ?? null,
    },
    notification: {
      count: async () => options.notices?.length ?? 0,
      findMany: async () => options.notices ?? [],
    },
    notificationDelivery: {
      count: async () => 0,
      findMany: async () => [],
      groupBy: async (args: { by: string[] }) => {
        if (args.by.includes('notificationId')) {
          return options.historyGroups ?? [];
        }
        return (options.deliveries ?? []).map((row) => ({ status: row.status, lastErrorCode: row.lastErrorCode, lastErrorMessage: null, _count: row._count }));
      },
    },
    adminNotificationSend: {
      findUnique: async () => (options.prior ? { result: options.prior } : null),
      create: async () => ({ id: 'send-1' }),
    },
    auditLog: {
      create: async (args: { data: { action: string; note: string | null } }) => {
        options.audits?.push(args.data);
        return args.data;
      },
    },
  };
  const notices = {
    publish: options.publish ?? (async () => ({ created: true, id: 'notice' })),
  };
  return new AdminNotificationService(prisma as unknown as PrismaService, notices as unknown as NotificationService);
}

type Harness = {
  publish?: (draft: { source?: string; deviceIds?: string[]; createdById?: string; userId: string; deduplicationKey?: string }) => Promise<{ created: boolean; id?: string }>;
  audits?: Array<{ action: string; note: string | null }>;
  device?: { id: string; userId: string; isActive: boolean } | null;
  detail?: Record<string, unknown> | null;
  devices?: Array<{ id: string; userId?: string; isActive?: boolean }>;
  deliveries?: Array<{ status: string; lastErrorCode: string | null; _count: { _all: number } }>;
  user?: { id: string; status: string } | null;
  onUsers?: (where: unknown) => Array<{ id: string }>;
  prior?: Record<string, unknown>;
  list?: Array<Record<string, unknown>>;
  notices?: Array<Record<string, unknown>>;
  historyGroups?: Array<{ notificationId: string; status: string; _count: { _all: number } }>;
};
