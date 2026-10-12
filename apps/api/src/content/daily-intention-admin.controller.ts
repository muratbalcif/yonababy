import { Body, Controller, Delete, Get, HttpCode, Param, Patch, Post, Query, UseGuards } from '@nestjs/common';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { DailyIntentionService } from './daily-intention.service.js';
import { SaveDailyIntentionDto } from './dto/daily-intention.dto.js';

@Controller('admin/content/intentions')
@UseGuards(AccessTokenGuard)
export class DailyIntentionAdminController {
  constructor(private readonly intentions: DailyIntentionService) {}

  @Get()
  list(
    @CurrentAuth() principal: AccessPrincipal,
    @Query('status') status?: string,
    @Query('date') date?: string,
    @Query('q') query?: string,
  ) {
    return this.intentions.list(principal.userId, status, date, query);
  }

  @Post()
  create(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SaveDailyIntentionDto) {
    return this.intentions.create(principal.userId, dto);
  }

  @Post('sync')
  @HttpCode(200)
  sync(@CurrentAuth() principal: AccessPrincipal) {
    return this.intentions.syncCatalog(principal.userId);
  }

  @Patch(':id')
  update(@CurrentAuth() principal: AccessPrincipal, @Param('id') id: string, @Body() dto: SaveDailyIntentionDto) {
    return this.intentions.update(principal.userId, id, dto);
  }

  @Post(':id/publish')
  @HttpCode(200)
  publish(@CurrentAuth() principal: AccessPrincipal, @Param('id') id: string) {
    return this.intentions.publish(principal.userId, id);
  }

  @Post(':id/archive')
  @HttpCode(200)
  archive(@CurrentAuth() principal: AccessPrincipal, @Param('id') id: string) {
    return this.intentions.archive(principal.userId, id);
  }

  @Delete(':id')
  remove(@CurrentAuth() principal: AccessPrincipal, @Param('id') id: string) {
    return this.intentions.remove(principal.userId, id);
  }
}
