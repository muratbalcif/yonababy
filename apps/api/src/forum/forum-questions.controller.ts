import { Body, Controller, Delete, Get, HttpCode, Param, ParseUUIDPipe, Patch, Post, Put, Query, UseGuards } from '@nestjs/common';
import { AccessTokenGuard, OptionalAccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { AssignForumQuestionDto, ForumQuestionDayRangeDto, ForumQuestionListDto, PatchForumQuestionDto, SaveForumQuestionDto } from './dto/forum-questions.dto.js';
import { ForumQuestionService } from './forum-questions.service.js';

@Controller('forum')
export class ForumQuestionController {
  constructor(private readonly questions: ForumQuestionService) {}

  @Get('question-templates/daily')
  @UseGuards(OptionalAccessTokenGuard)
  daily() {
    return this.questions.daily();
  }

  @Get('question-templates')
  @UseGuards(OptionalAccessTokenGuard)
  list(@Query() query: ForumQuestionListDto) {
    return this.questions.list(query.categoryId);
  }
}

@Controller('forum/admin')
@UseGuards(AccessTokenGuard)
export class ForumQuestionAdminController {
  constructor(private readonly questions: ForumQuestionService) {}

  @Get('question-templates/daily')
  days(@CurrentAuth() principal: AccessPrincipal, @Query() query: ForumQuestionDayRangeDto) {
    return this.questions.adminDays(principal.userId, query.from, query.to);
  }

  @Put('question-templates/daily')
  assign(@CurrentAuth() principal: AccessPrincipal, @Body() dto: AssignForumQuestionDto) {
    return this.questions.assign(principal.userId, dto.date, dto.templateId);
  }

  @Delete('question-templates/daily/:date')
  clear(@CurrentAuth() principal: AccessPrincipal, @Param('date') date: string) {
    return this.questions.clear(principal.userId, date);
  }

  @Get('question-templates')
  list(@CurrentAuth() principal: AccessPrincipal, @Query() query: ForumQuestionListDto) {
    return this.questions.adminList(principal.userId, query.categoryId, query.q);
  }

  @Post('question-templates')
  @HttpCode(201)
  create(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SaveForumQuestionDto) {
    return this.questions.create(principal.userId, {
      categoryId: dto.categoryId,
      question: dto.question,
      description: dto.description ?? null,
      sortOrder: dto.sortOrder,
      isActive: dto.isActive,
      isFeatured: dto.isFeatured,
    });
  }

  @Patch('question-templates/:id')
  update(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string, @Body() dto: PatchForumQuestionDto) {
    return this.questions.update(principal.userId, id, dto);
  }

  @Delete('question-templates/:id')
  deactivate(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.questions.deactivate(principal.userId, id);
  }
}
