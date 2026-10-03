import { Body, Controller, Delete, Get, HttpCode, Param, ParseUUIDPipe, Patch, Post, Put, Query, UseGuards } from '@nestjs/common';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { ForumPageDto, ForumTargetDto, PatchForumTopicDto, SaveForumNicknameDto, SaveForumReplyDto, SaveForumReportDto, SaveForumTopicDto } from './dto/forum.dto.js';
import { ForumService } from './forum.service.js';

@Controller('forum')
@UseGuards(AccessTokenGuard)
export class ForumController {
  constructor(private readonly forum: ForumService) {}

  @Get('categories')
  categories() {
    return this.forum.categories();
  }

  @Get('topics')
  topics(@CurrentAuth() principal: AccessPrincipal, @Query() query: ForumPageDto) {
    return this.forum.topics(principal.userId, query.categoryId, query.page ?? 1, query.limit ?? 20);
  }

  @Post('topics')
  @HttpCode(201)
  createTopic(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SaveForumTopicDto) {
    return this.forum.createTopic(principal.userId, dto.categoryId, dto.title, dto.body);
  }

  @Get('topics/:id')
  topic(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string, @Query() query: ForumPageDto) {
    return this.forum.topic(principal.userId, id, query.page ?? 1, query.limit ?? 20);
  }

  @Patch('topics/:id')
  updateTopic(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string, @Body() dto: PatchForumTopicDto) {
    return this.forum.updateTopic(principal.userId, id, dto.title, dto.body);
  }

  @Delete('topics/:id')
  @HttpCode(204)
  deleteTopic(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.forum.deleteTopic(principal.userId, id);
  }

  @Get('topics/:id/replies')
  replies(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string, @Query() query: ForumPageDto) {
    return this.forum.replies(principal.userId, id, query.page ?? 1, query.limit ?? 20);
  }

  @Post('topics/:id/replies')
  @HttpCode(201)
  createReply(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string, @Body() dto: SaveForumReplyDto) {
    return this.forum.createReply(principal.userId, id, dto.body);
  }

  @Patch('replies/:id')
  updateReply(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string, @Body() dto: SaveForumReplyDto) {
    return this.forum.updateReply(principal.userId, id, dto.body);
  }

  @Delete('replies/:id')
  @HttpCode(204)
  deleteReply(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.forum.deleteReply(principal.userId, id);
  }

  @Post('likes')
  like(@CurrentAuth() principal: AccessPrincipal, @Body() dto: ForumTargetDto) {
    return this.forum.like(principal.userId, dto.targetType, dto.targetId);
  }

  @Delete('likes')
  unlike(@CurrentAuth() principal: AccessPrincipal, @Body() dto: ForumTargetDto) {
    return this.forum.unlike(principal.userId, dto.targetType, dto.targetId);
  }

  @Post('reports')
  @HttpCode(201)
  report(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SaveForumReportDto) {
    return this.forum.report(principal.userId, dto.targetType, dto.targetId, dto.reason, dto.note);
  }

  @Get('me')
  me(@CurrentAuth() principal: AccessPrincipal, @Query() query: ForumPageDto) {
    return this.forum.me(principal.userId, query.page ?? 1, query.limit ?? 20);
  }

  @Put('me/profile')
  nickname(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SaveForumNicknameDto) {
    return this.forum.saveNickname(principal.userId, dto.nickname);
  }
}
