import { Body, Controller, Get, Param, Patch, UseGuards } from '@nestjs/common';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { PatchNotificationConfigDto, PatchNotificationTypeDto } from './dto/notification.dto.js';
import { NotificationConfigService } from './notification-config.service.js';

@Controller('admin/notifications')
@UseGuards(AccessTokenGuard)
export class NotificationAdminController {
  constructor(private readonly configs: NotificationConfigService) {}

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
