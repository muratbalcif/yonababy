import { Body, Controller, Get, Param, ParseUUIDPipe, Patch, Post, Put, UseGuards } from '@nestjs/common';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { SaveHospitalBagCategoryDto, SaveHospitalBagGuideDto, SaveHospitalBagListDto, SaveHospitalBagListItemsDto, SaveHospitalBagTemplateDto } from './dto/hospital-bag.dto.js';
import { HospitalBagAdminService } from './hospital-bag-admin.service.js';

@Controller('admin/hospital-bag')
@UseGuards(AccessTokenGuard)
export class HospitalBagAdminController {
  constructor(private readonly admin: HospitalBagAdminService) {}

  @Post('sync-catalog')
  syncCatalog(@CurrentAuth() principal: AccessPrincipal) {
    return this.admin.syncCatalog(principal.userId);
  }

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

  @Post('lists')
  createList(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SaveHospitalBagListDto) {
    return this.admin.saveList(principal.userId, dto);
  }

  @Patch('lists/:id')
  updateList(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('id', ParseUUIDPipe) id: string,
    @Body() dto: SaveHospitalBagListDto,
  ) {
    return this.admin.saveList(principal.userId, dto, id);
  }

  @Put('lists/:id/items')
  saveListItems(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('id', ParseUUIDPipe) id: string,
    @Body() dto: SaveHospitalBagListItemsDto,
  ) {
    return this.admin.saveListItems(principal.userId, id, dto.itemIds);
  }

  @Post('guides')
  createGuide(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SaveHospitalBagGuideDto) {
    return this.admin.saveGuide(principal.userId, dto);
  }

  @Patch('guides/:id')
  updateGuide(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('id', ParseUUIDPipe) id: string,
    @Body() dto: SaveHospitalBagGuideDto,
  ) {
    return this.admin.saveGuide(principal.userId, dto, id);
  }
}
