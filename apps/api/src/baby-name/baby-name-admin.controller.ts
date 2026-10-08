import { Body, Controller, Get, HttpCode, Param, ParseUUIDPipe, Patch, Post, Query, UseGuards } from '@nestjs/common';
import { IsArray, IsOptional, IsString, MaxLength } from 'class-validator';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { BabyNameAdminService } from './baby-name-admin.service.js';

class SaveAdminBabyNameDto {
  @IsString()
  @MaxLength(40)
  name!: string;

  @IsString()
  @MaxLength(20)
  gender!: string;

  @IsOptional()
  @IsString()
  @MaxLength(40)
  origin?: string;

  @IsOptional()
  @IsString()
  @MaxLength(280)
  meaning?: string;

  @IsOptional()
  @IsArray()
  @IsString({ each: true })
  traits?: string[];
}

class AdminBabyNameQueryDto {
  @IsOptional()
  @IsString()
  @MaxLength(40)
  search?: string;

  @IsOptional()
  @IsString()
  @MaxLength(10)
  active?: string;

  @IsOptional()
  @IsString()
  @MaxLength(120)
  cursor?: string;
}

@Controller('admin/baby-names')
@UseGuards(AccessTokenGuard)
export class BabyNameAdminController {
  constructor(private readonly names: BabyNameAdminService) {}

  @Get()
  list(@CurrentAuth() principal: AccessPrincipal, @Query() query: AdminBabyNameQueryDto) {
    return this.names.list(principal.userId, query);
  }

  @Get(':id')
  get(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.names.get(principal.userId, id);
  }

  @Post()
  create(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SaveAdminBabyNameDto) {
    return this.names.create(principal.userId, dto);
  }

  @Patch(':id')
  update(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('id', ParseUUIDPipe) id: string,
    @Body() dto: SaveAdminBabyNameDto,
  ) {
    return this.names.update(principal.userId, id, dto);
  }

  @Post(':id/publish')
  @HttpCode(200)
  publish(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.names.setActive(principal.userId, id, true);
  }

  @Post(':id/archive')
  @HttpCode(200)
  archive(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.names.setActive(principal.userId, id, false);
  }
}
