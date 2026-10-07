import { Controller, Delete, Get, HttpCode, Param, Post, Query, UseGuards } from '@nestjs/common';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { ContentService } from './content.service.js';
import { ListContentQuery, RefreshJourneyQuery } from './dto/list-content.dto.js';

@Controller('content')
@UseGuards(AccessTokenGuard)
export class ContentController {
  constructor(private readonly content: ContentService) {}

  @Get('themes')
  themes() {
    return this.content.themes();
  }

  @Get('favorites')
  favorites(@CurrentAuth() principal: AccessPrincipal) {
    return this.content.favorites(principal.userId);
  }

  @Get('history')
  history(@CurrentAuth() principal: AccessPrincipal) {
    return this.content.history(principal.userId);
  }

  @Get('journey')
  journey(@CurrentAuth() principal: AccessPrincipal) {
    return this.content.journey(principal.userId);
  }

  @Get('journey/refresh')
  refreshJourney(@CurrentAuth() principal: AccessPrincipal, @Query() query: RefreshJourneyQuery) {
    return this.content.refreshJourney(principal.userId, query.role, query.exclude);
  }

  @Get('birth-preparation')
  birthPreparation(@CurrentAuth() principal: AccessPrincipal) {
    return this.content.birthPreparation(principal.userId);
  }

  @Get()
  list(@CurrentAuth() principal: AccessPrincipal, @Query() query: ListContentQuery) {
    return this.content.list(principal.userId, query.type, query.theme, query.offset ?? 0);
  }

  @Post(':id/favorite')
  @HttpCode(200)
  addFavorite(@CurrentAuth() principal: AccessPrincipal, @Param('id') id: string) {
    return this.content.addFavorite(principal.userId, id);
  }

  @Delete(':id/favorite')
  removeFavorite(@CurrentAuth() principal: AccessPrincipal, @Param('id') id: string) {
    return this.content.removeFavorite(principal.userId, id);
  }

  @Get(':id')
  read(@CurrentAuth() principal: AccessPrincipal, @Param('id') id: string) {
    return this.content.read(principal.userId, id);
  }
}
