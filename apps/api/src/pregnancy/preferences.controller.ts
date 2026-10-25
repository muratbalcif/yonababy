import { Body, Controller, Get, Patch, UseGuards } from '@nestjs/common';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { SavePreferencesDto } from './dto/pregnancy.dto.js';
import { PregnancyService } from './pregnancy.service.js';

@Controller('preferences')
@UseGuards(AccessTokenGuard)
export class PreferencesController {
  constructor(private readonly pregnancy: PregnancyService) {}

  @Get()
  read(@CurrentAuth() principal: AccessPrincipal) {
    return this.pregnancy.readPreferences(principal.userId);
  }

  @Patch()
  save(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SavePreferencesDto) {
    return this.pregnancy.savePreferences(principal.userId, dto);
  }
}
