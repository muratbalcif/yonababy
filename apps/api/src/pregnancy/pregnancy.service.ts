import { Inject, Injectable } from '@nestjs/common';
import {
  defaultContentPreferences,
  isContentPreferences,
  parseIsoDate,
  pregnancyDateMessages,
  pregnancyProfileFromDates,
  pregnancyTimeline,
  istanbulToday,
  formatIsoDate,
  isGestationalWeek,
  weekTiming,
  type ContentPreferences,
  type PregnancyDateKind,
  type PregnancyProfile,
  type WeekDevelopmentView,
} from '@yonababy/shared';
import { ApiError } from '../common/api-error.js';
import { PREGNANCY_STORE, type PregnancyStore } from './pregnancy.store.js';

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
    return pregnancyProfileFromDates(startDate, dueDate, istanbulToday(now));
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
    await this.store.saveActive({
      userId,
      startDate: formatIsoDate(result.timeline.startDate),
      dueDate: formatIsoDate(result.timeline.dueDate),
    });
    return pregnancyProfileFromDates(
      result.timeline.startDate,
      result.timeline.dueDate,
      today,
    );
  }

  async readWeek(userId: string, rawWeek: string, now = new Date()): Promise<WeekDevelopmentView> {
    const week = Number(rawWeek);
    if (!isGestationalWeek(week)) {
      throw new ApiError(400, 'validation_error', 'Hafta 0 ile 41 arasında olmalı.');
    }
    const profile = await this.read(userId, now);
    const currentWeek = profile?.week ?? null;
    return {
      week,
      currentWeek,
      timing: weekTiming(week, currentWeek),
      content: await this.store.findPublishedWeek(week),
    };
  }

  async readPreferences(userId: string): Promise<ContentPreferences> {
    return (await this.store.readPreferences(userId)) ?? defaultContentPreferences;
  }

  async savePreferences(userId: string, preferences: ContentPreferences): Promise<ContentPreferences> {
    if (!isContentPreferences(preferences)) {
      throw new ApiError(400, 'validation_error', 'İçerik tercihleri geçersiz.');
    }
    await this.store.savePreferences(userId, preferences);
    return preferences;
  }
}
