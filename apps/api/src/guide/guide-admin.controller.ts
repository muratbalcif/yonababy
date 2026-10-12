import { Body, Controller, Get, Param, ParseUUIDPipe, Patch, Post, Query, UseGuards } from '@nestjs/common';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { GuideTransitionDto, SaveGuideArticleDto, SaveGuideCategoryDto } from './dto/guide.dto.js';
import { GuideAdminService } from './guide-admin.service.js';

@Controller('admin/pregnancy-guide')
@UseGuards(AccessTokenGuard)
export class GuideAdminController {
  constructor(private readonly admin: GuideAdminService) {}

  @Post('json-import/preview')
  previewJsonImport(@CurrentAuth() principal: AccessPrincipal, @Body() body: { content?: string }) {
    return this.admin.previewJsonImport(principal.userId, body?.content ?? '');
  }

  @Post('json-import')
  importJson(@CurrentAuth() principal: AccessPrincipal, @Body() body: { content?: string }) {
    return this.admin.importJson(principal.userId, body?.content ?? '');
  }

  @Get()
  catalog(@CurrentAuth() principal: AccessPrincipal, @Query('status') status?: string, @Query('q') q?: string) {
    return this.admin.catalog(principal.userId, status, q);
  }

  @Post('categories')
  createCategory(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SaveGuideCategoryDto) {
    return this.admin.saveCategory(principal.userId, dto);
  }

  @Patch('categories/:id')
  updateCategory(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('id', ParseUUIDPipe) id: string,
    @Body() dto: SaveGuideCategoryDto,
  ) {
    return this.admin.saveCategory(principal.userId, dto, id);
  }

  @Post('articles')
  createArticle(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SaveGuideArticleDto) {
    return this.admin.saveArticle(principal.userId, dto);
  }

  @Patch('articles/:id')
  updateArticle(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('id', ParseUUIDPipe) id: string,
    @Body() dto: SaveGuideArticleDto,
  ) {
    return this.admin.saveArticle(principal.userId, dto, id);
  }

  @Post('articles/:id/transition')
  transition(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('id', ParseUUIDPipe) id: string,
    @Body() dto: GuideTransitionDto,
  ) {
    return this.admin.transition(principal.userId, id, dto.action);
  }
}
