import { Inject, Injectable } from '@nestjs/common';
import {
  defaultContentPreferences,
  isContentPreferences,
  parseIsoDate,
  pregnancyDateMessages,
  parseBabyNameInput,
  pregnancyProfileFromDates,
  pregnancyTimeline,
  istanbulToday,
  formatIsoDate,
  isGestationalWeek,
  publicWeekSize,
  weekTiming,
  type ContentPreferences,
  type PregnancyDateKind,
  type PregnancyProfile,
  type WeekDevelopmentView,
} from '@yonababy/shared';
import { ApiError } from '../common/api-error.js';
import {
  PREGNANCY_AUDIT,
  pregnancyCloseAuditNote,
  pregnancyDateAuditNote,
  samePregnancyDates,
} from './pregnancy-audit.js';
import {
  ActivePregnancyConflict,
  PREGNANCY_STORE,
  type PregnancyStore,
} from './pregnancy.store.js';

@Injectable()
export class PregnancyService {
  constructor(@Inject(PREGNANCY_STORE) private readonly store: PregnancyStore) {}

  async read(userId: string, now = new Date()): Promise<PregnancyProfile | null> {
    const row = await this.store.findActive(userId);
    if (!row) {
      return null;
    }
    const startDate = parseIsoDate(row.startDate);
    const dueDate = parseIsoDate(row.dueDate);
    if (!startDate || !dueDate) {
      return null;
    }
    return { ...pregnancyProfileFromDates(startDate, dueDate, istanbulToday(now)), babyName: row.babyName };
  }

  async save(
    userId: string,
    input: { kind: PregnancyDateKind; date: string },
    now = new Date(),
  ): Promise<PregnancyProfile> {
    const date = parseIsoDate(input.date);
    const today = istanbulToday(now);
    if (!date) {
      throw new ApiError(400, 'validation_error', pregnancyDateMessages.invalid);
    }
    const result = pregnancyTimeline({ kind: input.kind, date }, today);
    if (!result.ok) {
      throw new ApiError(400, 'validation_error', pregnancyDateMessages[result.error]);
    }
    const dates = {
      startDate: formatIsoDate(result.timeline.startDate),
      dueDate: formatIsoDate(result.timeline.dueDate),
    };
    const existing = await this.store.findActive(userId);
    if (existing && samePregnancyDates(existing, dates)) {
      return { ...pregnancyProfileFromDates(result.timeline.startDate, result.timeline.dueDate, today), babyName: existing.babyName };
    }
    if (existing) {
      try {
        await this.store.updateActiveDates(existing.id, userId, dates, {
          actorId: userId,
          action: PREGNANCY_AUDIT.datesUpdated,
          targetId: existing.id,
          note: pregnancyDateAuditNote(existing, dates),
        });
      } catch (error) {
        if (error instanceof ActivePregnancyConflict) {
          throw new ApiError(404, 'not_found', 'Aktif gebelik yok.');
        }
        throw error;
      }
    } else {
      try {
        await this.store.createActive({ userId, ...dates });
      } catch (error) {
        if (error instanceof ActivePregnancyConflict) {
          throw new ApiError(409, 'conflict', 'Aktif gebelik zaten var.');
        }
        throw error;
      }
    }
    return { ...pregnancyProfileFromDates(result.timeline.startDate, result.timeline.dueDate, today), babyName: existing?.babyName ?? null };
  }

  async setBabyName(userId: string, raw: string | null, now = new Date()): Promise<PregnancyProfile> {
    const existing = await this.store.findActive(userId);
    if (!existing) {
      throw new ApiError(404, 'not_found', 'Aktif gebelik yok.');
    }
    const babyName = raw == null || raw.trim() === '' ? null : parseBabyNameInput(raw);
    if (raw != null && raw.trim() !== '' && !babyName) {
      throw new ApiError(400, 'validation_error', 'İsim 2-40 harf olabilir.');
    }
    const saved = await this.store.updateBabyName(existing.id, userId, babyName);
    if (!saved) {
      throw new ApiError(404, 'not_found', 'Aktif gebelik yok.');
    }
    const startDate = parseIsoDate(existing.startDate);
    const dueDate = parseIsoDate(existing.dueDate);
    if (!startDate || !dueDate) {
      throw new ApiError(404, 'not_found', 'Aktif gebelik yok.');
    }
    return { ...pregnancyProfileFromDates(startDate, dueDate, istanbulToday(now)), babyName };
  }

  async close(userId: string): Promise<{ status: 'closed' }> {
    const existing = await this.store.findActive(userId);
    if (!existing) {
      throw new ApiError(404, 'not_found', 'Aktif gebelik yok.');
    }
    const closed = await this.store.closeActive(existing.id, userId, {
      actorId: userId,
      action: PREGNANCY_AUDIT.closed,
      targetId: existing.id,
      note: pregnancyCloseAuditNote(),
    });
    if (!closed) {
      throw new ApiError(404, 'not_found', 'Aktif gebelik yok.');
    }
    return { status: 'closed' };
  }

  async readWeek(userId: string, rawWeek: string, now = new Date()): Promise<WeekDevelopmentView> {
    const week = Number(rawWeek);
    if (!isGestationalWeek(week)) {
      throw new ApiError(400, 'validation_error', 'Hafta 0 ile 41 arasında olmalı.');
    }
    const profile = await this.read(userId, now);
    const currentWeek = profile?.week ?? null;
    const [content, storedSize] = await Promise.all([
      this.store.findPublishedWeek(week),
      this.store.findPublishedWeekSize(week),
    ]);
    return {
      week,
      currentWeek,
      timing: weekTiming(week, currentWeek),
      content,
      size: publicWeekSize(storedSize, week),
    };
  }

  async readPreferences(userId: string): Promise<ContentPreferences> {
    const stored = await this.store.readPreferences(userId);
    return { ...defaultContentPreferences, ...stored, spiritTheme: stored?.spiritTheme ?? null };
  }

  async savePreferences(userId: string, preferences: ContentPreferences): Promise<ContentPreferences> {
    if (!isContentPreferences(preferences)) {
      throw new ApiError(400, 'validation_error', 'İçerik tercihleri geçersiz.');
    }
    if (typeof preferences.spiritTheme === 'string' && !(await this.store.hasActiveSpiritTheme(preferences.spiritTheme))) {
      throw new ApiError(400, 'validation_error', 'Tema yok veya kapalı.');
    }
    const current = await this.readPreferences(userId);
    const next = {
      ...preferences,
      spiritTheme: preferences.spiritTheme === undefined ? current.spiritTheme ?? null : preferences.spiritTheme,
    };
    await this.store.savePreferences(userId, next);
    return this.readPreferences(userId);
  }
}
