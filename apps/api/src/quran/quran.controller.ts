import { Controller, Get, HttpCode, Post, Query, UseGuards } from '@nestjs/common';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { QuranService } from './quran.service.js';

@Controller('admin/quran')
@UseGuards(AccessTokenGuard)
export class QuranController {
  constructor(private readonly quran: QuranService) {}

  @Post('sync')
  @HttpCode(200)
  sync(@CurrentAuth() principal: AccessPrincipal) {
    return this.quran.sync(principal.userId);
  }

  @Get('verses')
  verses(@CurrentAuth() principal: AccessPrincipal, @Query('q') query = '') {
    return this.quran.search(principal.userId, query);
  }
}
