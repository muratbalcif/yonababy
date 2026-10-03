import { Body, Controller, Delete, Get, HttpCode, Param, ParseUUIDPipe, Patch, Post, Query, UseGuards } from '@nestjs/common';
import { JOURNAL_PAGE_MAX, isJournalEntryType } from '@yonababy/shared';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { ListJournalQueryDto, SaveJournalDto } from './dto/journal.dto.js';
import { JournalService } from './journal.service.js';

@Controller('journal')
@UseGuards(AccessTokenGuard)
export class JournalController {
  constructor(private readonly journal: JournalService) {}

  @Get()
  list(@CurrentAuth() principal: AccessPrincipal, @Query() query: ListJournalQueryDto) {
    return this.journal.list(principal.userId, {
      from: query.from,
      to: query.to,
      entryType: query.type && isJournalEntryType(query.type) ? query.type : undefined,
      week: query.week,
      page: query.page ?? 1,
      limit: query.limit ?? JOURNAL_PAGE_MAX,
    });
  }

  @Post()
  @HttpCode(201)
  create(@CurrentAuth() principal: AccessPrincipal, @Body() dto: SaveJournalDto) {
    return this.journal.create(principal.userId, dto);
  }

  @Get(':id')
  read(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.journal.read(principal.userId, id);
  }

  @Patch(':id')
  update(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('id', ParseUUIDPipe) id: string,
    @Body() dto: SaveJournalDto,
  ) {
    return this.journal.update(principal.userId, id, dto);
  }

  @Delete(':id')
  @HttpCode(204)
  remove(@CurrentAuth() principal: AccessPrincipal, @Param('id', ParseUUIDPipe) id: string) {
    return this.journal.remove(principal.userId, id);
  }
}
