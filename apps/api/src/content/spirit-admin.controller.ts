import { Body, Controller, Get, HttpCode, Param, Patch, Post, Query, UseGuards } from '@nestjs/common';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { SaveSpiritDto, SaveSpiritThemeDto, SpiritTransitionDto } from './dto/spirit.dto.js';
import { SpiritAdminService } from './spirit-admin.service.js';

@Controller('admin/content/spirit')
@UseGuards(AccessTokenGuard)
export class SpiritAdminController {
  constructor(private readonly spirit: SpiritAdminService) {}

  @Get()
  list(@CurrentAuth() principal: AccessPrincipal, @Query('type') type?: string, @Query('status') status?: string) {
    return this.spirit.list(principal.userId, type, status);
  }

  @Get('themes')
  themes(@CurrentAuth() principal: AccessPrincipal) {
    return this.spirit.themes(principal.userId);
  }

  @Post('themes')
  saveTheme(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SaveSpiritThemeDto) {
    return this.spirit.saveTheme(principal.userId, dto);
  }

  @Post()
  create(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SaveSpiritDto) {
    return this.spirit.create(principal.userId, dto);
  }

  @Get(':id')
  read(@CurrentAuth() principal: AccessPrincipal, @Param('id') id: string) {
    return this.spirit.read(principal.userId, id);
  }

  @Patch(':id')
  update(@CurrentAuth() principal: AccessPrincipal, @Param('id') id: string, @Body() dto: SaveSpiritDto) {
    return this.spirit.update(principal.userId, id, dto);
  }

  @Post(':id/transition')
  @HttpCode(200)
  transition(@CurrentAuth() principal: AccessPrincipal, @Param('id') id: string, @Body() dto: SpiritTransitionDto) {
    return this.spirit.transition(principal.userId, id, dto.action, dto.note ?? '');
  }
}
