import { Controller, Get, Query, UseGuards } from '@nestjs/common';
import { ApiError } from '../common/api-error.js';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { type AnalyticsRange } from './analytics-report.js';
import { AnalyticsService } from './analytics.service.js';

@Controller('admin/analytics')
@UseGuards(AccessTokenGuard)
export class AnalyticsController {
  constructor(private readonly analytics: AnalyticsService) {}

  @Get()
  report(@CurrentAuth() principal: AccessPrincipal, @Query('range') range?: string) {
    return this.analytics.report(principal.userId, parseRange(range));
  }
}

function parseRange(value: string | undefined): AnalyticsRange {
  if (value === undefined || value === '' || value === '30') {
    return 30;
  }
  if (value === '7' || value === '90') {
    return Number(value) as AnalyticsRange;
  }
  throw new ApiError(400, 'validation', 'Tarih aralığı 7, 30 veya 90 gün olmalıdır.');
}
