import { describe, expect, it } from 'vitest';
import { nextReminderSlot, prepareReminder } from '@yonababy/shared';
import type { ReminderDb, ReminderPatch, ReminderRow } from './reminder.db.js';
import { ReminderService } from './reminder.service.js';

class MemoryReminderDb implements ReminderDb {
  rows: ReminderRow[] = [];

  async list(userId: string) {
    return this.rows.filter((row) => row.userId === userId);
  }

  async count(userId: string) {
    return (await this.list(userId)).length;
  }

  async findOwned(userId: string, id: string) {
    return this.rows.find((row) => row.userId === userId && row.id === id) ?? null;
  }

  async insert(row: ReminderRow) {
    this.rows.push(row);
    return row;
  }

  async update(userId: string, id: string, patch: ReminderPatch) {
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

describe('reminders', () => {
  const now = new Date('2026-10-03T09:00:00.000Z');
  const localNow = '2026-10-03T12:00';

  it('rejects an empty or oversized title without copying the text', () => {
    const empty = prepareReminder({ title: '  ', time: '09:00', recurrenceType: 'daily', localNow });
    const long = prepareReminder({ title: `${'a'.repeat(80)}SECRET`, time: '09:00', recurrenceType: 'daily', localNow });
    expect(empty.ok).toBe(false);
    expect(long.ok).toBe(false);
    if (!long.ok) {
      expect(long.message).not.toContain('SECRET');
    }
  });

  it('rejects a past one-time reminder, a bad clock and weekly days that are missing', () => {
    expect(prepareReminder({ title: 'Randevu', time: '09:00', recurrenceType: 'once', onceDate: '2026-10-03', localNow }).ok).toBe(false);
    expect(prepareReminder({ title: 'Randevu', time: '25:00', recurrenceType: 'daily', localNow }).ok).toBe(false);
    expect(prepareReminder({ title: 'Yürüyüş', time: '09:00', recurrenceType: 'weekly', recurrenceDays: [], localNow }).ok).toBe(false);
    expect(prepareReminder({ title: 'Yürüyüş', time: '09:00', recurrenceType: 'custom', recurrenceDays: [1, 1], localNow }).ok).toBe(false);
  });

  it('plans the next future slot and skips a disabled reminder', () => {
    const daily = prepareReminder({ title: 'Su molası', time: '09:00', recurrenceType: 'daily', localNow });
    const weekly = prepareReminder({ title: 'Yürüyüş', time: '18:00', recurrenceType: 'weekly', recurrenceDays: [1], localNow });
    expect(daily.ok && nextReminderSlot(daily.value, localNow)).toEqual({ date: '2026-10-04', time: '09:00' });
    expect(weekly.ok && nextReminderSlot(weekly.value, localNow)).toEqual({ date: '2026-10-05', time: '18:00' });
    if (daily.ok) {
      expect(nextReminderSlot({ ...daily.value, isEnabled: false }, localNow)).toBeNull();
      expect(nextReminderSlot({ ...daily.value, time: '13:00' }, localNow)).toEqual({ date: '2026-10-03', time: '13:00' });
    }
  });

  it('keeps a guest reminder on that user and hides it from another user', async () => {
    const service = new ReminderService(new MemoryReminderDb());
    const created = await service.create('guest', {
      title: 'Su molası',
      time: '13:00',
      recurrenceType: 'daily',
      localNow,
    }, now);
    expect(created.type).toBe('custom');
    const listed = await service.list('guest');
    expect(listed.items).toHaveLength(1);
    await expect(service.read('other', created.id)).rejects.toMatchObject({ status: 404 });
    await expect(service.update('other', created.id, { title: 'Değişmesin' }, now)).rejects.toMatchObject({ status: 404 });
    await expect(service.remove('other', created.id)).rejects.toMatchObject({ status: 404 });
    const paused = await service.update('guest', created.id, { isEnabled: false }, now);
    expect(paused.isEnabled).toBe(false);
    await service.remove('guest', created.id);
    expect((await service.list('guest')).items).toHaveLength(0);
  });
});
