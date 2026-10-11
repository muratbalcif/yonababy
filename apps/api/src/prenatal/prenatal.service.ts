import { randomUUID } from 'node:crypto';
import {
  cleanPrenatalNote,
  cleanPrenatalPlace,
  cleanPrenatalTitle,
  formatIsoDate,
  istanbulToday,
  isPrenatalStatus,
  parseIsoDate,
  pregnancyTimeline,
} from '@yonababy/shared';
import { ApiError } from '../common/api-error.js';
import { assemblePrenatal, rowInScope, type PrenatalView } from './prenatal.assemble.js';
import type { PrenatalDb } from './prenatal.db.js';
import type { PrenatalUserRow } from './prenatal.model.js';

export type PrenatalWrite = {
  definitionId?: string;
  customTitle?: string;
  status?: string;
  appointmentAt?: string | null;
  completedAt?: string | null;
  doctorName?: string | null;
  hospitalName?: string | null;
  notes?: string | null;
  reminderEnabled?: boolean;
  reminderAt?: string | null;
};

const CLOSED = new Set(['DECLINED', 'NOT_APPLICABLE', 'NOT_PLANNED']);

export class PrenatalService {
  constructor(private readonly db: PrenatalDb) {}

  read(userId: string, now = new Date()): Promise<PrenatalView> {
    return this.view(userId, now);
  }

  async save(userId: string, input: PrenatalWrite, now = new Date()): Promise<PrenatalView> {
    if (input.definitionId) return this.saveDefinition(userId, input.definitionId, input, now);
    if (!input.customTitle) throw new ApiError(400, 'validation_error', 'Özel kontrol için ad gerekir.');
    return this.saveCustom(userId, input, now);
  }

  async update(userId: string, id: string, input: PrenatalWrite, now = new Date()): Promise<PrenatalView> {
    const rows = await this.db.rows(userId);
    const current = rows.find((row) => row.id === id);
    if (!current) throw new ApiError(404, 'prenatal_not_found', 'Kayıt bulunamadı.');
    const next = this.merge(current, input, now);
    await this.db.save(next);
    return this.view(userId, now);
  }

  async remove(userId: string, id: string, now = new Date()): Promise<PrenatalView> {
    const removed = await this.db.removeCustom(userId, id);
    if (!removed) throw new ApiError(404, 'prenatal_not_found', 'Kayıt bulunamadı.');
    return this.view(userId, now);
  }

  private async saveDefinition(userId: string, definitionId: string, input: PrenatalWrite, now: Date): Promise<PrenatalView> {
    const definition = (await this.db.definitions()).find((item) => item.id === definitionId && item.isActive);
    if (!definition) throw new ApiError(404, 'prenatal_not_found', 'Tanım bulunamadı.');
    const pregnancy = await this.db.pregnancy(userId);
    const rows = await this.db.rows(userId);
    const existing = rows.find((row) => row.definitionId === definitionId && rowInScope(row, pregnancy?.id ?? null, rows)) ?? null;
    const base = existing ?? this.blank(userId, pregnancy?.id ?? null, definitionId, null, now);
    await this.db.save(this.merge(base, input, now));
    return this.view(userId, now);
  }

  private async saveCustom(userId: string, input: PrenatalWrite, now: Date): Promise<PrenatalView> {
    const title = cleanPrenatalTitle(input.customTitle ?? '');
    if (!title) throw new ApiError(400, 'validation_error', 'Kontrol adı geçersiz.');
    const pregnancy = await this.db.pregnancy(userId);
    const row = this.merge(this.blank(userId, pregnancy?.id ?? null, null, title, now), input, now);
    row.customTitle = title;
    await this.db.save(row);
    return this.view(userId, now);
  }

  private merge(current: PrenatalUserRow, input: PrenatalWrite, now: Date): PrenatalUserRow {
    const status = input.status ?? current.status;
    if (!isPrenatalStatus(status)) throw new ApiError(400, 'validation_error', 'Durum geçersiz.');
    const appointmentAt = input.appointmentAt === undefined ? current.appointmentAt : this.instant(input.appointmentAt);
    const completedAt = input.completedAt === undefined ? current.completedAt : this.instant(input.completedAt);
    const notes = input.notes === undefined ? current.notes : this.note(input.notes);
    let reminderEnabled = input.reminderEnabled ?? current.reminderEnabled;
    let reminderAt = input.reminderAt === undefined ? current.reminderAt : this.instant(input.reminderAt);
    let reminderSentAt = current.reminderSentAt;
    if (!appointmentAt || CLOSED.has(status)) {
      reminderEnabled = false;
      reminderAt = null;
      reminderSentAt = null;
    }
    if (reminderEnabled && !reminderAt) throw new ApiError(400, 'validation_error', 'Hatırlatma için tarih gerekir.');
    if (!reminderEnabled) reminderAt = null;
    if (reminderAt !== current.reminderAt) reminderSentAt = null;
    return {
      ...current,
      status,
      appointmentAt,
      completedAt,
      doctorName: this.place(input.doctorName, current.doctorName),
      hospitalName: this.place(input.hospitalName, current.hospitalName),
      notes,
      reminderEnabled,
      reminderAt,
      reminderSentAt,
      updatedAt: now.toISOString(),
    };
  }

  private blank(userId: string, pregnancyId: string | null, definitionId: string | null, customTitle: string | null, now: Date): PrenatalUserRow {
    const stamp = now.toISOString();
    return {
      id: randomUUID(),
      userId,
      pregnancyId,
      definitionId,
      customTitle,
      status: 'NOT_PLANNED',
      appointmentAt: null,
      completedAt: null,
      doctorName: null,
      hospitalName: null,
      notes: null,
      reminderEnabled: false,
      reminderAt: null,
      reminderSentAt: null,
      createdAt: stamp,
      updatedAt: stamp,
      attachments: [],
    };
  }

  private place(value: string | null | undefined, current: string | null): string | null {
    if (value === undefined) return current;
    if (value != null && value.trim().length > 120) throw new ApiError(400, 'validation_error', 'Ad çok uzun.');
    return cleanPrenatalPlace(value);
  }

  private note(value: string | null): string | null {
    const note = cleanPrenatalNote(value);
    if (value && value.trim() && !note) throw new ApiError(400, 'validation_error', 'Not çok uzun.');
    return note;
  }

  private instant(value: string | null): string | null {
    if (value == null || value === '') return null;
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) throw new ApiError(400, 'validation_error', 'Tarih geçersiz.');
    return date.toISOString();
  }

  private async view(userId: string, now: Date): Promise<PrenatalView> {
    const [definitions, rows, pregnancy] = await Promise.all([
      this.db.definitions(),
      this.db.rows(userId),
      this.db.pregnancy(userId),
    ]);
    const today = formatIsoDate(istanbulToday(now));
    const start = pregnancy ? parseIsoDate(pregnancy.startDate) : null;
    const timeline = start ? pregnancyTimeline({ kind: 'lastPeriod', date: start }, istanbulToday(now)) : null;
    const gestationalDay = timeline && timeline.ok ? timeline.timeline.totalDays : null;
    return assemblePrenatal(definitions, rows, pregnancy, gestationalDay, today);
  }
}
