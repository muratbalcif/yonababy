import { Body, Controller, Delete, Get, Headers, Param, Patch, Post, Query, UseGuards } from '@nestjs/common';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { AdminNotificationService } from './admin-notification.service.js';
import { AdminSendDto, PatchNotificationConfigDto, PatchNotificationTypeDto, PatchScheduleDto, ScheduleDto } from './dto/notification.dto.js';
import { NotificationConfigService } from './notification-config.service.js';
import { NotificationScheduleService } from './notification-schedule.service.js';

@Controller('admin/notifications')
@UseGuards(AccessTokenGuard)
export class NotificationAdminController {
  constructor(
    private readonly configs: NotificationConfigService,
    private readonly admin: AdminNotificationService,
    private readonly schedules: NotificationScheduleService,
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

  @Get('schedules')
  listSchedules(@CurrentAuth() principal: AccessPrincipal) {
    return this.schedules.list(principal.userId);
  }

  @Post('schedules')
  createSchedule(@CurrentAuth() principal: AccessPrincipal, @Body() dto: ScheduleDto) {
    return this.schedules.create(principal.userId, dto);
  }

  @Patch('schedules/:id/toggle')
  toggleSchedule(@CurrentAuth() principal: AccessPrincipal, @Param('id') id: string) {
    return this.schedules.toggle(principal.userId, id);
  }

  @Patch('schedules/:id')
  updateSchedule(@CurrentAuth() principal: AccessPrincipal, @Param('id') id: string, @Body() dto: PatchScheduleDto) {
    return this.schedules.update(principal.userId, id, dto);
  }

  @Delete('schedules/:id')
  removeSchedule(@CurrentAuth() principal: AccessPrincipal, @Param('id') id: string) {
    return this.schedules.remove(principal.userId, id);
  }

  @Post('schedules/:id/run')
  runSchedule(@CurrentAuth() principal: AccessPrincipal, @Param('id') id: string) {
    return this.schedules.run(principal.userId, id);
  }
}
