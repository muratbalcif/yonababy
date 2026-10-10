import { Body, Controller, Get, HttpCode, Param, Patch, Post, Res, UseGuards } from '@nestjs/common';
import type { Response } from 'express';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { RecordBirthDto, SaveBabyNameDto, SavePregnancyDto } from './dto/pregnancy.dto.js';
import { PregnancyService } from './pregnancy.service.js';

@Controller('pregnancy')
@UseGuards(AccessTokenGuard)
export class PregnancyController {
  constructor(private readonly pregnancy: PregnancyService) {}

  @Get()
  async read(@CurrentAuth() principal: AccessPrincipal, @Res({ passthrough: true }) response: Response) {
    const profile = await this.pregnancy.read(principal.userId);
    if (!profile) {
      response.status(204);
      return;
    }
    return profile;
  }

  @Post()
  @HttpCode(201)
  save(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SavePregnancyDto) {
    return this.pregnancy.save(principal.userId, dto);
  }

  @Patch('baby-name')
  setBabyName(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SaveBabyNameDto) {
    return this.pregnancy.setBabyName(principal.userId, dto.babyName ?? null);
  }

  @Post('close')
  @HttpCode(200)
  close(@CurrentAuth() principal: AccessPrincipal) {
    return this.pregnancy.close(principal.userId);
  }

  @Post('birth')
  @HttpCode(200)
  recordBirth(@CurrentAuth() principal: AccessPrincipal, @Body() dto: RecordBirthDto) {
    return this.pregnancy.recordBirth(principal.userId, dto);
  }

  @Patch('birth')
  correctBirth(@CurrentAuth() principal: AccessPrincipal, @Body() dto: RecordBirthDto) {
    return this.pregnancy.correctBirth(principal.userId, dto);
  }

  @Post('birth/undo')
  @HttpCode(200)
  undoBirth(@CurrentAuth() principal: AccessPrincipal) {
    return this.pregnancy.undoBirth(principal.userId);
  }

  @Get('weeks/:week')
  readWeek(@CurrentAuth() principal: AccessPrincipal, @Param('week') week: string) {
    return this.pregnancy.readWeek(principal.userId, week);
  }
}
