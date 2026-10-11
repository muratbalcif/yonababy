import { describe, expect, it } from 'vitest';
import { noticeSkipDetail } from '@yonababy/shared';
import { isPermanentFcmError } from './fcm.service.js';
import { fillWeek, istanbulClock, parseSchedule, scheduleIsDue, scheduleSlotKey } from './notification-schedule.js';
import { runNotificationSchedules, type ScheduleRecord } from './notification-schedule.runner.js';
import { seedDevelopmentSchedules } from './notification-schedule.seed.js';
import type { PrismaService } from '../prisma/prisma.service.js';

const nine = new Date('2026-10-07T06:00:00.000Z');
const row: ScheduleRecord = {
  id: '11111111-1111-4111-8111-111111111111',
  time: '09:00',
  type: 'DAILY_CONTENT',
  title: 'Bugün',
  body: '🌱 Bugün seni ve bebeğini neler bekliyor?',
  enabled: true,
  priority: 1,
};

describe('notification schedules', () => {
  it('reads 09:00 as Europe/Istanbul when the server clock is UTC', () => {
    expect(istanbulClock(nine)).toBe('09:00');
    expect(scheduleIsDue('09:00', '09:05')).toBe(true);
    expect(scheduleIsDue('09:00', '09:15')).toBe(true);
    expect(scheduleIsDue('09:00', '09:16')).toBe(false);
    expect(scheduleIsDue('09:06', '09:05')).toBe(false);
    expect(scheduleIsDue('09:00', '00:00')).toBe(false);
    expect(scheduleIsDue('00:00', '00:01')).toBe(true);
    expect(istanbulClock(new Date('2026-10-07T21:00:00.000Z'))).toBe('00:00');
    expect(parseSchedule({ time: '09:00', type: 'DAILY_CONTENT', title: 'Bugün', body: 'Merhaba' }).ok).toBe(true);
    expect(parseSchedule({ time: '9:00', type: 'DAILY_CONTENT', title: 'Bugün', body: 'Merhaba' }).ok).toBe(false);
    expect(parseSchedule({ time: '24:00', type: 'DAILY_CONTENT', title: 'Bugün', body: 'Merhaba' }).ok).toBe(false);
    expect(parseSchedule({ time: '09:00', type: 'DAILY_PREGNANCY', title: 'Bugün', body: 'Merhaba' }).ok).toBe(false);
    expect(fillWeek('{week}. hafta', 18)).toBe('18. hafta');
  });

  it('sends an enabled 09:00 schedule once', async () => {
    const sent: string[] = [];
    const result = await runNotificationSchedules(harness({
      due: async (clock) => (clock === '09:00' ? [row] : []),
      publish: async (draft) => {
        sent.push(draft.deduplicationKey ?? '');
        return { outcome: 'created', id: 'notice-1' };
      },
    }), nine);
    expect(result.schedules).toBe(1);
    expect(result.sent).toBe(1);
    expect(sent).toEqual([scheduleSlotKey(row.id, '2026-10-07', '09:00')]);
  });

  it('sends the 09:00 schedule after that Istanbul minute has passed', async () => {
    const later = new Date('2026-10-07T06:05:00.000Z');
    expect(istanbulClock(later)).toBe('09:05');
    const result = await runNotificationSchedules(harness({
      due: async (clock) => (scheduleIsDue(row.time, clock) ? [row] : []),
    }), later);
    expect(result.sent).toBe(1);
    expect(result.duplicate).toBe(0);
  });

  it('does not send a morning plan at midnight or hours after its clock', async () => {
    const midnight = new Date('2026-10-07T21:00:00.000Z');
    const noon = new Date('2026-10-07T09:00:00.000Z');
    expect(istanbulClock(midnight)).toBe('00:00');
    expect(istanbulClock(noon)).toBe('12:00');
    let called = 0;
    const publish = async () => {
      called += 1;
      return { outcome: 'created' as const, id: 'notice-1' };
    };
    const atMidnight = await runNotificationSchedules(harness({
      due: async (clock) => (scheduleIsDue(row.time, clock) ? [row] : []),
      publish,
    }), midnight);
    const atNoon = await runNotificationSchedules(harness({
      due: async (clock) => (scheduleIsDue(row.time, clock) ? [row] : []),
      publish,
    }), noon);
    expect(atMidnight.schedules).toBe(0);
    expect(atNoon.schedules).toBe(0);
    expect(called).toBe(0);
  });

  it('skips a disabled schedule at 09:00', async () => {
    const stored = [{ ...row, enabled: false }];
    let called = 0;
    const result = await runNotificationSchedules(harness({
      due: async (clock) => stored.filter((item) => item.enabled && item.time === clock),
      publish: async () => {
        called += 1;
        return { outcome: 'created', id: 'notice-1' };
      },
    }), nine);
    expect(result.schedules).toBe(0);
    expect(called).toBe(0);
  });

  it('sends one notification when the same slot runs twice', async () => {
    const keys = new Set<string>();
    const runtime = harness({
      due: async () => [row],
      publish: async (draft) => claim(keys, draft),
    });
    const first = await runNotificationSchedules(runtime, nine);
    const second = await runNotificationSchedules(runtime, nine);
    expect(first.sent).toBe(1);
    expect(second.duplicate).toBe(1);
    expect(second.sent).toBe(0);
  });

  it('does not send the same slot again after a restart', async () => {
    const keys = new Set([`${'user-1'}:${scheduleSlotKey(row.id, '2026-10-07', '09:00')}`]);
    const result = await runNotificationSchedules(harness({
      due: async () => [row],
      publish: async (draft) => claim(keys, draft),
    }), nine);
    expect(result.duplicate).toBe(1);
    expect(result.sent).toBe(0);
  });

  it('keeps invalid tokens on the existing delivery rule', () => {
    expect(isPermanentFcmError('messaging/registration-token-not-registered')).toBe(true);
    expect(isPermanentFcmError('messaging/invalid-argument', 'Request contains an invalid argument.')).toBe(false);
  });

  it('counts a failed delivery and leaves temporary retry to the existing job', async () => {
    const failed = await runNotificationSchedules(harness({
      due: async () => [row],
      status: async () => 'failed',
    }), nine);
    const retrying = await runNotificationSchedules(harness({
      due: async () => [row],
      status: async () => 'sent',
    }), nine);
    expect(failed.failed).toBe(1);
    expect(retrying.sent).toBe(1);
    expect('retry' in retrying).toBe(false);
  });

  it('still asks the notification service during quiet hours', async () => {
    const quiet = new Date('2026-10-07T20:00:00.000Z');
    let published = 0;
    const result = await runNotificationSchedules(harness({
      due: async (clock) => (clock === '23:00' ? [{ ...row, time: '23:00' }] : []),
      publish: async () => {
        published += 1;
        return { outcome: 'created', id: 'notice-quiet' };
      },
      status: async () => 'deferred',
    }), quiet);
    expect(istanbulClock(quiet)).toBe('23:00');
    expect(published).toBe(1);
    expect(result.skipped).toBe(1);
    expect(result.sent).toBe(0);
    expect(result.skipReasons).toEqual([{
      scheduleId: row.id,
      reason: 'OTHER',
      message: 'Sessiz saat; FCM ertelendi',
    }]);
  });

  it('hands a 05:00 plan to publish during a 04:00–08:00 quiet window', async () => {
    const inside = new Date('2026-10-07T02:00:00.000Z');
    expect(istanbulClock(inside)).toBe('05:00');
    let published = 0;
    const result = await runNotificationSchedules(harness({
      due: async (clock) => (scheduleIsDue('05:00', clock) ? [{ ...row, time: '05:00' }] : []),
      publish: async () => {
        published += 1;
        return { outcome: 'created', id: 'notice-quiet-morning' };
      },
      status: async () => 'deferred',
    }), inside);
    expect(published).toBe(1);
    expect(result.sent).toBe(0);
    expect(result.skipped).toBe(1);
  });

  it('retries the same day when no daily content was written', async () => {
    let closed = 0;
    const result = await runNotificationSchedules(harness({
      compose: async () => ({ draft: null, reason: 'NO_DAILY_CONTENT', message: 'Bugün için günlük içerik bulunamadı' }),
      finish: () => {
        closed += 1;
      },
    }), nine);
    expect(result.skipped).toBe(1);
    expect(closed).toBe(0);
  });

  it('closes the slot after a send and leaves a manual run open', async () => {
    let closed = 0;
    const finish = () => {
      closed += 1;
    };
    await runNotificationSchedules(harness({ finish }), nine);
    await runNotificationSchedules(harness({ finish }), nine, row.id);
    expect(closed).toBe(1);
  });

  it('names a missing daily item as the skip reason', async () => {
    const result = await runNotificationSchedules(harness({
      compose: async () => ({ draft: null, reason: 'NO_DAILY_CONTENT', message: 'Bugün için günlük içerik bulunamadı' }),
    }), nine);
    expect(result.skipped).toBe(1);
    expect(result.sent).toBe(0);
    expect(result.skipReasons).toEqual([{
      scheduleId: row.id,
      reason: 'NO_DAILY_CONTENT',
      message: 'Bugün için günlük içerik bulunamadı',
    }]);
  });

  it('names the publish rule that skipped before FCM', () => {
    const policy = { systemEnabled: true, typeEnabled: true, pushEnabled: true, quiet: false };
    expect(noticeSkipDetail(false, 'DAILY_CONTENT', true, policy)).toEqual({
      reason: 'OTHER',
      message: 'Günlük içerik daha önce görüntülenmiş',
    });
    expect(noticeSkipDetail(true, 'DAILY_CONTENT', false, policy)?.reason).toBe('ALREADY_SENT');
    expect(noticeSkipDetail(false, 'DAILY_CONTENT', false, { ...policy, typeEnabled: false })?.reason).toBe('NOTIFICATION_DISABLED');
  });

  it('pages a thousand users in batches of 100', async () => {
    const users = Array.from({ length: 1000 }, (_, index) => `user-${String(index).padStart(4, '0')}`);
    const seen: string[] = [];
    const result = await runNotificationSchedules(harness({
      due: async () => [row],
      countEligible: async () => users.length,
      pageEligible: async (_type, cursor) => {
        const start = cursor ? users.indexOf(cursor) + 1 : 0;
        return users.slice(start, start + 100);
      },
      publish: async (draft) => {
        seen.push(draft.userId);
        return { outcome: 'created', id: draft.userId };
      },
    }), nine);
    expect(result.batches).toBe(10);
    expect(result.sent).toBe(1000);
    expect(seen).toHaveLength(1000);
  });

  it('lets two instances claim each user once', async () => {
    const keys = new Set<string>();
    const runtime = harness({
      due: async () => [row],
      countEligible: async () => 3,
      pageEligible: async () => ['user-a', 'user-b', 'user-c'],
      publish: async (draft) => claim(keys, draft),
    });
    const [left, right] = await Promise.all([
      runNotificationSchedules(runtime, nine),
      runNotificationSchedules(runtime, nine),
    ]);
    expect(keys.size).toBe(3);
    expect(left.sent + right.sent).toBe(3);
    expect(left.duplicate + right.duplicate).toBe(3);
  });

  it('does not write example schedules in production', async () => {
    const previous = process.env.NODE_ENV;
    process.env.NODE_ENV = 'production';
    try {
      await expect(seedDevelopmentSchedules({} as PrismaService)).resolves.toBe(0);
    } finally {
      process.env.NODE_ENV = previous;
    }
  });
});

function claim(keys: Set<string>, draft: { userId: string; deduplicationKey?: string }): { outcome: 'created' | 'duplicate'; id?: string } {
  const key = `${draft.userId}:${draft.deduplicationKey ?? ''}`;
  if (keys.has(key)) {
    return { outcome: 'duplicate' };
  }
  keys.add(key);
  return { outcome: 'created', id: key };
}

function harness(overrides: {
  due?: (clock: string) => Promise<ScheduleRecord[]>;
  countEligible?: () => Promise<number>;
  pageEligible?: (type: ScheduleRecord['type'], cursor?: string) => Promise<string[]>;
  compose?: Parameters<typeof runNotificationSchedules>[0]['compose'];
  publish?: (draft: { userId: string; deduplicationKey?: string }) => Promise<{ outcome: 'created' | 'skipped' | 'duplicate'; id?: string }>;
  status?: (id: string) => Promise<string | null>;
  finish?: (row: ScheduleRecord, date: string) => void;
}): Parameters<typeof runNotificationSchedules>[0] {
  return {
    due: overrides.due ?? (async () => [row]),
    finish: overrides.finish,
    schedule: async () => row,
    countEligible: overrides.countEligible ?? (async () => 1),
    pageEligible: overrides.pageEligible ?? (async () => ['user-1']),
    compose: overrides.compose ?? (async (userId, schedule, date, manual) => ({
      draft: {
        userId,
        type: schedule.type,
        title: schedule.title,
        body: schedule.body,
        deepLink: 'nur://notifications',
        referenceId: scheduleSlotKey(schedule.id, date, schedule.time, manual),
        deduplicationKey: scheduleSlotKey(schedule.id, date, schedule.time, manual),
        source: 'SYSTEM',
      },
    })),
    publish: overrides.publish ?? (async () => ({ outcome: 'created', id: 'notice-1' })),
    status: overrides.status ?? (async () => 'sent'),
    log: () => undefined,
  };
}
