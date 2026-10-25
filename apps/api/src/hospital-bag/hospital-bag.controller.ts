import { Body, Controller, Delete, Get, HttpCode, Param, ParseUUIDPipe, Patch, Post, UseGuards } from '@nestjs/common';
import { ApiError } from '../common/api-error.js';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { AddHospitalBagItemDto, ApplyHospitalBagListDto, PatchHospitalBagItemDto } from './dto/hospital-bag.dto.js';
import { HospitalBagService } from './hospital-bag.service.js';

@Controller('hospital-bag')
@UseGuards(AccessTokenGuard)
export class HospitalBagController {
  constructor(private readonly bags: HospitalBagService) {}

  @Get('categories')
  categories() {
    return this.bags.categories();
  }

  @Get('lists')
  lists() {
    return this.bags.lists();
  }

  @Get('lists/:code')
  list(@Param('code') code: string) {
    return this.bags.list(code);
  }

  @Post('lists/:code')
  @HttpCode(200)
  applyList(@CurrentAuth() principal: AccessPrincipal, @Param('code') code: string, @Body() dto: ApplyHospitalBagListDto) {
    return this.bags.applyList(principal.userId, code, dto.itemIds);
  }

  @Get('guides')
  guides() {
    return this.bags.guides();
  }

  @Get()
  read(@CurrentAuth() principal: AccessPrincipal) {
    return this.bags.read(principal.userId);
  }

  @Post('items')
  @HttpCode(200)
  add(@CurrentAuth() principal: AccessPrincipal, @Body() dto: AddHospitalBagItemDto) {
    if (dto.templateItemId) {
      return this.bags.addTemplate(principal.userId, {
        templateItemId: dto.templateItemId,
        status: dto.status,
        quantity: dto.quantity,
        note: dto.note,
        removed: dto.removed,
      });
    }
    if (!dto.categoryId || !dto.customName) {
      throw new ApiError(400, 'validation_error', 'Özel ürün için kategori ve ad gerekir.');
    }
    return this.bags.addCustom(principal.userId, {
      categoryId: dto.categoryId,
      customName: dto.customName,
      quantity: dto.quantity,
      note: dto.note,
    });
  }

  @Patch('items/:id')
  update(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('id', ParseUUIDPipe) id: string,
    @Body() dto: PatchHospitalBagItemDto,
  ) {
    return this.bags.update(principal.userId, id, dto);
  }

  @Delete('items/:id')
  remove(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.bags.remove(principal.userId, id);
  }

  @Post('reset')
  @HttpCode(200)
  reset(@CurrentAuth() principal: AccessPrincipal) {
    return this.bags.reset(principal.userId);
  }
}
