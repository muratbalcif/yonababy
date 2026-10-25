import { Body, Controller, Get, Param, Patch, UseGuards } from '@nestjs/common';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { DailyService } from './daily.service.js';
import { DailyCategoriesDto } from './dto/daily.dto.js';

@Controller()
@UseGuards(AccessTokenGuard)
export class DailyController {
  constructor(private readonly daily: DailyService) {}

  @Get('daily')
  today(@CurrentAuth() principal: AccessPrincipal) {
    return this.daily.today(principal.userId);
  }

  @Get('daily/notification')
  notification(@CurrentAuth() principal: AccessPrincipal) {
    return this.daily.notification(principal.userId);
  }

  @Get('daily/categories')
  categories(@CurrentAuth() principal: AccessPrincipal) {
    return this.daily.readCategories(principal.userId);
  }

  @Patch('daily/categories')
  saveCategories(@CurrentAuth() principal: AccessPrincipal, @Body() dto: DailyCategoriesDto) {
    return this.daily.saveCategories(principal.userId, dto.categories ?? {});
  }

  @Get('daily/:id')
  read(@CurrentAuth() principal: AccessPrincipal, @Param('id') id: string) {
    return this.daily.read(principal.userId, id);
  }
}
