import { Inject, Injectable } from '@nestjs/common';
import {
  birthDateIssue,
  birthDateMessages,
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
  pregnancyBirthAuditNote,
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
    if (row) {
      return this.activeProfile(row, now);
    }
    const born = await this.store.findLatestBorn(userId);
    return born ? this.bornProfile(born) : null;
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
    if (await this.store.findLatestBorn(userId)) {
      throw new ApiError(409, 'conflict', 'Doğum kaydı var. Yeni gebelik için önce doğum kaydını geri al.');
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
        await this.store.createActive({ userId, ...dates }, now);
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

  async recordBirth(
    userId: string,
    input: { birthDate: string; babyName?: string | null },
    now = new Date(),
  ): Promise<PregnancyProfile> {
    const babyName = this.babyName(input.babyName);
    const born = await this.store.findLatestBorn(userId);
    if (born) {
      this.assertBirthDate(input.birthDate, born.startDate, now);
      if (born.birthDate === input.birthDate && (babyName === undefined || babyName === born.babyName)) {
        return this.bornProfile(born);
      }
      throw new ApiError(409, 'conflict', 'Doğum kaydı zaten var.');
    }
    const target = (await this.store.findActive(userId)) ?? (await this.store.findLatestClosed(userId));
    if (!target) {
      throw new ApiError(404, 'not_found', 'Aktif gebelik yok.');
    }
    this.assertBirthDate(input.birthDate, target.startDate, now);
    const saved = await this.store.recordBirth(target.id, userId, input.birthDate, babyName, {
      actorId: userId,
      action: PREGNANCY_AUDIT.birthRecorded,
      targetId: target.id,
      note: pregnancyBirthAuditNote(input.birthDate, null),
    });
    if (!saved) {
      throw new ApiError(404, 'not_found', 'Aktif gebelik yok.');
    }
    const row = await this.store.findLatestBorn(userId);
    if (!row) {
      throw new ApiError(404, 'not_found', 'Aktif gebelik yok.');
    }
    return this.bornProfile(row);
  }

  async correctBirth(
    userId: string,
    input: { birthDate: string; babyName?: string | null },
    now = new Date(),
  ): Promise<PregnancyProfile> {
    const born = await this.store.findLatestBorn(userId);
    if (!born) {
      throw new ApiError(404, 'not_found', 'Doğum kaydı yok.');
    }
    this.assertBirthDate(input.birthDate, born.startDate, now);
    const babyName = this.babyName(input.babyName);
    const saved = await this.store.correctBirth(born.id, userId, input.birthDate, babyName, {
      actorId: userId,
      action: PREGNANCY_AUDIT.birthCorrected,
      targetId: born.id,
      note: pregnancyBirthAuditNote(input.birthDate, born.birthDate),
    });
    if (!saved) {
      throw new ApiError(404, 'not_found', 'Doğum kaydı yok.');
    }
    return this.bornProfile({
      ...born,
      birthDate: input.birthDate,
      babyName: babyName === undefined ? born.babyName : babyName,
    });
  }

  async undoBirth(userId: string, now = new Date()): Promise<PregnancyProfile> {
    const born = await this.store.findLatestBorn(userId);
    if (!born) {
      throw new ApiError(404, 'not_found', 'Doğum kaydı yok.');
    }
    try {
      const saved = await this.store.undoBirth(born.id, userId, {
        actorId: userId,
        action: PREGNANCY_AUDIT.birthUndone,
        targetId: born.id,
        note: pregnancyBirthAuditNote('', born.birthDate),
      });
      if (!saved) {
        throw new ApiError(404, 'not_found', 'Doğum kaydı yok.');
      }
    } catch (error) {
      if (error instanceof ActivePregnancyConflict) {
        throw new ApiError(409, 'conflict', 'Aktif gebelik zaten var.');
      }
      throw error;
    }
    const profile = await this.read(userId, now);
    if (!profile || profile.status !== 'active') {
      throw new ApiError(404, 'not_found', 'Doğum kaydı yok.');
    }
    return profile;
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

  private activeProfile(row: { startDate: string; dueDate: string; babyName: string | null }, now: Date): PregnancyProfile | null {
    const startDate = parseIsoDate(row.startDate);
    const dueDate = parseIsoDate(row.dueDate);
    if (!startDate || !dueDate) {
      return null;
    }
    return { ...pregnancyProfileFromDates(startDate, dueDate, istanbulToday(now)), babyName: row.babyName };
  }

  private bornProfile(row: { startDate: string; dueDate: string; birthDate: string | null; babyName: string | null }): PregnancyProfile {
    return {
      startDate: row.startDate,
      dueDate: row.dueDate,
      week: null,
      day: null,
      totalDays: null,
      daysRemaining: null,
      trimester: null,
      status: 'born',
      birthDate: row.birthDate,
      message: null,
      babyName: row.babyName,
    };
  }

  private assertBirthDate(birthDate: string, startDate: string, now: Date): void {
    const issue = birthDateIssue(birthDate, startDate, istanbulToday(now));
    if (issue) {
      throw new ApiError(400, 'validation_error', birthDateMessages[issue]);
    }
  }

  private babyName(raw: string | null | undefined): string | null | undefined {
    if (raw === undefined) {
      return undefined;
    }
    if (raw == null || raw.trim() === '') {
      return null;
    }
    const parsed = parseBabyNameInput(raw);
    if (!parsed) {
      throw new ApiError(400, 'validation_error', 'İsim 2-40 harf olabilir.');
    }
    return parsed;
  }
}
