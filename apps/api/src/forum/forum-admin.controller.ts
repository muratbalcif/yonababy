import { Body, Controller, Delete, Get, HttpCode, Param, ParseUUIDPipe, Patch, Post, Query, UseGuards } from '@nestjs/common';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { AdminCatalogQueryDto, AdminTopicQueryDto, ForumPageDto, ForumTargetDto, ModerationReasonDto, PatchForumTopicDto, SaveForumCategoryDto, SaveForumReplyDto } from './dto/forum.dto.js';
import { ForumModerationService } from './forum-moderation.service.js';

@Controller('forum/admin')
@UseGuards(AccessTokenGuard)
export class ForumAdminController {
  constructor(private readonly moderation: ForumModerationService) {}

  @Get('overview')
  overview(@CurrentAuth() principal: AccessPrincipal) {
    return this.moderation.overview(principal.userId);
  }

  @Get('board')
  board(@CurrentAuth() principal: AccessPrincipal) {
    return this.moderation.board(principal.userId);
  }

  @Get('catalog')
  catalog(@CurrentAuth() principal: AccessPrincipal, @Query() query: AdminCatalogQueryDto) {
    return this.moderation.catalog(principal.userId, query);
  }

  @Get('catalog/:id/reports')
  catalogReports(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('id', ParseUUIDPipe) id: string,
    @Query() query: ForumTargetDto,
  ) {
    return this.moderation.catalogReports(principal.userId, id, query.targetType, query.targetId);
  }

  @Get('catalog/:id')
  catalogTopic(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('id', ParseUUIDPipe) id: string,
    @Query() query: AdminTopicQueryDto,
  ) {
    return this.moderation.catalogTopic(principal.userId, id, query);
  }

  @Get('reports')
  reports(@CurrentAuth() principal: AccessPrincipal, @Query() query: ForumPageDto) {
    return this.moderation.reports(principal.userId, query.page ?? 1, query.limit ?? 20);
  }

  @Get('reports/:id')
  report(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.moderation.report(principal.userId, id);
  }

  @Post('reports/:id/start')
  startReport(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.moderation.startReport(principal.userId, id);
  }

  @Post('reports/:id/resolve')
  resolveReport(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string, @Body() body: ModerationReasonDto) {
    return this.moderation.resolveReport(principal.userId, id, body.reason ?? '');
  }

  @Post('reports/:id/reject')
  rejectReport(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string, @Body() body: ModerationReasonDto) {
    return this.moderation.rejectReport(principal.userId, id, body.reason ?? '');
  }

  @Get('topics')
  hiddenTopics(@CurrentAuth() principal: AccessPrincipal, @Query() query: ForumPageDto) {
    return this.moderation.hiddenTopics(principal.userId, query.page ?? 1);
  }

  @Get('replies')
  hiddenReplies(@CurrentAuth() principal: AccessPrincipal, @Query() query: ForumPageDto) {
    return this.moderation.hiddenReplies(principal.userId, query.page ?? 1);
  }

  @Get('history')
  history(@CurrentAuth() principal: AccessPrincipal) {
    return this.moderation.history(principal.userId);
  }

  @Get('categories')
  categories(@CurrentAuth() principal: AccessPrincipal) {
    return this.moderation.categories(principal.userId);
  }

  @Post('categories')
  @HttpCode(201)
  createCategory(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SaveForumCategoryDto) {
    return this.moderation.createCategory(principal.userId, dto.name, dto.description, dto.sortOrder ?? 100);
  }

  @Patch('categories/:id')
  updateCategory(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string, @Body() dto: SaveForumCategoryDto) {
    return this.moderation.updateCategory(principal.userId, id, dto);
  }

  @Patch('topics/:id')
  editTopic(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string, @Body() dto: PatchForumTopicDto) {
    return this.moderation.editTopic(principal.userId, id, dto.title, dto.body);
  }

  @Patch('replies/:id')
  editReply(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string, @Body() dto: SaveForumReplyDto) {
    return this.moderation.editReply(principal.userId, id, dto.body);
  }

  @Delete('topics/:id')
  deleteTopic(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string, @Body() body?: ModerationReasonDto) {
    return this.moderation.deleteTopic(principal.userId, id, body?.reason);
  }

  @Delete('replies/:id')
  deleteReply(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string, @Body() body?: ModerationReasonDto) {
    return this.moderation.deleteReply(principal.userId, id, body?.reason);
  }

  @Post('topics/:id/hide')
  hideTopic(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string, @Body() body: ModerationReasonDto) {
    return this.moderation.hideTopic(principal.userId, id, body.reason);
  }

  @Post('topics/:id/restore')
  restoreTopic(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string, @Body() body: ModerationReasonDto) {
    return this.moderation.restoreTopic(principal.userId, id, body.reason);
  }

  @Post('topics/:id/pin')
  pinTopic(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.moderation.pinTopic(principal.userId, id, true);
  }

  @Post('topics/:id/unpin')
  unpinTopic(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.moderation.pinTopic(principal.userId, id, false);
  }

  @Post('topics/:id/resolve')
  resolveTopic(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.moderation.resolveTopic(principal.userId, id, true);
  }

  @Post('topics/:id/reopen')
  reopenTopic(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.moderation.resolveTopic(principal.userId, id, false);
  }

  @Post('replies/:id/hide')
  hideReply(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string, @Body() body: ModerationReasonDto) {
    return this.moderation.hideReply(principal.userId, id, body.reason);
  }

  @Post('replies/:id/restore')
  restoreReply(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string, @Body() body: ModerationReasonDto) {
    return this.moderation.restoreReply(principal.userId, id, body.reason);
  }
}
