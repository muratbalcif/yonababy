import { Body, Controller, Get, Headers, Param, Patch, Post, Query, UseGuards } from '@nestjs/common';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { AdminNotificationService } from './admin-notification.service.js';
import { AdminSendDto, PatchNotificationConfigDto, PatchNotificationTypeDto } from './dto/notification.dto.js';
import { NotificationConfigService } from './notification-config.service.js';

@Controller('admin/notifications')
@UseGuards(AccessTokenGuard)
export class NotificationAdminController {
  constructor(
    private readonly configs: NotificationConfigService,
    private readonly admin: AdminNotificationService,
  ) {}

  @Get('devices')
  devices(@CurrentAuth() principal: AccessPrincipal, @Query() query: Record<string, string | undefined>) {
    return this.admin.devices(principal.userId, query);
  }

  @Get('devices/:id')
  device(@CurrentAuth() principal: AccessPrincipal, @Param('id') id: string) {
    return this.admin.device(principal.userId, id);
  }

  @Get('devices/:id/deliveries')
  deliveries(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('id') id: string,
    @Query() query: Record<string, string | undefined>,
  ) {
    return this.admin.deliveries(principal.userId, id, query);
  }

  @Post('send')
  send(
    @CurrentAuth() principal: AccessPrincipal,
    @Headers('idempotency-key') key: string | undefined,
    @Body() dto: AdminSendDto,
  ) {
    return this.admin.send(principal.userId, key, dto);
  }

  @Get('history')
  history(@CurrentAuth() principal: AccessPrincipal, @Query() query: Record<string, string | undefined>) {
    return this.admin.history(principal.userId, query);
  }

  @Get('summary')
  summary(@CurrentAuth() principal: AccessPrincipal) {
    return this.configs.summary(principal.userId);
  }

  @Get('config')
  config(@CurrentAuth() principal: AccessPrincipal) {
    return this.configs.view(principal.userId);
  }

  @Patch('config')
  saveConfig(@CurrentAuth() principal: AccessPrincipal, @Body() dto: PatchNotificationConfigDto) {
    return this.configs.updateSystem(principal.userId, dto);
  }

  @Get('types')
  types(@CurrentAuth() principal: AccessPrincipal) {
    return this.configs.types(principal.userId);
  }

  @Patch('types/:type')
  saveType(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('type') type: string,
    @Body() dto: PatchNotificationTypeDto,
  ) {
    return this.configs.updateType(principal.userId, type, dto.enabled);
  }
}
