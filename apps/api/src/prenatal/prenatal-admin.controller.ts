import { Body, Controller, Get, Param, ParseUUIDPipe, Patch, Post, UseGuards } from '@nestjs/common';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { SavePrenatalDefinitionDto } from './dto/prenatal.dto.js';
import { PrenatalAdminService } from './prenatal-admin.service.js';

@Controller('admin/prenatal-tests')
@UseGuards(AccessTokenGuard)
export class PrenatalAdminController {
  constructor(private readonly admin: PrenatalAdminService) {}

  @Post('sync-catalog')
  syncCatalog(@CurrentAuth() principal: AccessPrincipal) {
    return this.admin.syncCatalog(principal.userId);
  }

  @Get()
  catalog(@CurrentAuth() principal: AccessPrincipal) {
    return this.admin.catalog(principal.userId);
  }

  @Post()
  create(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SavePrenatalDefinitionDto) {
    return this.admin.save(principal.userId, dto);
  }

  @Patch(':id')
  update(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('id', ParseUUIDPipe) id: string,
    @Body() dto: SavePrenatalDefinitionDto,
  ) {
    return this.admin.save(principal.userId, dto, id);
  }
}
