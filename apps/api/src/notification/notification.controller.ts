import { Body, Controller, Delete, Get, Headers, HttpCode, Param, ParseUUIDPipe, Patch, Post, Query, UseGuards } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { ApiError } from '../common/api-error.js';
import { DailyService } from '../content/daily.service.js';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { BroadcastDto, ListNotificationsDto, NotificationPreferencesDto, RegisterDeviceDto } from './dto/notification.dto.js';
import { preferencePatch } from './notification.contract.js';
import { NotificationJobs } from './notification.jobs.js';
import { NotificationService } from './notification.service.js';

@Controller()
export class NotificationController {
  constructor(
    private readonly notices: NotificationService,
    private readonly jobs: NotificationJobs,
    private readonly daily: DailyService,
    private readonly config: ConfigService,
  ) {}

  @Get('notifications')
  @UseGuards(AccessTokenGuard)
  list(@CurrentAuth() principal: AccessPrincipal, @Query() query: ListNotificationsDto) {
    return this.notices.list(
      principal.userId,
      query.unreadOnly === 'true' || query.unread === 'true',
      query.page ?? 1,
      query.limit ?? 20,
    );
  }

  @Get('notifications/unread-count')
  @UseGuards(AccessTokenGuard)
  unread(@CurrentAuth() principal: AccessPrincipal) {
    return this.notices.unreadCount(principal.userId);
  }

  @Patch('notifications/read-all')
  @UseGuards(AccessTokenGuard)
  readAll(@CurrentAuth() principal: AccessPrincipal) {
    return this.notices.markAllRead(principal.userId);
  }

  @Patch('notifications/:id/read')
  @UseGuards(AccessTokenGuard)
  read(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.notices.markRead(principal.userId, id);
  }

  @Get('notifications/preferences')
  @UseGuards(AccessTokenGuard)
  preferences(@CurrentAuth() principal: AccessPrincipal) {
    return this.notices.preferenceView(principal.userId);
  }

  @Patch('notifications/preferences')
  @UseGuards(AccessTokenGuard)
  async savePreferences(@CurrentAuth() principal: AccessPrincipal, @Body() dto: NotificationPreferencesDto) {
    const updates = preferencePatch(dto);
    const lockedOnly = dto.securityEnabled !== undefined || dto.accountEnabled !== undefined;
    if (!updates || (updates.length === 0 && dto.enabled === undefined && !lockedOnly)) {
      throw new ApiError(400, 'validation_error', 'Bildirim tercihi eksik.');
    }
    for (const update of updates) {
      await this.notices.saveType(principal.userId, update.type, update.enabled);
    }
    if (dto.enabled !== undefined) {
      await this.daily.saveNotification(principal.userId, dto.enabled, dto.time ?? null);
    }
    return this.notices.preferenceView(principal.userId);
  }

  @Post('notifications/devices')
  @UseGuards(AccessTokenGuard)
  register(@CurrentAuth() principal: AccessPrincipal, @Body() dto: RegisterDeviceDto) {
    return this.notices.registerDevice(principal.userId, dto.fcmToken, dto.platform, dto.deviceId);
  }

  @Delete('notifications/devices/:id')
  @HttpCode(204)
  @UseGuards(AccessTokenGuard)
  async remove(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    await this.notices.deactivateDevice(principal.userId, id);
  }

  @Post('notifications/admin')
  @UseGuards(AccessTokenGuard)
  broadcast(@CurrentAuth() principal: AccessPrincipal, @Body() dto: BroadcastDto) {
    const title = dto.title.trim();
    const body = dto.body.trim();
    if (!title || !body) {
      throw new ApiError(400, 'validation_error', 'Bildirim metni eksik.');
    }
    return this.jobs.broadcast(principal.userId, {
      title,
      body,
      deepLink: dto.deepLink ?? '',
      week: dto.week,
      userId: dto.userId,
    });
  }

  @Post('notifications/jobs/run')
  @HttpCode(204)
  run(@Headers('x-notification-job') secret?: string) {
    const expected = this.config.get<string>('NOTIFICATION_JOB_SECRET') ?? '';
    if (!expected || secret !== expected) {
      throw new ApiError(404, 'not_found', 'İş bulunamadı.');
    }
    return this.jobs.run();
  }
}
