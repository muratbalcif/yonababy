import { Controller, Get, HttpCode, Post, Query, Req, UseGuards } from '@nestjs/common';
import type { Request } from 'express';
import { ApiError } from '../common/api-error.js';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { JournalPhotoService } from './journal-photo.service.js';

const uuid = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

@Controller('journal')
@UseGuards(AccessTokenGuard)
export class JournalPhotoController {
  constructor(private readonly photos: JournalPhotoService) {}

  @Get('photo-allowance')
  allowance(@CurrentAuth() principal: AccessPrincipal, @Query('entryId') entryId = '') {
    if (entryId && !uuid.test(entryId)) {
      throw new ApiError(404, 'journal_not_found', 'Anı bulunamadı.');
    }
    return this.photos.allowance(principal.userId, entryId);
  }

  @Post('photo-rewards/challenges')
  @HttpCode(201)
  challenge(@CurrentAuth() principal: AccessPrincipal) {
    return this.photos.challenge(principal.userId);
  }
}

@Controller('journal/photo-rewards')
export class JournalPhotoSsvController {
  constructor(private readonly photos: JournalPhotoService) {}

  @Get('ssv')
  @HttpCode(204)
  accept(@Req() request: Request) {
    const raw = request.originalUrl || request.url;
    const query = raw.includes('?') ? raw.slice(raw.indexOf('?') + 1) : '';
    return this.photos.acceptSsv(query);
  }
}
