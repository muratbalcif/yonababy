import { Body, Controller, Get, HttpCode, Param, ParseUUIDPipe, Put, Query, UseGuards } from '@nestjs/common';
import { IsBoolean } from 'class-validator';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { BabyNameService } from './baby-name.service.js';
import { BabyNameQueryDto } from './dto/baby-name.dto.js';

class FavoriteBabyNameDto {
  @IsBoolean()
  favorite!: boolean;
}

@Controller('baby-names')
@UseGuards(AccessTokenGuard)
export class BabyNameController {
  constructor(private readonly names: BabyNameService) {}

  @Get('traits')
  traits() {
    return { items: this.names.traits() };
  }

  @Get()
  page(@CurrentAuth() principal: AccessPrincipal, @Query() query: BabyNameQueryDto) {
    return this.names.page(principal.userId, query);
  }

  @Put(':id/favorite')
  @HttpCode(200)
  favorite(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('id', ParseUUIDPipe) id: string,
    @Body() dto: FavoriteBabyNameDto,
  ) {
    return this.names.setFavorite(principal.userId, id, dto.favorite);
  }
}
