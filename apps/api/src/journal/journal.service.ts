import { randomUUID } from 'node:crypto';
import { Injectable } from '@nestjs/common';
import {
  isGestationalWeek,
  isJournalEntryType,
  journalDisplayTitle,
  journalPreview,
  journalToday,
  parseIsoDate,
  prepareJournalWrite,
  snapshotPregnancyAge,
  type JournalEntryType,
  type JournalMood,
} from '@yonababy/shared';
import { ApiError } from '../common/api-error.js';
import type { JournalDb, JournalListQuery, JournalRow } from './journal.db.js';

export type JournalEntryView = {
  id: string;
  title: string | null;
  displayTitle: string;
  body: string;
  preview: string;
  entryDate: string;
  pregnancyWeek: number | null;
  pregnancyDay: number | null;
  mood: JournalMood | null;
  entryType: JournalEntryType;
  createdAt: string;
  updatedAt: string;
};

export type JournalWrite = {
  title?: string | null;
  body?: string | null;
  entryDate?: string | null;
  mood?: string | null;
  entryType?: string | null;
};

export type JournalMediaCleanup = {
  releaseEntry(userId: string, entryId: string): Promise<void>;
};

@Injectable()
export class JournalService {
  constructor(
    private readonly db: JournalDb,
    private readonly media?: JournalMediaCleanup,
  ) {}

  async list(userId: string, query: JournalListQuery) {
    if (query.from && !parseIsoDate(query.from)) {
      throw new ApiError(400, 'journal_date', 'Başlangıç tarihi geçerli bir gün olmalıdır.');
    }
    if (query.to && !parseIsoDate(query.to)) {
      throw new ApiError(400, 'journal_date', 'Bitiş tarihi geçerli bir gün olmalıdır.');
    }
    if (query.from && query.to && query.from > query.to) {
      throw new ApiError(400, 'journal_range', 'Başlangıç tarihi bitişten sonra olamaz.');
    }
    if (query.week !== undefined && !isGestationalWeek(query.week)) {
      throw new ApiError(400, 'journal_week', 'Gebelik haftası 0 ile 41 arasında olmalıdır.');
    }
    const page = await this.db.list(userId, query);
    return {
      items: page.rows.map(toView),
      page: query.page,
      limit: query.limit,
      hasMore: page.hasMore,
    };
  }

  async read(userId: string, id: string): Promise<JournalEntryView> {
    const row = await this.owned(userId, id);
    return toView(row);
  }

  async create(userId: string, input: JournalWrite, now = new Date()): Promise<JournalEntryView> {
    const prepared = this.prepare(input, now);
    if (prepared.entryType === 'letter' && prepared.title === 'Bebeğime Not') {
      const existing = await this.db.findBabyNote(userId, prepared.entryDate);
      if (existing) {
        return this.update(userId, existing.id, { ...input, title: 'Bebeğime Not', entryType: 'letter', entryDate: prepared.entryDate }, now);
      }
    }
    const start = await this.db.activeStartDate(userId);
    const age = snapshotPregnancyAge(start, prepared.entryDate);
    const row = await this.db.insert({
      id: randomUUID(),
      userId,
      title: prepared.title,
      body: prepared.body,
      entryDate: prepared.entryDate,
      pregnancyWeek: age?.week ?? null,
      pregnancyDay: age?.day ?? null,
      mood: prepared.mood,
      entryType: prepared.entryType,
      createdAt: now.toISOString(),
    });
    return toView(row);
  }

  async update(userId: string, id: string, input: JournalWrite, now = new Date()): Promise<JournalEntryView> {
    const existing = await this.owned(userId, id);
    const prepared = this.prepare(
      {
        title: input.title === undefined ? existing.title : input.title,
        body: input.body === undefined ? existing.body : input.body,
        entryDate: input.entryDate === undefined ? existing.entryDate : input.entryDate,
        mood: input.mood === undefined ? existing.mood : input.mood,
        entryType: input.entryType === undefined ? existing.entryType : input.entryType,
      },
      now,
    );
    const sameDate = prepared.entryDate === existing.entryDate;
    const age = sameDate ? null : snapshotPregnancyAge(await this.db.activeStartDate(userId), prepared.entryDate);
    const row = await this.db.update(userId, id, {
      title: prepared.title,
      body: prepared.body,
      entryDate: prepared.entryDate,
      pregnancyWeek: sameDate ? existing.pregnancyWeek : (age?.week ?? null),
      pregnancyDay: sameDate ? existing.pregnancyDay : (age?.day ?? null),
      mood: prepared.mood,
      entryType: prepared.entryType,
      updatedAt: now.toISOString(),
    });
    if (!row) {
      throw new ApiError(404, 'journal_not_found', 'Anı bulunamadı.');
    }
    return toView(row);
  }

  async remove(userId: string, id: string): Promise<void> {
    await this.media?.releaseEntry(userId, id);
    const removed = await this.db.remove(userId, id);
    if (!removed) {
      throw new ApiError(404, 'journal_not_found', 'Anı bulunamadı.');
    }
  }

  private async owned(userId: string, id: string): Promise<JournalRow> {
    const row = await this.db.findOwned(userId, id);
    if (!row) {
      throw new ApiError(404, 'journal_not_found', 'Anı bulunamadı.');
    }
    return row;
  }

  private prepare(input: JournalWrite, now: Date) {
    const result = prepareJournalWrite({ ...input, today: journalToday(now) });
    if (!result.ok) {
      throw new ApiError(400, result.code, result.message);
    }
    return result.value;
  }
}

function toView(row: JournalRow): JournalEntryView {
  return {
    id: row.id,
    title: row.title,
    displayTitle: journalDisplayTitle(row.title, row.body, row.entryDate),
    body: row.body,
    preview: journalPreview(row.body),
    entryDate: row.entryDate,
    pregnancyWeek: row.pregnancyWeek,
    pregnancyDay: row.pregnancyDay,
    mood: row.mood,
    entryType: isJournalEntryType(row.entryType) ? row.entryType : 'note',
    createdAt: row.createdAt,
    updatedAt: row.updatedAt,
  };
}
