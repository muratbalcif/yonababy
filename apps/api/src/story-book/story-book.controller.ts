import { Body, Controller, Get, HttpCode, Post, Query, Res, UseGuards } from '@nestjs/common';
import type { Response } from 'express';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { RestoreStoryPurchaseDto, VerifyStoryPurchaseDto } from './dto/story-book.dto.js';
import { StoryBookService } from './story-book.service.js';

@Controller('story-book')
@UseGuards(AccessTokenGuard)
export class StoryBookController {
  constructor(private readonly books: StoryBookService) {}

  @Get('purchase')
  status(@CurrentAuth() principal: AccessPrincipal) {
    return this.books.status(principal.userId);
  }

  @Post('purchase/verify')
  @HttpCode(200)
  verify(@CurrentAuth() principal: AccessPrincipal, @Body() dto: VerifyStoryPurchaseDto) {
    return this.books.verify(principal.userId, dto);
  }

  @Post('purchase/restore')
  @HttpCode(200)
  restore(@CurrentAuth() principal: AccessPrincipal, @Body() dto: RestoreStoryPurchaseDto) {
    return this.books.restore(
      principal.userId,
      dto.store,
      dto.purchases.map((purchase) => ({ ...purchase, store: dto.store })),
    );
  }

  @Get('preview')
  async preview(
    @CurrentAuth() principal: AccessPrincipal,
    @Query('title') title: string | undefined,
    @Res() response: Response,
  ) {
    const file = await this.books.preview(principal.userId, title);
    response.setHeader('Content-Type', 'application/pdf');
    response.setHeader('Content-Disposition', 'inline; filename="yonababy-on-izleme.pdf"');
    response.setHeader('Cache-Control', 'private, no-store');
    response.setHeader('X-Content-Type-Options', 'nosniff');
    response.send(file);
  }

  @Get('pdf')
  async pdf(
    @CurrentAuth() principal: AccessPrincipal,
    @Query('title') title: string | undefined,
    @Res() response: Response,
  ) {
    const file = await this.books.pdf(principal.userId, title);
    response.setHeader('Content-Type', 'application/pdf');
    response.setHeader('Content-Disposition', 'attachment; filename="benim-hamilelik-hikayem.pdf"');
    response.setHeader('Cache-Control', 'private, no-store');
    response.setHeader('X-Content-Type-Options', 'nosniff');
    response.send(file);
  }
}
