import { Body, Controller, Delete, Get, HttpCode, Param, ParseUUIDPipe, Patch, Post, UseGuards } from '@nestjs/common';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { CoupleService } from './couple.service.js';
import { AcceptCoupleDto, CoupleTokenDto, InviteCoupleDto, SaveCoupleMemoryDto, SaveCoupleReminderDto } from './dto/couple.dto.js';

@Controller('couple-sharing')
@UseGuards(AccessTokenGuard)
export class CoupleController {
  constructor(private readonly couple: CoupleService) {}

  @Get()
  status(@CurrentAuth() principal: AccessPrincipal) {
    return this.couple.status(principal.userId);
  }

  @Get('invitations')
  invitations(@CurrentAuth() principal: AccessPrincipal) {
    return this.couple.invitations(principal.userId);
  }

  @Post('invitations')
  @HttpCode(201)
  invite(@CurrentAuth() principal: AccessPrincipal, @Body() dto: InviteCoupleDto) {
    return this.couple.invite(principal.userId, dto.email, dto.message);
  }

  @Post('invitations/preview')
  preview(@CurrentAuth() principal: AccessPrincipal, @Body() dto: CoupleTokenDto) {
    return this.couple.preview(principal.userId, dto.token);
  }

  @Post('invitations/:id/accept')
  accept(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string, @Body() dto: AcceptCoupleDto) {
    return this.couple.accept(principal.userId, id, dto.token, dto.confirm);
  }

  @Post('invitations/:id/decline')
  decline(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string, @Body() dto: CoupleTokenDto) {
    return this.couple.decline(principal.userId, id, dto.token);
  }

  @Post('invitations/:id/revoke')
  revoke(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.couple.revoke(principal.userId, id);
  }

  @Post('end')
  end(@CurrentAuth() principal: AccessPrincipal) {
    return this.couple.end(principal.userId);
  }

  @Post('leave')
  leave(@CurrentAuth() principal: AccessPrincipal) {
    return this.couple.leave(principal.userId);
  }

  @Get('space')
  space(@CurrentAuth() principal: AccessPrincipal) {
    return this.couple.space(principal.userId);
  }

  @Post('memories')
  @HttpCode(201)
  addMemory(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SaveCoupleMemoryDto) {
    return this.couple.addMemory(principal.userId, dto);
  }

  @Patch('memories/:id')
  changeMemory(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string, @Body() dto: SaveCoupleMemoryDto) {
    return this.couple.changeMemory(principal.userId, id, dto);
  }

  @Delete('memories/:id')
  @HttpCode(204)
  removeMemory(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.couple.removeMemory(principal.userId, id);
  }

  @Post('reminders')
  @HttpCode(201)
  addReminder(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SaveCoupleReminderDto) {
    return this.couple.addReminder(principal.userId, dto);
  }

  @Patch('reminders/:id')
  changeReminder(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string, @Body() dto: SaveCoupleReminderDto) {
    return this.couple.changeReminder(principal.userId, id, dto);
  }

  @Delete('reminders/:id')
  @HttpCode(204)
  removeReminder(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.couple.removeReminder(principal.userId, id);
  }
}
