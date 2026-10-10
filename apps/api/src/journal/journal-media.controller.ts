import { Controller, Delete, Get, HttpCode, Param, ParseUUIDPipe, Post, Req, Res, UseGuards } from '@nestjs/common';
import type { Request, Response } from 'express';
import { ApiError } from '../common/api-error.js';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { JournalMediaService } from './journal-media.service.js';

@Controller('journal')
@UseGuards(AccessTokenGuard)
export class JournalMediaController {
  constructor(private readonly media: JournalMediaService) {}

  @Get(':id/media')
  list(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    this.requireEnabled();
    return this.media.list(principal.userId, id);
  }

  @Get(':id/media/:mediaId/content')
  async content(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('id', ParseUUIDPipe) id: string,
    @Param('mediaId', ParseUUIDPipe) mediaId: string,
    @Res() response: Response,
  ) {
    this.requireEnabled();
    const file = await this.media.open(principal.userId, id, mediaId);
    if (!file) {
      throw new ApiError(404, 'journal_not_found', 'Anı bulunamadı.');
    }
    response.setHeader('Content-Type', file.mimeType);
    response.setHeader('Cache-Control', 'private, no-store');
    response.setHeader('X-Content-Type-Options', 'nosniff');
    response.send(Buffer.from(file.bytes));
  }

  @Post(':id/media')
  @HttpCode(201)
  attach(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('id', ParseUUIDPipe) id: string,
    @Req() request: Request,
  ) {
    this.requireEnabled();
    const body = request.body;
    const bytes = Buffer.isBuffer(body) ? new Uint8Array(body) : new Uint8Array();
    return this.media.attach(principal.userId, id, bytes, request.header('content-type')?.split(';')[0]?.trim() ?? '');
  }

  @Delete(':id/media/:mediaId')
  @HttpCode(204)
  remove(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('id', ParseUUIDPipe) id: string,
    @Param('mediaId', ParseUUIDPipe) mediaId: string,
  ) {
    this.requireEnabled();
    return this.media.remove(principal.userId, id, mediaId);
  }

  private requireEnabled(): void {
    if (!this.media.enabled) {
      throw new ApiError(404, 'journal_not_found', 'Anı bulunamadı.');
    }
  }
}
