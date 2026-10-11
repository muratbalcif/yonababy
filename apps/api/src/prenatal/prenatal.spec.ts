import { describe, expect, it } from 'vitest';
import { prenatalReminderDue } from '@yonababy/shared';
import { MemoryObjectStorage } from '../storage/object-storage.js';
import type { PrismaService } from '../prisma/prisma.service.js';
import { PrenatalFileService, sniffPrenatalFile } from './prenatal-files.js';
import { PRENATAL_CATALOG } from './prenatal.catalog.js';
import type { PrenatalDb } from './prenatal.db.js';
import type { PrenatalAttachment, PrenatalDefinition, PrenatalPregnancy, PrenatalUserRow } from './prenatal.model.js';
import { PrenatalService } from './prenatal.service.js';
import { seedPrenatal } from './seed-prenatal.js';

const userA = '30000000-0000-4000-8000-000000000001';
const userB = '30000000-0000-4000-8000-000000000002';
const pregnancyA = '40000000-0000-4000-8000-000000000001';
const pregnancyBorn = '40000000-0000-4000-8000-000000000002';
const combinedId = '20000000-0000-4000-8000-000000000001';
const niptId = '20000000-0000-4000-8000-000000000002';
const now = new Date('2026-03-15T09:00:00.000Z');

function definition(id: string, code: string, group: string | null, startDay: number, endDay: number, recommendation = 'OPTIONAL_SCREENING'): PrenatalDefinition {
  return {
    id,
    code,
    titleTr: code,
    titleEn: code,
    descriptionTr: null,
    descriptionEn: null,
    startDay,
    endDay,
    category: 'screening',
    testKind: 'SCREENING',
    recommendationType: recommendation,
    screeningGroup: group,
    sourceName: 'rehber',
    sourceUrl: 'https://example.test/guide',
    guidelineVersion: '2026',
    isActive: true,
    sortOrder: 1,
    };
}

class MemoryPrenatal implements PrenatalDb {
  rowsByUser = new Map<string, PrenatalUserRow[]>();
  pregnancies = new Map<string, PrenatalPregnancy | null>();
  definitionRows: PrenatalDefinition[] = [
    definition(combinedId, 'COMBINED', 'ANEUPLOIDY', 77, 104),
    definition(niptId, 'NIPT', 'ANEUPLOIDY', 70, 146),
  ];
  attachments: PrenatalAttachment[] = [];

  definitions() { return Promise.resolve(this.definitionRows); }
  rows(userId: string) { return Promise.resolve(this.rowsByUser.get(userId) ?? []); }
  pregnancy(userId: string) { return Promise.resolve(this.pregnancies.get(userId) ?? null); }
  async save(row: PrenatalUserRow) {
    const list = this.rowsByUser.get(row.userId) ?? [];
    this.rowsByUser.set(row.userId, [...list.filter((item) => item.id !== row.id), row]);
  }
  async removeCustom(userId: string, id: string) {
    const list = this.rowsByUser.get(userId) ?? [];
    const row = list.find((item) => item.id === id && item.definitionId == null);
    if (!row) return false;
    this.rowsByUser.set(userId, list.filter((item) => item.id !== id));
    return true;
  }
  async addAttachment(row: PrenatalAttachment) { this.attachments.push(row); }
  async findAttachment(userId: string, id: string) {
    const row = this.attachments.find((item) => item.id === id);
    const owner = [...this.rowsByUser.values()].flat().find((item) => item.id === row?.userTestId);
    if (!row || owner?.userId !== userId) return null;
    return { ...row, userId };
  }
  async removeAttachment(userId: string, id: string) {
    const row = await this.findAttachment(userId, id);
    if (!row) return false;
    this.attachments = this.attachments.filter((item) => item.id !== id);
    return true;
  }
  dueReminders() { return Promise.resolve([]); }
  markReminderSent() { return Promise.resolve(); }
}

describe('prenatal tests', () => {
  it('keeps screening choices optional and unique', () => {
    const codes = PRENATAL_CATALOG.map((row) => row.code);
    expect(new Set(codes).size).toBe(codes.length);
    expect(codes).toHaveLength(18);
    const group = PRENATAL_CATALOG.filter((row) => row.screeningGroup === 'ANEUPLOIDY');
    expect(group.map((row) => row.code)).toEqual(['COMBINED', 'NIPT', 'TRIPLE', 'QUAD']);
    expect(group.every((row) => row.recommendationType === 'OPTIONAL_SCREENING')).toBe(true);
    expect(PRENATAL_CATALOG.find((row) => row.code === 'GBS')?.recommendationType).toBe('DOCTOR_DECISION');
  });

  it('does not mark a past window as a required gap', async () => {
    const db = new MemoryPrenatal();
    db.pregnancies.set(userA, { id: pregnancyA, startDate: '2025-01-01', status: 'active' });
    const view = await new PrenatalService(db).read(userA, now);
    const combined = view.calendar.find((item) => item.definitionId === combinedId);
    expect(combined?.pastWindow).toBe(true);
    expect(combined?.bucket).toBeNull();
    expect(combined?.mandatory).toBe(false);
    expect(combined?.alternative).toBe(true);
  });

  it('keeps the appointment when the pregnancy date changes', async () => {
    const db = new MemoryPrenatal();
    db.pregnancies.set(userA, { id: pregnancyA, startDate: '2026-01-01', status: 'active' });
    const service = new PrenatalService(db);
    const saved = await service.save(userA, {
      definitionId: combinedId,
      status: 'SCHEDULED',
      appointmentAt: '2026-04-02T09:00:00.000Z',
      reminderEnabled: true,
      reminderAt: '2026-04-01T06:00:00.000Z',
    }, now);
    const before = saved.scheduled[0];
    db.pregnancies.set(userA, { id: pregnancyA, startDate: '2026-02-01', status: 'active' });
    const after = await service.read(userA, now);
    const row = after.calendar.find((item) => item.id === before?.id);
    expect(row?.appointmentAt).toBe('2026-04-02T09:00:00.000Z');
    expect(row?.windowStart).not.toBe(before?.windowStart);
    expect(db.rowsByUser.get(userA)?.[0]?.appointmentAt).toBe('2026-04-02T09:00:00.000Z');
  });

  it('cancels the reminder when the appointment is cleared and hides another user', async () => {
    const db = new MemoryPrenatal();
    db.pregnancies.set(userA, { id: pregnancyA, startDate: '2026-01-01', status: 'active' });
    db.pregnancies.set(userB, { id: pregnancyBorn, startDate: '2026-01-01', status: 'born' });
    const service = new PrenatalService(db);
    const saved = await service.save(userA, {
      definitionId: combinedId,
      status: 'SCHEDULED',
      appointmentAt: '2026-04-02T09:00:00.000Z',
      reminderEnabled: true,
      reminderAt: '2026-04-01T06:00:00.000Z',
    }, now);
    const id = saved.scheduled[0]?.id ?? '';
    const cleared = await service.update(userA, id, { appointmentAt: null }, now);
    const row = cleared.calendar.find((item) => item.id === id);
    expect(row?.reminderEnabled).toBe(false);
    expect(row?.reminderAt).toBeNull();
    await expect(service.update(userB, id, { status: 'COMPLETED' }, now)).rejects.toMatchObject({ status: 404 });
  });

  it('keeps a born pregnancy record off a later active pregnancy', async () => {
    const db = new MemoryPrenatal();
    db.pregnancies.set(userA, { id: pregnancyA, startDate: '2026-01-01', status: 'active' });
    const service = new PrenatalService(db);
    await service.save(userA, { definitionId: combinedId, status: 'COMPLETED', completedAt: '2026-03-01T09:00:00.000Z' }, now);
    const stored = db.rowsByUser.get(userA)?.[0];
    if (stored) stored.pregnancyId = pregnancyBorn;
    const view = await service.read(userA, now);
    expect(view.calendar.find((item) => item.definitionId === combinedId)?.status).toBe('NOT_PLANNED');
    expect(db.rowsByUser.get(userA)?.[0]?.status).toBe('COMPLETED');
  });

  it('stores a file only for the owner', async () => {
    const db = new MemoryPrenatal();
    db.pregnancies.set(userA, { id: pregnancyA, startDate: '2026-01-01', status: 'active' });
    const service = new PrenatalService(db);
    const saved = await service.save(userA, { customTitle: 'Hekim notu', status: 'RESULT_PENDING' }, now);
    const id = saved.resultPending[0]?.id ?? '';
    const files = new PrenatalFileService(db, new MemoryObjectStorage());
    const pdf = new Uint8Array([0x25, 0x50, 0x44, 0x46, 0x2d, 0x31, 0x2e, 0x34]);
    expect(sniffPrenatalFile(pdf, 'text/plain')).toBeNull();
    const stored = await files.attach(userA, id, pdf, 'application/pdf', '../sonuc.pdf');
    expect(stored.url.startsWith('memory://')).toBe(true);
    expect(await files.open(userB, stored.id)).toBeNull();
    expect((await files.open(userA, stored.id))?.mimeType).toBe('application/pdf');
  });

  it('sends a reminder only inside the grace window', () => {
    const reminder = new Date('2026-04-01T06:00:00.000Z');
    expect(prenatalReminderDue(new Date('2026-04-01T06:10:00.000Z'), reminder, null)).toBe(true);
    expect(prenatalReminderDue(new Date('2026-04-01T21:00:00.000Z'), reminder, null)).toBe(false);
    expect(prenatalReminderDue(new Date('2026-04-01T06:10:00.000Z'), reminder, reminder)).toBe(false);
  });

  it('refuses the production seed and does not write user rows', async () => {
    const previous = process.env.NODE_ENV;
    process.env.NODE_ENV = 'production';
    try {
      await expect(seedPrenatal({ $transaction: () => Promise.reject(new Error('ran')) } as unknown as PrismaService)).resolves.toEqual({ definitions: 0 });
    } finally {
      process.env.NODE_ENV = previous;
    }
    const writes: string[] = [];
    const tx = {
      prenatalTestDefinition: { upsert: async () => { writes.push('definition'); } },
      userPrenatalTest: { deleteMany: async () => { writes.push('user'); } },
    };
    const prisma = { $transaction: async (work: (client: typeof tx) => Promise<unknown>) => work(tx) };
    const first = await seedPrenatal(prisma as unknown as PrismaService);
    const second = await seedPrenatal(prisma as unknown as PrismaService);
    expect(first).toEqual(second);
    expect(writes.filter((name) => name === 'definition')).toHaveLength(PRENATAL_CATALOG.length * 2);
    expect(writes).not.toContain('user');
  });
});
