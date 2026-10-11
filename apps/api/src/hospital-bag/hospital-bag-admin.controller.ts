import { Body, Controller, Get, Param, ParseUUIDPipe, Patch, Post, UseGuards } from '@nestjs/common';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { SaveHospitalBagCategoryDto, SaveHospitalBagTemplateDto } from './dto/hospital-bag.dto.js';
import { HospitalBagAdminService } from './hospital-bag-admin.service.js';

@Controller('admin/hospital-bag')
@UseGuards(AccessTokenGuard)
export class HospitalBagAdminController {
  constructor(private readonly admin: HospitalBagAdminService) {}

  @Get()
  catalog(@CurrentAuth() principal: AccessPrincipal) {
    return this.admin.catalog(principal.userId);
  }

  @Post('categories')
  createCategory(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SaveHospitalBagCategoryDto) {
    return this.admin.saveCategory(principal.userId, dto);
  }

  @Patch('categories/:id')
  updateCategory(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('id', ParseUUIDPipe) id: string,
    @Body() dto: SaveHospitalBagCategoryDto,
  ) {
    return this.admin.saveCategory(principal.userId, dto, id);
  }

  @Post('items')
  createItem(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SaveHospitalBagTemplateDto) {
    return this.admin.saveItem(principal.userId, dto);
  }

  @Patch('items/:id')
  updateItem(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('id', ParseUUIDPipe) id: string,
    @Body() dto: SaveHospitalBagTemplateDto,
  ) {
    return this.admin.saveItem(principal.userId, dto, id);
  }
}
