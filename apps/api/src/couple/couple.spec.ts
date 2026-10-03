import { describe, expect, it } from 'vitest';
import { ApiError } from '../common/api-error.js';
import { hashToken, CoupleService } from './couple.service.js';
import { MemoryCoupleDb } from './memory-couple.db.js';
import type { CoupleReaders } from './couple.readers.js';

const now = new Date('2026-10-03T12:00:00.000Z');

function readers(): CoupleReaders & { journalCalls: string[] } {
  return {
    journalCalls: [],
    async account(userId) {
      const people: Record<string, { email: string | null; status: string; displayName: string }> = {
        owner: { email: 'owner@example.com', status: 'active', displayName: 'Ayşe' },
        guest: { email: null, status: 'guest', displayName: 'Misafir' },
        partner: { email: 'partner@example.com', status: 'active', displayName: 'Ali' },
        other: { email: 'other@example.com', status: 'active', displayName: 'Diğer' },
        owner2: { email: 'owner2@example.com', status: 'active', displayName: 'İkinci' },
      };
      return people[userId] ?? null;
    },
    async activePregnancy(userId) {
      if (userId === 'owner') {
        return { id: 'preg-1', week: 16, day: 2, dueDate: '2027-03-23' };
      }
      if (userId === 'owner2') {
        return { id: 'preg-2', week: 8, day: 1, dueDate: '2027-05-01' };
      }
      return null;
    },
    async daily() {
      return { date: '2026-10-03', title: 'Bugünün notu', summary: 'Özet', body: 'Gövde' };
    },
    async journal(userId) {
      this.journalCalls.push(userId);
      if (userId !== 'owner') {
        return [];
      }
      return [{ id: 'j1', displayTitle: 'İlk not', body: 'Kişisel anı', entryDate: '2026-09-01', pregnancyWeek: 12 }];
    },
  };
}

function service() {
  const db = new MemoryCoupleDb();
  const read = readers();
  return { db, read, couple: new CoupleService(db, read) };
}

async function code(promise: Promise<unknown>) {
  try {
    await promise;
  } catch (error) {
    expect(error).toBeInstanceOf(ApiError);
    return (error as ApiError).getResponse() as { code: string };
  }
  throw new Error('expected failure');
}

describe('couple sharing', () => {
  it('keeps the invite token out of storage and out of status', async () => {
    const { db, couple } = service();
    const created = await couple.invite('owner', 'Partner@Example.com', 'gel', now);
    const stored = db.invitations[0];
    expect(stored?.tokenHash).toBe(hashToken(created.token));
    expect(stored?.tokenHash).not.toBe(created.token);
    expect(JSON.stringify(await couple.status('owner'))).not.toContain(created.token);
    expect(created.delivery).toBe('unconfigured');
  });

  it('blocks a guest and a missing pregnancy', async () => {
    const { couple } = service();
    expect((await code(couple.invite('guest', 'a@b.co', undefined, now))).code).toBe('couple_account');
    expect((await code(couple.invite('partner', 'a@b.co', undefined, now))).code).toBe('couple_pregnancy');
  });

  it('accepts once for the invited email and then shares existing memories', async () => {
    const { couple, read } = service();
    const created = await couple.invite('owner', 'partner@example.com', undefined, now);
    expect((await code(couple.accept('partner', created.invitationId, created.token, false, now))).code).toBe('couple_confirm');
    expect((await code(couple.accept('other', created.invitationId, created.token, true, now))).code).toBe('couple_email');
    await couple.accept('partner', created.invitationId, created.token, true, now);
    expect((await code(couple.accept('partner', created.invitationId, created.token, true, now))).code).toBe('couple_not_found');
    const space = await couple.space('partner');
    expect(space.journal[0]?.body).toBe('Kişisel anı');
    expect(space.pregnancy?.week).toBe(16);
    expect(space.daily?.title).toBe('Bugünün notu');
    expect(read.journalCalls).toEqual(['owner']);
    expect(JSON.stringify(space)).not.toContain('owner@example.com');
  });

  it('rejects an expired, revoked, or second invite', async () => {
    const { couple } = service();
    const created = await couple.invite('owner', 'partner@example.com', undefined, now);
    expect((await code(couple.accept('partner', created.invitationId, created.token, true, new Date('2026-10-11T12:00:00.000Z')))).code).toBe('couple_expired');
    const again = await couple.invite('owner', 'partner@example.com', undefined, now);
    await couple.revoke('owner', again.invitationId, now);
    expect((await code(couple.accept('partner', again.invitationId, again.token, true, now))).code).toBe('couple_not_found');
    const open = await couple.invite('owner', 'partner@example.com', undefined, now);
    expect((await code(couple.invite('owner', 'other@example.com', undefined, now))).code).toBe('couple_taken');
    await couple.decline('partner', open.invitationId, open.token, now);
  });

  it('stops access when the owner ends or the partner leaves', async () => {
    const { couple, db } = service();
    const created = await couple.invite('owner', 'partner@example.com', undefined, now);
    await couple.accept('partner', created.invitationId, created.token, true, now);
    const memory = await couple.addMemory('owner', { body: 'Ortak not', entryDate: '2026-10-03' }, now);
    expect((await code(couple.changeMemory('partner', memory.id, { body: 'Değişti' }))).code).toBe('couple_not_found');
    const reminder = await couple.addReminder('partner', {
      title: 'Ultrason',
      time: '09:00',
      recurrenceType: 'once',
      onceDate: '2026-10-20',
      localNow: '2026-10-03T12:00',
      type: 'ultrasound',
    });
    expect((await code(couple.removeReminder('owner', reminder.id))).code).toBe('couple_not_found');
    await couple.end('owner', now);
    expect(db.memories).toHaveLength(1);
    expect((await code(couple.space('partner'))).code).toBe('couple_not_found');
    expect((await code(couple.space('owner'))).code).toBe('couple_not_found');
  });

  it('lets the partner leave without deleting the owner journal source', async () => {
    const { couple, read } = service();
    const created = await couple.invite('owner', 'partner@example.com', undefined, now);
    await couple.accept('partner', created.invitationId, created.token, true, now);
    await couple.leave('partner', now);
    expect((await code(couple.space('partner'))).code).toBe('couple_not_found');
    expect(await read.journal('owner')).toHaveLength(1);
  });

  it('refuses a second pregnancy for the same partner', async () => {
    const { couple } = service();
    const first = await couple.invite('owner', 'partner@example.com', undefined, now);
    await couple.accept('partner', first.invitationId, first.token, true, now);
    const second = await couple.invite('owner2', 'partner@example.com', undefined, now);
    expect((await code(couple.accept('partner', second.invitationId, second.token, true, now))).code).toBe('couple_taken');
  });
});
