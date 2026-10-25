import { Body, Controller, Get, HttpCode, Param, Patch, Post, Query, UseGuards } from '@nestjs/common';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { HadithListQueryDto, PublishHadithDto, SaveHadithEditorialDto, TranslationSyncDto, VerifyHadithDto } from './dto/hadith.dto.js';
import { HadithService } from './hadith.service.js';
import { HadithTranslationService } from './hadith-translation.service.js';
import { QuranService } from './quran.service.js';

@Controller('admin/quran')
@UseGuards(AccessTokenGuard)
export class QuranController {
  constructor(
    private readonly quran: QuranService,
    private readonly hadith: HadithService,
    private readonly translation: HadithTranslationService,
  ) {}

  @Get('hadith/status')
  hadithStatus(@CurrentAuth() principal: AccessPrincipal) {
    return this.hadith.status(principal.userId);
  }

  @Post('hadith/sync')
  @HttpCode(202)
  syncHadith(@CurrentAuth() principal: AccessPrincipal) {
    return this.hadith.sync(principal.userId);
  }

  @Post('hadith/publish')
  @HttpCode(200)
  publishHadiths(@CurrentAuth() principal: AccessPrincipal) {
    return this.hadith.publishAll(principal.userId);
  }

  @Get('hadith/translation/status')
  translationStatus(@CurrentAuth() principal: AccessPrincipal) {
    return this.translation.status(principal.userId);
  }

  @Post('hadith/translation/sync')
  @HttpCode(202)
  translationSync(@CurrentAuth() principal: AccessPrincipal, @Body() dto: TranslationSyncDto) {
    return this.translation.sync(principal.userId, dto);
  }

  @Post('hadith/translation/retry-failed')
  @HttpCode(200)
  retryFailedTranslations(@CurrentAuth() principal: AccessPrincipal) {
    return this.translation.retryFailed(principal.userId);
  }

  @Post('hadith/translation/approve')
  @HttpCode(200)
  approveTranslations(@CurrentAuth() principal: AccessPrincipal) {
    return this.translation.approveAll(principal.userId);
  }

  @Post('hadith/translation/:jobId/cancel')
  cancelTranslation(@CurrentAuth() principal: AccessPrincipal, @Param('jobId') jobId: string) {
    return this.translation.cancel(principal.userId, jobId);
  }

  @Get('hadith')
  hadithList(@CurrentAuth() principal: AccessPrincipal, @Query() query: HadithListQueryDto) {
    return this.hadith.list(principal.userId, query.page, query.limit, query.q ?? '', {
      collection: query.collection,
      themeId: query.themeId,
      grade: query.grade,
      verified: query.verified,
      published: query.published,
      translationStatus: query.translationStatus,
    });
  }

  @Get('hadith/:id')
  hadithRead(@CurrentAuth() principal: AccessPrincipal, @Param('id') id: string) {
    return this.hadith.read(principal.userId, id);
  }

  @Patch('hadith/:id')
  saveHadith(@CurrentAuth() principal: AccessPrincipal, @Param('id') id: string, @Body() dto: SaveHadithEditorialDto) {
    return this.hadith.saveEditorial(principal.userId, id, dto);
  }

  @Post('hadith/:id/verify')
  @HttpCode(200)
  verifyHadith(@CurrentAuth() principal: AccessPrincipal, @Param('id') id: string, @Body() dto: VerifyHadithDto) {
    return this.hadith.verify(principal.userId, id, dto.note);
  }

  @Post('hadith/:id/publication')
  @HttpCode(200)
  publishHadith(@CurrentAuth() principal: AccessPrincipal, @Param('id') id: string, @Body() dto: PublishHadithDto) {
    return this.hadith.setPublication(principal.userId, id, dto.published);
  }

  @Post('hadith/:id/translation/approve')
  approveTranslation(@CurrentAuth() principal: AccessPrincipal, @Param('id') id: string) {
    return this.translation.approve(principal.userId, id);
  }

  @Post('hadith/:id/translation/reject')
  rejectTranslation(@CurrentAuth() principal: AccessPrincipal, @Param('id') id: string) {
    return this.translation.reject(principal.userId, id);
  }

  @Post('hadith/:id/translation/retranslate')
  @HttpCode(202)
  retranslate(@CurrentAuth() principal: AccessPrincipal, @Param('id') id: string, @Body() dto: TranslationSyncDto) {
    return this.translation.retranslate(principal.userId, id, dto.confirm === true);
  }

  @Post('hadith/:id/sync')
  @HttpCode(200)
  syncHadithOne(@CurrentAuth() principal: AccessPrincipal, @Param('id') id: string) {
    return this.hadith.syncOne(principal.userId, id);
  }

  @Post('sync')
  @HttpCode(200)
  sync(@CurrentAuth() principal: AccessPrincipal) {
    return this.quran.sync(principal.userId);
  }

  @Get('verses')
  verses(@CurrentAuth() principal: AccessPrincipal, @Query('q') query = '') {
    return this.quran.search(principal.userId, query);
  }
}
