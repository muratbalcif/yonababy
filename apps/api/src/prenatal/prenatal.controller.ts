import { Body, Controller, Delete, Get, HttpCode, Param, ParseUUIDPipe, Patch, Post, Req, Res, UseGuards } from '@nestjs/common';
import type { Request, Response } from 'express';
import { ApiError } from '../common/api-error.js';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { SavePrenatalDto } from './dto/prenatal.dto.js';
import { PrenatalFileService } from './prenatal-files.js';
import { PrenatalService } from './prenatal.service.js';

@Controller('prenatal-tests')
@UseGuards(AccessTokenGuard)
export class PrenatalController {
  constructor(
    private readonly tests: PrenatalService,
    private readonly files: PrenatalFileService,
  ) {}

  @Get()
  read(@CurrentAuth() principal: AccessPrincipal) {
    return this.tests.read(principal.userId);
  }

  @Post('items')
  @HttpCode(200)
  add(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SavePrenatalDto) {
    return this.tests.save(principal.userId, dto);
  }

  @Patch('items/:id')
  update(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('id', ParseUUIDPipe) id: string,
    @Body() dto: SavePrenatalDto,
  ) {
    return this.tests.update(principal.userId, id, dto);
  }

  @Delete('items/:id')
  remove(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.tests.remove(principal.userId, id);
  }

  @Post('items/:id/attachments')
  @HttpCode(201)
  attach(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('id', ParseUUIDPipe) id: string,
    @Req() request: Request,
  ) {
    const body = request.body;
    const bytes = Buffer.isBuffer(body) ? new Uint8Array(body) : new Uint8Array();
    const mime = request.header('content-type')?.split(';')[0]?.trim() ?? '';
    const fileName = request.header('x-file-name') ?? 'belge';
    return this.files.attach(principal.userId, id, bytes, mime, fileName);
  }

  @Get('attachments/:id/content')
  async content(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('id', ParseUUIDPipe) id: string,
    @Res() response: Response,
  ) {
    const file = await this.files.open(principal.userId, id);
    if (!file) throw new ApiError(404, 'prenatal_not_found', 'Dosya bulunamadı.');
    response.setHeader('Content-Type', file.mimeType);
    response.setHeader('Content-Disposition', 'attachment');
    response.setHeader('Cache-Control', 'private, no-store');
    response.setHeader('X-Content-Type-Options', 'nosniff');
    response.send(Buffer.from(file.bytes));
  }

  @Delete('attachments/:id')
  @HttpCode(204)
  removeFile(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.files.remove(principal.userId, id);
  }
}
