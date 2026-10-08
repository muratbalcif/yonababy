import { Injectable } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { ApiError } from '../common/api-error.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { assertStaffPermission } from '../access/assert-staff.js';
import {
  ANALYTICS_DELAY_NOTE,
  analyticsRequests,
  analyticsWindow,
  buildDashboard,
  type AnalyticsDashboard,
  type AnalyticsRange,
} from './analytics-report.js';
import { Ga4DataClient, Ga4Error, type Ga4Gateway } from './ga4-client.js';

const cacheTtlMs = 15 * 60 * 1000;

type Unavailable = {
  configured: false;
  range: AnalyticsRange;
  missing: string[];
  delayNote: string;
};

@Injectable()
export class AnalyticsService {
  private readonly cache = new Map<string, { at: number; body: AnalyticsDashboard }>();

  gateway: Ga4Gateway;

  constructor(
    private readonly prisma: PrismaService,
    private readonly config: ConfigService,
  ) {
    this.gateway = new Ga4DataClient({
      clientEmail: config.get<string>('FCM_CLIENT_EMAIL') ?? '',
      privateKey: config.get<string>('FCM_PRIVATE_KEY') ?? '',
      keyFile: config.get<string>('GOOGLE_APPLICATION_CREDENTIALS') ?? '',
    });
  }

  async report(actorId: string, range: AnalyticsRange): Promise<AnalyticsDashboard | Unavailable> {
    await assertStaffPermission(this.prisma, actorId, 'analytics.view');
    const missing = this.missing();
    if (missing.length > 0) {
      return { configured: false, range, missing, delayNote: ANALYTICS_DELAY_NOTE };
    }
    const propertyId = this.config.get<string>('GA4_PROPERTY_ID') ?? '';
    const key = `${propertyId}:${range}`;
    const cached = this.cache.get(key);
    if (cached && Date.now() - cached.at < cacheTtlMs) {
      return cached.body;
    }
    const window = analyticsWindow(range);
    let reports;
    try {
      reports = await this.gateway.run(propertyId, analyticsRequests(window));
    } catch (error) {
      const status = error instanceof Ga4Error ? error.status : 0;
      throw new ApiError(502, 'analytics_unavailable', analyticsFailure(status));
    }
    const body = buildDashboard(range, window, reports);
    this.cache.set(key, { at: Date.now(), body });
    return body;
  }

  private missing(): string[] {
    const missing: string[] = [];
    if (!this.config.get<string>('GA4_PROPERTY_ID')) {
      missing.push('GA4_PROPERTY_ID');
    }
    const email = this.config.get<string>('FCM_CLIENT_EMAIL') ?? '';
    const key = this.config.get<string>('FCM_PRIVATE_KEY') ?? '';
    const file = this.config.get<string>('GOOGLE_APPLICATION_CREDENTIALS') ?? '';
    if (!(email && key) && !file) {
      missing.push('FIREBASE_CLIENT_EMAIL', 'FIREBASE_PRIVATE_KEY');
    }
    return missing;
  }
}

function analyticsFailure(status: number): string {
  if (status === 401) {
    return 'GA4 kimliği doğrulanamadı.';
  }
  if (status === 403) {
    return 'Servis hesabının bu GA4 özelliğinde görüntüleme izni yok.';
  }
  if (status === 404) {
    return 'GA4 özelliği bulunamadı.';
  }
  return 'GA4 raporu alınamadı.';
}
