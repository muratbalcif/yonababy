import { allows } from '@yonababy/shared';
import { Body, Controller, Get, Put, UseGuards } from '@nestjs/common';
import { loadAccess } from '../access/prisma-access.store.js';
import { ApiError } from '../common/api-error.js';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { AdsSettingsService } from './ads-settings.service.js';

@Controller('admin/ads')
@UseGuards(AccessTokenGuard)
export class AdsAdminController {
  constructor(
    private readonly settings: AdsSettingsService,
    private readonly prisma: PrismaService,
  ) {}

  @Get('settings')
  async view(@CurrentAuth() principal: AccessPrincipal) {
    const snapshot = await loadAccess(this.prisma, principal.userId);
    if (!allows(snapshot, 'content.view') && !allows(snapshot, 'content.publish')) {
      throw new ApiError(403, 'forbidden', 'İçerik yetkisi yok. Sahte inceleyen kimliği açılmaz.');
    }
    return this.settings.current();
  }

  @Put('settings')
  save(@CurrentAuth() principal: AccessPrincipal, @Body() body: unknown) {
    return this.settings.update(principal.userId, body);
  }
}
