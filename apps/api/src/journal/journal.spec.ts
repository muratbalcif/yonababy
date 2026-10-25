import { describe, expect, it } from 'vitest';
import { prepareJournalWrite } from '@yonababy/shared';
import { ApiError } from '../common/api-error.js';
import type { JournalDb, JournalInsert, JournalListQuery, JournalPatch, JournalRow } from './journal.db.js';
import { JournalService } from './journal.service.js';

class MemoryJournalDb implements JournalDb {
  rows: JournalRow[] = [];
  starts = new Map<string, string | null>();

  async activeStartDate(userId: string): Promise<string | null> {
    return this.starts.get(userId) ?? null;
  }

  async list(userId: string, query: JournalListQuery) {
    const matched = this.rows
      .filter((row) => row.userId === userId)
      .filter((row) => !query.from || row.entryDate >= query.from)
      .filter((row) => !query.to || row.entryDate <= query.to)
      .filter((row) => !query.entryType || row.entryType === query.entryType)
      .filter((row) => query.week === undefined || row.pregnancyWeek === query.week)
      .sort(compareRows);
    const start = (query.page - 1) * query.limit;
    const page = matched.slice(start, start + query.limit + 1);
    return { rows: page.slice(0, query.limit), hasMore: page.length > query.limit };
  }

  async findOwned(userId: string, id: string) {
    return this.rows.find((row) => row.userId === userId && row.id === id) ?? null;
  }

  async findBabyNote(userId: string, entryDate: string) {
    return this.rows.find((row) => row.userId === userId && row.entryDate === entryDate && row.entryType === 'letter' && row.title === 'Bebeğime Not') ?? null;
  }

  async insert(input: JournalInsert) {
    const row: JournalRow = { ...input, updatedAt: input.createdAt };
    this.rows.push(row);
    return row;
  }

  async update(userId: string, id: string, patch: JournalPatch) {
    const row = await this.findOwned(userId, id);
    if (!row) {
      return null;
    }
    Object.assign(row, patch);
    return row;
  }

  async remove(userId: string, id: string) {
    const index = this.rows.findIndex((row) => row.userId === userId && row.id === id);
    if (index < 0) {
      return false;
    }
    this.rows.splice(index, 1);
    return true;
  }
}

function compareRows(left: JournalRow, right: JournalRow): number {
  if (left.entryDate !== right.entryDate) {
    return right.entryDate.localeCompare(left.entryDate);
  }
  if (left.createdAt !== right.createdAt) {
    return right.createdAt.localeCompare(left.createdAt);
  }
  return right.id.localeCompare(left.id);
}

describe('journal', () => {
  const now = new Date('2026-10-03T12:00:00.000Z');

  it('rejects an empty note without repeating the text', () => {
    const result = prepareJournalWrite({ body: '   gizli   '.trim() ? '   ' : '   ', today: '2026-10-03' });
    expect(result.ok).toBe(false);
    if (!result.ok) {
      expect(result.code).toBe('journal_empty');
      expect(result.message).not.toContain('gizli');
    }
  });

  it('rejects an oversized note without copying it into the error', () => {
    const result = prepareJournalWrite({ body: `${'a'.repeat(4000)}SECRET`, today: '2026-10-03' });
    expect(result.ok).toBe(false);
    if (!result.ok) {
      expect(result.message).not.toContain('SECRET');
    }
  });

  it('creates, lists, updates and deletes a guest entry on the same user id', async () => {
    const db = new MemoryJournalDb();
    db.starts.set('guest', '2026-01-01');
    const service = new JournalService(db);
    const created = await service.create('guest', { body: 'İlk satır\nDevamı', mood: 'huzur' }, now);
    expect(created.title).toBeNull();
    expect(created.displayTitle).toBe('İlk satır');
    expect(created.pregnancyWeek).toBe(39);
    expect(created.pregnancyDay).toBe(2);
    expect(created.entryType).toBe('note');
    const listed = await service.list('guest', { page: 1, limit: 20 });
    expect(listed.items.map((item) => item.id)).toEqual([created.id]);
    const renamed = await service.update('guest', created.id, { title: 'Bugün' }, new Date('2026-10-03T13:00:00.000Z'));
    expect(renamed.title).toBe('Bugün');
    expect(renamed.pregnancyWeek).toBe(39);
    expect(renamed.pregnancyDay).toBe(2);
    expect(renamed.updatedAt).not.toBe(created.updatedAt);
    await service.remove('guest', created.id);
    await expect(service.read('guest', created.id)).rejects.toMatchObject({ status: 404 });
  });

  it('keeps the stored week when the pregnancy start changes and the entry date stays', async () => {
    const db = new MemoryJournalDb();
    db.starts.set('guest', '2026-01-01');
    const service = new JournalService(db);
    const created = await service.create('guest', { body: 'Not', entryDate: '2026-01-15' }, now);
    expect(created.pregnancyWeek).toBe(2);
    expect(created.pregnancyDay).toBe(0);
    db.starts.set('guest', '2026-02-01');
    const kept = await service.update('guest', created.id, { body: 'Not güncellendi' }, now);
    expect(kept.pregnancyWeek).toBe(2);
    expect(kept.pregnancyDay).toBe(0);
    const moved = await service.update('guest', created.id, { entryDate: '2026-02-15' }, now);
    expect(moved.pregnancyWeek).toBe(2);
    expect(moved.pregnancyDay).toBe(0);
  });

  it('allows an entry when the pregnancy week is unknown', async () => {
    const service = new JournalService(new MemoryJournalDb());
    const created = await service.create('guest', { body: 'Tarihsiz not' }, now);
    expect(created.pregnancyWeek).toBeNull();
    expect(created.pregnancyDay).toBeNull();
  });

  it('sorts newest entry dates first and pages the list', async () => {
    const db = new MemoryJournalDb();
    const service = new JournalService(db);
    await service.create('guest', { body: 'Eski', entryDate: '2026-10-01' }, new Date('2026-10-01T08:00:00.000Z'));
    await service.create('guest', { body: 'Yeni', entryDate: '2026-10-03' }, new Date('2026-10-03T08:00:00.000Z'));
    await service.create('guest', { body: 'Orta', entryDate: '2026-10-02' }, new Date('2026-10-02T08:00:00.000Z'));
    const first = await service.list('guest', { page: 1, limit: 2 });
    expect(first.items.map((item) => item.body)).toEqual(['Yeni', 'Orta']);
    expect(first.hasMore).toBe(true);
    const second = await service.list('guest', { page: 2, limit: 2 });
    expect(second.items.map((item) => item.body)).toEqual(['Eski']);
    expect(second.hasMore).toBe(false);
  });

  it('filters by type, week and date', async () => {
    const db = new MemoryJournalDb();
    db.starts.set('guest', '2026-01-01');
    const service = new JournalService(db);
    await service.create('guest', { body: 'Mektup', entryType: 'letter', entryDate: '2026-01-08' }, now);
    await service.create('guest', { body: 'Not', entryDate: '2026-01-20' }, now);
    const letters = await service.list('guest', { page: 1, limit: 20, entryType: 'letter' });
    expect(letters.items).toHaveLength(1);
    const week = await service.list('guest', { page: 1, limit: 20, week: 1 });
    expect(week.items.map((item) => item.body)).toEqual(['Mektup']);
    const range = await service.list('guest', { page: 1, limit: 20, from: '2026-01-15', to: '2026-01-31' });
    expect(range.items.map((item) => item.body)).toEqual(['Not']);
  });

  it('hides another user entry behind the same not-found response', async () => {
    const service = new JournalService(new MemoryJournalDb());
    const created = await service.create('owner', { body: 'Özel not' }, now);
    await expect(service.read('other', created.id)).rejects.toMatchObject({ status: 404 });
    await expect(service.update('other', created.id, { body: 'Değişmesin' }, now)).rejects.toMatchObject({ status: 404 });
    await expect(service.remove('other', created.id)).rejects.toMatchObject({ status: 404 });
    expect((await service.read('owner', created.id)).body).toBe('Özel not');
  });

  it('updates the same baby note instead of inserting a second letter', async () => {
    const db = new MemoryJournalDb();
    const service = new JournalService(db);
    const first = await service.create('guest', { title: 'Bebeğime Not', body: 'İlk cümle', entryType: 'letter', entryDate: '2026-10-03' }, now);
    const second = await service.create('guest', { title: 'Bebeğime Not', body: 'İkinci cümle', entryType: 'letter', entryDate: '2026-10-03' }, now);
    expect(second.id).toBe(first.id);
    expect(second.body).toBe('İkinci cümle');
    expect(second.entryType).toBe('letter');
    expect(db.rows).toHaveLength(1);
  });

  it('stores a feeling without a note and rejects an unknown feeling', async () => {
    const db = new MemoryJournalDb();
    db.starts.set('guest', '2026-07-14');
    const service = new JournalService(db);
    const created = await service.create('guest', { entryType: 'feeling', mood: 'happy', body: '' }, now);
    expect(created.entryType).toBe('feeling');
    expect(created.mood).toBe('happy');
    expect(created.body).toBe('');
    expect(created.pregnancyWeek).toBe(11);
    expect(created.pregnancyDay).toBe(4);
    const letter = await service.create('guest', { entryType: 'letter', body: 'Sevgili bebeğim' }, now);
    expect(letter.entryType).toBe('letter');
    expect(letter.pregnancyWeek).toBe(11);
    await expect(service.create('guest', { entryType: 'feeling', body: 'Açıklama' }, now)).rejects.toSatisfy((error: unknown) => {
      return error instanceof ApiError && (error.getResponse() as { code?: string; message?: string }).code === 'journal_mood' && !(error.getResponse() as { message?: string }).message?.includes('Açıklama');
    });
    await expect(service.create('guest', { body: 'Not', mood: 'diagnosis' }, now)).rejects.toMatchObject({ status: 400 });
    const own = await service.read('guest', created.id);
    expect(own.mood).toBe('happy');
    await expect(service.read('other', created.id)).rejects.toMatchObject({ status: 404 });
  });

  it('rejects a future date and an unknown mood', async () => {
    const service = new JournalService(new MemoryJournalDb());
    await expect(service.create('guest', { body: 'Yarın', entryDate: '2026-10-04' }, now)).rejects.toMatchObject({ status: 400 });
    await expect(service.create('guest', { body: 'Not', mood: 'teşhis' }, now)).rejects.toMatchObject({ status: 400 });
    await expect(service.list('guest', { page: 1, limit: 20, from: '2026-02-31' })).rejects.toMatchObject({ status: 400 });
  });
});
