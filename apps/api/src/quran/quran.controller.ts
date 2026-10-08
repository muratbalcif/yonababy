import { Body, Controller, Get, HttpCode, Param, Patch, Post, Query, UseGuards } from '@nestjs/common';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { HadithListQueryDto, PublishHadithDto, SaveHadithEditorialDto, VerifyHadithDto } from './dto/hadith.dto.js';
import { HadithService } from './hadith.service.js';
import { QuranService } from './quran.service.js';

@Controller('admin/quran')
@UseGuards(AccessTokenGuard)
export class QuranController {
  constructor(
    private readonly quran: QuranService,
    private readonly hadith: HadithService,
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

  @Get('hadith')
  hadithList(@CurrentAuth() principal: AccessPrincipal, @Query() query: HadithListQueryDto) {
    return this.hadith.list(principal.userId, query.page, query.limit, query.q ?? '', {
      collection: query.collection,
      themeId: query.themeId,
      grade: query.grade,
      verified: query.verified,
      published: query.published,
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
