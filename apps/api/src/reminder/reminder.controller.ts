import { Body, Controller, Delete, Get, HttpCode, Param, ParseUUIDPipe, Patch, Post, UseGuards } from '@nestjs/common';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { SaveReminderDto } from './dto/reminder.dto.js';
import { ReminderService } from './reminder.service.js';

@Controller('reminders')
@UseGuards(AccessTokenGuard)
export class ReminderController {
  constructor(private readonly reminders: ReminderService) {}

  @Get()
  list(@CurrentAuth() principal: AccessPrincipal) {
    return this.reminders.list(principal.userId);
  }

  @Post()
  @HttpCode(201)
  create(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SaveReminderDto) {
    return this.reminders.create(principal.userId, dto);
  }

  @Get(':id')
  read(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.reminders.read(principal.userId, id);
  }

  @Patch(':id')
  update(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('id', ParseUUIDPipe) id: string,
    @Body() dto: SaveReminderDto,
  ) {
    return this.reminders.update(principal.userId, id, dto);
  }

  @Delete(':id')
  @HttpCode(204)
  remove(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.reminders.remove(principal.userId, id);
  }
}
