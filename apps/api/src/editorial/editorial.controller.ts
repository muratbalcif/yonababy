import { Body, Controller, Get, HttpCode, Param, Post, Put, UseGuards } from '@nestjs/common';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { NoteDto, SaveWeekDraftDto } from './dto/editorial.dto.js';
import { EditorialService } from './editorial.service.js';
import { SaveWeekSizeDto } from '../pregnancy/week-size.dto.js';
import { WeekSizeAdminService } from '../pregnancy/week-size-admin.service.js';

@Controller('admin/content')
@UseGuards(AccessTokenGuard)
export class EditorialController {
  constructor(private readonly editorial: EditorialService, private readonly weekSizes: WeekSizeAdminService) {}

  @Get('week-sizes/preview')
  weekSizePreview(@CurrentAuth() principal: AccessPrincipal) { return this.weekSizes.preview(principal.userId); }

  @Post('week-sizes/sync-drafts')
  @HttpCode(200)
  weekSizeSync(@CurrentAuth() principal: AccessPrincipal) { return this.weekSizes.syncDrafts(principal.userId); }

  @Get('week-sizes/:week')
  weekSize(@CurrentAuth() principal: AccessPrincipal, @Param('week') week: string) {
    return this.weekSizes.read(principal.userId, week);
  }

  @Put('week-sizes/:week')
  saveWeekSize(@CurrentAuth() principal: AccessPrincipal, @Param('week') week: string, @Body() dto: SaveWeekSizeDto) {
    return this.weekSizes.save(principal.userId, week, dto);
  }

  @Post('week-sizes/:week/revision')
  @HttpCode(200)
  reviseWeekSize(@CurrentAuth() principal: AccessPrincipal, @Param('week') week: string, @Body() dto: NoteDto) {
    return this.weekSizes.move(principal.userId, week, 'revision', dto.note);
  }

  @Post('week-sizes/:week/:action')
  @HttpCode(200)
  moveWeekSize(@CurrentAuth() principal: AccessPrincipal, @Param('week') week: string, @Param('action') action: string) {
    return this.weekSizes.move(principal.userId, week, action);
  }

  @Get('access')
  access(@CurrentAuth() principal: AccessPrincipal) {
    return this.editorial.access(principal.userId);
  }

  @Get('weeks')
  list(@CurrentAuth() principal: AccessPrincipal) {
    return this.editorial.list(principal.userId);
  }

  @Get('weeks/:week')
  read(@CurrentAuth() principal: AccessPrincipal, @Param('week') week: string) {
    return this.editorial.read(principal.userId, week);
  }

  @Put('weeks/:week')
  save(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('week') week: string,
    @Body() dto: SaveWeekDraftDto,
  ) {
    return this.editorial.save(principal.userId, week, dto);
  }

  @Post('weeks/:week/submit')
  @HttpCode(200)
  submit(@CurrentAuth() principal: AccessPrincipal, @Param('week') week: string) {
    return this.editorial.submit(principal.userId, week);
  }

  @Post('weeks/:week/review')
  @HttpCode(200)
  review(@CurrentAuth() principal: AccessPrincipal, @Param('week') week: string) {
    return this.editorial.startReview(principal.userId, week);
  }

  @Post('weeks/:week/revision')
  @HttpCode(200)
  revision(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('week') week: string,
    @Body() dto: NoteDto,
  ) {
    return this.editorial.requestRevision(principal.userId, week, dto.note);
  }

  @Post('weeks/:week/approve')
  @HttpCode(200)
  approve(@CurrentAuth() principal: AccessPrincipal, @Param('week') week: string) {
    return this.editorial.approve(principal.userId, week);
  }

  @Post('weeks/:week/publish')
  @HttpCode(200)
  publish(@CurrentAuth() principal: AccessPrincipal, @Param('week') week: string) {
    return this.editorial.publish(principal.userId, week);
  }

  @Post('weeks/:week/archive')
  @HttpCode(200)
  archive(@CurrentAuth() principal: AccessPrincipal, @Param('week') week: string) {
    return this.editorial.archive(principal.userId, week);
  }

  @Post('weeks/:week/comments')
  @HttpCode(201)
  comment(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('week') week: string,
    @Body() dto: NoteDto,
  ) {
    return this.editorial.comment(principal.userId, week, dto.note);
  }
}
