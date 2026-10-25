import { Body, Controller, Delete, Get, HttpCode, Param, ParseUUIDPipe, Patch, Post, Put, Query, UseGuards } from '@nestjs/common';
import { AccessTokenGuard, OptionalAccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth, OptionalAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { ForumPageDto, ForumTargetDto, PatchForumTopicDto, SaveForumNicknameDto, SaveForumReplyDto, SaveForumReportDto, SaveForumTopicDto } from './dto/forum.dto.js';
import { ForumService } from './forum.service.js';

@Controller('forum')
export class ForumController {
  constructor(private readonly forum: ForumService) {}

  @Get('categories')
  @UseGuards(OptionalAccessTokenGuard)
  categories() {
    return this.forum.categories();
  }

  @Get('topics')
  @UseGuards(OptionalAccessTokenGuard)
  topics(@OptionalAuth() principal: AccessPrincipal | null, @Query() query: ForumPageDto) {
    return this.forum.topics(principal?.userId ?? null, query.categoryId, query.page ?? 1, query.limit ?? 20, query.q, query.sort ?? 'latest');
  }

  @Post('topics')
  @UseGuards(AccessTokenGuard)
  @HttpCode(201)
  createTopic(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SaveForumTopicDto) {
    return this.forum.createTopic(principal.userId, dto.categoryId, dto.title, dto.body);
  }

  @Get('topics/:id')
  @UseGuards(OptionalAccessTokenGuard)
  topic(@OptionalAuth() principal: AccessPrincipal | null, @Param('id', ParseUUIDPipe) id: string, @Query() query: ForumPageDto) {
    return this.forum.topic(principal?.userId ?? null, id, query.page ?? 1, query.limit ?? 20, {
      roots: query.roots,
      focusReplyId: query.replyId,
    });
  }

  @Patch('topics/:id')
  @UseGuards(AccessTokenGuard)
  updateTopic(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string, @Body() dto: PatchForumTopicDto) {
    return this.forum.updateTopic(principal.userId, id, dto.title, dto.body);
  }

  @Delete('topics/:id')
  @UseGuards(AccessTokenGuard)
  @HttpCode(204)
  deleteTopic(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.forum.deleteTopic(principal.userId, id);
  }

  @Get('topics/:id/replies')
  @UseGuards(OptionalAccessTokenGuard)
  replies(@OptionalAuth() principal: AccessPrincipal | null, @Param('id', ParseUUIDPipe) id: string, @Query() query: ForumPageDto) {
    return this.forum.replies(principal?.userId ?? null, id, query.page ?? 1, query.limit ?? 20, {
      roots: query.roots,
      parentReplyId: query.parentReplyId,
    });
  }

  @Post('topics/:id/replies')
  @UseGuards(AccessTokenGuard)
  @HttpCode(201)
  createReply(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string, @Body() dto: SaveForumReplyDto) {
    return this.forum.createReply(principal.userId, id, dto.body, new Date(), dto.parentReplyId);
  }

  @Patch('replies/:id')
  @UseGuards(AccessTokenGuard)
  updateReply(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string, @Body() dto: SaveForumReplyDto) {
    return this.forum.updateReply(principal.userId, id, dto.body);
  }

  @Delete('replies/:id')
  @UseGuards(AccessTokenGuard)
  @HttpCode(204)
  deleteReply(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.forum.deleteReply(principal.userId, id);
  }

  @Post('likes')
  @UseGuards(AccessTokenGuard)
  like(@CurrentAuth() principal: AccessPrincipal, @Body() dto: ForumTargetDto) {
    return this.forum.like(principal.userId, dto.targetType, dto.targetId);
  }

  @Delete('likes')
  @UseGuards(AccessTokenGuard)
  unlike(@CurrentAuth() principal: AccessPrincipal, @Body() dto: ForumTargetDto) {
    return this.forum.unlike(principal.userId, dto.targetType, dto.targetId);
  }

  @Post('reports')
  @UseGuards(AccessTokenGuard)
  @HttpCode(201)
  report(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SaveForumReportDto) {
    return this.forum.report(principal.userId, dto.targetType, dto.targetId, dto.reason, dto.note);
  }

  @Post('topics/:id/follow')
  @UseGuards(AccessTokenGuard)
  follow(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.forum.follow(principal.userId, id);
  }

  @Delete('topics/:id/follow')
  @UseGuards(AccessTokenGuard)
  unfollow(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.forum.unfollow(principal.userId, id);
  }

  @Get('topics/:id/follow-status')
  @UseGuards(AccessTokenGuard)
  followStatus(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.forum.followStatus(principal.userId, id);
  }

  @Get('me/summary')
  @UseGuards(AccessTokenGuard)
  summary(@CurrentAuth() principal: AccessPrincipal) {
    return this.forum.summary(principal.userId);
  }

  @Get('me/topics')
  @UseGuards(AccessTokenGuard)
  myTopics(@CurrentAuth() principal: AccessPrincipal, @Query() query: ForumPageDto) {
    return this.forum.myTopics(principal.userId, query.page ?? 1, query.limit ?? 20);
  }

  @Get('me/comments')
  @UseGuards(AccessTokenGuard)
  myComments(@CurrentAuth() principal: AccessPrincipal, @Query() query: ForumPageDto) {
    return this.forum.myComments(principal.userId, query.page ?? 1, query.limit ?? 20);
  }

  @Get('me/replies')
  @UseGuards(AccessTokenGuard)
  directReplies(@CurrentAuth() principal: AccessPrincipal, @Query() query: ForumPageDto) {
    return this.forum.directReplies(principal.userId, query.page ?? 1, query.limit ?? 20);
  }

  @Get('me/following')
  @UseGuards(AccessTokenGuard)
  myFollowing(@CurrentAuth() principal: AccessPrincipal, @Query() query: ForumPageDto) {
    return this.forum.myFollowing(principal.userId, query.page ?? 1, query.limit ?? 20);
  }

  @Get('following')
  @UseGuards(AccessTokenGuard)
  following(@CurrentAuth() principal: AccessPrincipal, @Query() query: ForumPageDto) {
    return this.forum.following(principal.userId, query.page ?? 1, query.limit ?? 20, query.q);
  }

  @Get('me')
  @UseGuards(AccessTokenGuard)
  me(@CurrentAuth() principal: AccessPrincipal, @Query() query: ForumPageDto) {
    return this.forum.me(principal.userId, query.page ?? 1, query.limit ?? 20);
  }

  @Put('me/profile')
  @UseGuards(AccessTokenGuard)
  nickname(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SaveForumNicknameDto) {
    return this.forum.saveNickname(principal.userId, dto.nickname);
  }
}
