import { Controller, Delete, Get, Headers, HttpCode, Param, Post, Query, Res, UseGuards } from '@nestjs/common';
import type { Response } from 'express';
import { ApiError } from '../common/api-error.js';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { GuideService } from './guide.service.js';

@Controller('pregnancy-guide')
@UseGuards(AccessTokenGuard)
export class GuideController {
  constructor(private readonly guides: GuideService) {}

  @Get('categories')
  categories() {
    return this.guides.categories();
  }

  @Get('suggested')
  suggested(@CurrentAuth() principal: AccessPrincipal) {
    return this.guides.suggested(principal.userId);
  }

  @Get()
  page(
    @CurrentAuth() principal: AccessPrincipal,
    @Query('category') category?: string,
    @Query('q') q?: string,
    @Query('saved') saved?: string,
    @Query('offset') offset?: string,
  ) {
    return this.guides.page(principal.userId, {
      category,
      q,
      saved: saved === '1',
      offset: Math.max(0, Number(offset) || 0),
    });
  }

  @Get(':slug')
  async detail(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('slug') slug: string,
    @Headers('if-none-match') match: string | undefined,
    @Res() response: Response,
  ) {
    const row = await this.guides.detail(principal.userId, slug);
    if (!row) {
      throw new ApiError(404, 'not_found', 'Yazı bulunamadı.');
    }
    const tag = `W/"${row.updatedAt}"`;
    response.setHeader('ETag', tag);
    response.setHeader('Cache-Control', 'private, max-age=60');
    if (match === tag) {
      response.status(304).end();
      return;
    }
    response.json(row);
  }

  @Post(':slug/save')
  @HttpCode(200)
  async save(@CurrentAuth() principal: AccessPrincipal, @Param('slug') slug: string) {
    const row = await this.guides.setSaved(principal.userId, slug, true);
    if (!row) {
      throw new ApiError(404, 'not_found', 'Yazı bulunamadı.');
    }
    return row;
  }

  @Delete(':slug/save')
  async unsave(@CurrentAuth() principal: AccessPrincipal, @Param('slug') slug: string) {
    const row = await this.guides.setSaved(principal.userId, slug, false);
    if (!row) {
      throw new ApiError(404, 'not_found', 'Yazı bulunamadı.');
    }
    return row;
  }
}
