import { Body, Controller, Get, HttpCode, Param, Patch, Post, Query, UseGuards } from '@nestjs/common';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { DailyAdminService } from './daily-admin.service.js';
import { SaveDailyDto } from './dto/daily.dto.js';

@Controller('admin/content/daily')
@UseGuards(AccessTokenGuard)
export class DailyAdminController {
  constructor(private readonly daily: DailyAdminService) {}

  @Get()
  list(
    @CurrentAuth() principal: AccessPrincipal,
    @Query('date') date?: string,
    @Query('category') category?: string,
    @Query('status') status?: string,
  ) {
    return this.daily.list(principal.userId, date, category, status);
  }

  @Post()
  create(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SaveDailyDto) {
    return this.daily.create(principal.userId, dto);
  }

  @Patch(':id')
  update(@CurrentAuth() principal: AccessPrincipal, @Param('id') id: string, @Body() dto: SaveDailyDto) {
    return this.daily.update(principal.userId, id, dto);
  }

  @Post(':id/publish')
  @HttpCode(200)
  publish(@CurrentAuth() principal: AccessPrincipal, @Param('id') id: string) {
    return this.daily.publish(principal.userId, id);
  }

  @Post(':id/archive')
  @HttpCode(200)
  archive(@CurrentAuth() principal: AccessPrincipal, @Param('id') id: string) {
    return this.daily.archive(principal.userId, id);
  }
}
