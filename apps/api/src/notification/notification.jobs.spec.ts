import { describe, expect, it } from 'vitest';
import type { ConfigService } from '@nestjs/config';
import type { PrismaService } from '../prisma/prisma.service.js';
import { NotificationJobs } from './notification.jobs.js';
import type { NotificationScheduleRunner } from './notification-schedule.runner.js';
import type { NoticeDraft, NotificationService } from './notification.service.js';

const night = new Date('2026-10-07T20:59:00.000Z');
const midnight = new Date('2026-10-07T21:00:00.000Z');
const after = new Date('2026-10-07T21:01:00.000Z');

describe('notification day change', () => {
  it('does not publish when the Istanbul day changes and no schedule is due', async () => {
    const published: NoticeDraft[] = [];
    const clocks: string[] = [];
    const jobs = new NotificationJobs(
      { get: () => '90' } as unknown as ConfigService,
      { subscription: { findMany: async () => [] } } as unknown as PrismaService,
      {
        publish: async (draft: NoticeDraft) => {
          published.push(draft);
          return { created: true, outcome: 'created' as const };
        },
        prune: async () => 0,
        dispatchDue: async () => 0,
        retryDeliveries: async () => 0,
      } as unknown as NotificationService,
      {
        tick: async (now: Date) => {
          clocks.push(now.toISOString());
          return { clock: '', schedules: 0, sent: 0, failed: 0, skipped: 0, duplicate: 0, batches: 0, skipReasons: [] };
        },
      } as unknown as NotificationScheduleRunner,
    );

    await jobs.run(night);
    await jobs.run(midnight);
    await jobs.run(after);

    expect(clocks).toEqual([night.toISOString(), midnight.toISOString(), after.toISOString()]);
    expect(published).toEqual([]);
  });
});
