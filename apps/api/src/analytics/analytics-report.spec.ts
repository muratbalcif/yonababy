import { describe, expect, it } from 'vitest';
import { ConfigService } from '@nestjs/config';
import { ApiError } from '../common/api-error.js';
import type { PrismaService } from '../prisma/prisma.service.js';
import { AnalyticsService } from './analytics.service.js';
import { Ga4Error, type Ga4Gateway } from './ga4-client.js';
import {
  analyticsRequests,
  analyticsWindow,
  buildDashboard,
  parseGa4Report,
  type DimensionRow,
} from './analytics-report.js';

describe('analytics report', () => {
  it('asks GA4 only for aggregate dimensions', () => {
    const window = analyticsWindow(30, new Date('2026-10-09T12:00:00Z'));
    expect(window.end).toBe('2026-10-08');
    expect(window.start).toBe('2026-09-09');
    const encoded = JSON.stringify(analyticsRequests(window));
    expect(encoded).toContain('unifiedScreenName');
    expect(encoded).not.toContain('userId');
    expect(encoded).not.toContain('email');
  });

  it('builds rates without inventing a signup conversion', () => {
    const window = analyticsWindow(7, new Date('2026-10-09T00:00:00Z'));
    const reports: DimensionRow[][] = [
      [{ dimensions: [], metrics: [10, 20, 100, 3] }],
      [{ dimensions: [], metrics: [8, 12, 40, 1] }],
      [{ dimensions: [], metrics: [4] }],
      [{ dimensions: [], metrics: [9] }],
      [{ dimensions: ['20261008'], metrics: [4] }],
      [{ dimensions: ['home'], metrics: [6, 2] }, { dimensions: ['(not set)'], metrics: [1, 1] }],
      [{ dimensions: ['community_opened'], metrics: [5, 2] }],
      [{ dimensions: ['20261008'], metrics: [3] }],
    ];
    const dashboard = buildDashboard(7, window, reports, new Date('2026-10-09T00:00:00Z'));
    expect(dashboard.summary.dau).toBe(4);
    expect(dashboard.summary.averageEngagementSeconds).toBe(10);
    expect(dashboard.summary.signUpConversion).toBeNull();
    expect(dashboard.screens.map((item) => item.name)).toEqual(['home']);
    expect(dashboard.usage.find((item) => item.name === 'community_opened')?.events).toBe(5);
    expect(dashboard.absent).toContain('onboarding_started');
    expect(dashboard.notCollected).toContain('subscription_completed');
    expect(dashboard.comparison[1]).toEqual({ metric: 'sessions', current: 20, previous: 12 });
  });

  it('parses GA4 rows and skips a broken payload', () => {
    expect(parseGa4Report({ rows: [{ dimensionValues: [{ value: 'home' }], metricValues: [{ value: '2' }] }] })).toEqual([
      { dimensions: ['home'], metrics: [2] },
    ]);
    expect(parseGa4Report({})).toEqual([]);
  });
});

describe('analytics service', () => {
  it('reports missing configuration and caches a successful GA4 response', async () => {
    const values: Record<string, string> = {};
    const config = { get: (key: string) => values[key] ?? '' } as ConfigService;
    const service = new AnalyticsService(staffPrisma(), config);
    const missing = await service.report('staff', 30);
    expect(missing).toMatchObject({ configured: false, missing: ['GA4_PROPERTY_ID', 'FIREBASE_CLIENT_EMAIL', 'FIREBASE_PRIVATE_KEY'] });

    values.GA4_PROPERTY_ID = '123456789';
    values.FCM_CLIENT_EMAIL = 'analytics@example.iam.gserviceaccount.com';
    values.FCM_PRIVATE_KEY = 'key';
    let calls = 0;
    const gateway: Ga4Gateway = {
      async run() {
        calls += 1;
        return analyticsRequests(analyticsWindow(7)).map(() => []);
      },
    };
    service.gateway = gateway;
    const first = await service.report('staff', 7);
    const second = await service.report('staff', 7);
    expect(calls).toBe(1);
    expect(first).toMatchObject({ configured: true, range: 7 });
    expect(second).toBe(first);
  });

  it('does not turn a GA4 denial into an empty dashboard', async () => {
    const config = {
      get: (key: string) => (key === 'GA4_PROPERTY_ID' ? '123456789' : key === 'GOOGLE_APPLICATION_CREDENTIALS' ? '/tmp/ga.json' : ''),
    } as ConfigService;
    const service = new AnalyticsService(staffPrisma(), config);
    service.gateway = { async run() { throw new Ga4Error(403); } };
    await expect(service.report('staff', 30)).rejects.toSatisfy((error: unknown) => {
      return error instanceof ApiError && (error.getResponse() as { message: string }).message.includes('görüntüleme izni');
    });
  });
});

function staffPrisma(): PrismaService {
  return {
    staffPermission: { findMany: async () => [] },
    userRole: { findMany: async () => [{ role: { key: 'super-admin', permissions: [] } }] },
  } as unknown as PrismaService;
}
