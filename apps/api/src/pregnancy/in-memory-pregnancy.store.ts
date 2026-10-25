import { randomUUID } from 'node:crypto';
import type { ContentPreferences, StoredWeekSize, WeekDevelopment } from '@yonababy/shared';
import { publishedContentRow, weekDevelopmentType, weekSizeType } from './published-content.js';
import { PREGNANCY_STATUS } from './pregnancy-audit.js';
import { defaultSpouseInviteDelayHours, openingSpouseReminder } from './spouse-reminder-plan.js';
import {
  ActivePregnancyConflict,
  type PregnancyAuditWrite,
  type PregnancyStore,
  type StoredPregnancy,
} from './pregnancy.store.js';

type AuditRow = PregnancyAuditWrite & { id: string; createdAt: string };

export type CatalogContentRow = {
  type: string;
  status: string;
  version: number;
  week: number;
  development: WeekDevelopment | null;
  size: StoredWeekSize | null;
};

export class InMemoryPregnancyStore implements PregnancyStore {
  readonly rows: StoredPregnancy[] = [];
  readonly audits: AuditRow[] = [];
  readonly preferences = new Map<string, ContentPreferences>();
  readonly activeThemes = new Set<string>();
  readonly weeks = new Map<number, WeekDevelopment>();
  readonly catalog: CatalogContentRow[] = [];
  readonly reminders = new Map<string, { setupCompletedAt: string; dueAt: string; status: string }>();
  failNextWrite = false;

  reminder(userId: string) {
    return this.reminders.get(userId) ?? null;
  }

  constructor(
    private readonly publishedCatalog?: (week: number) => WeekDevelopment | null,
  ) {}

  async findActive(userId: string): Promise<StoredPregnancy | null> {
    return this.rows.find((row) => row.userId === userId && row.status === PREGNANCY_STATUS.active) ?? null;
  }

  async findLatestBorn(userId: string): Promise<StoredPregnancy | null> {
    return latest(this.rows.filter((row) => row.userId === userId && row.status === PREGNANCY_STATUS.closed && row.birthDate));
  }

  async findLatestClosed(userId: string): Promise<StoredPregnancy | null> {
    return latest(this.rows.filter((row) => row.userId === userId && row.status === PREGNANCY_STATUS.closed && !row.birthDate));
  }

  async createActive(
    row: Pick<StoredPregnancy, 'userId' | 'startDate' | 'dueDate'>,
    now?: Date,
  ): Promise<StoredPregnancy> {
    return this.transaction(() => {
      if (this.rows.some((item) => item.userId === row.userId && item.status === PREGNANCY_STATUS.active)) {
        throw new ActivePregnancyConflict();
      }
      const plan = openingSpouseReminder(this.reminders.has(row.userId), now ?? null, defaultSpouseInviteDelayHours);
      if (plan) {
        this.reminders.set(row.userId, {
          setupCompletedAt: plan.setupCompletedAt.toISOString(),
          dueAt: plan.spouseReminderDueAt.toISOString(),
          status: plan.spouseReminderStatus,
        });
      }
      const created: StoredPregnancy = {
        id: randomUUID(),
        userId: row.userId,
        startDate: row.startDate,
        dueDate: row.dueDate,
        status: PREGNANCY_STATUS.active,
        closedAt: null,
        birthDate: null,
        babyName: null,
      };
      this.rows.push(created);
      return created;
    });
  }

  async updateActiveDates(
    id: string,
    userId: string,
    dates: Pick<StoredPregnancy, 'startDate' | 'dueDate'>,
    audit: PregnancyAuditWrite,
  ): Promise<void> {
    this.transaction(() => {
      const row = this.ownedActive(id, userId);
      row.startDate = dates.startDate;
      row.dueDate = dates.dueDate;
      this.audits.push(this.auditRow(audit));
    });
  }

  async updateBabyName(id: string, userId: string, babyName: string | null): Promise<boolean> {
    const row = this.rows.find((item) => item.id === id && item.userId === userId && item.status === PREGNANCY_STATUS.active);
    if (!row) {
      return false;
    }
    row.babyName = babyName;
    return true;
  }

  async recordBirth(
    id: string,
    userId: string,
    birthDate: string,
    babyName: string | null | undefined,
    audit: PregnancyAuditWrite,
  ): Promise<boolean> {
    return this.transaction(() => {
      const row = this.owned(id, userId);
      if (!row || row.birthDate) {
        return false;
      }
      row.status = PREGNANCY_STATUS.closed;
      row.closedAt = new Date().toISOString();
      row.birthDate = birthDate;
      if (babyName !== undefined) {
        row.babyName = babyName;
      }
      this.audits.push(this.auditRow(audit));
      return true;
    });
  }

  async correctBirth(
    id: string,
    userId: string,
    birthDate: string,
    babyName: string | null | undefined,
    audit: PregnancyAuditWrite,
  ): Promise<boolean> {
    return this.transaction(() => {
      const row = this.owned(id, userId);
      if (!row || row.status !== PREGNANCY_STATUS.closed || !row.birthDate) {
        return false;
      }
      row.birthDate = birthDate;
      if (babyName !== undefined) {
        row.babyName = babyName;
      }
      this.audits.push(this.auditRow(audit));
      return true;
    });
  }

  async undoBirth(id: string, userId: string, audit: PregnancyAuditWrite): Promise<boolean> {
    return this.transaction(() => {
      const row = this.owned(id, userId);
      if (!row?.birthDate) {
        return false;
      }
      if (this.rows.some((item) => item.userId === userId && item.status === PREGNANCY_STATUS.active)) {
        throw new ActivePregnancyConflict();
      }
      row.status = PREGNANCY_STATUS.active;
      row.birthDate = null;
      row.closedAt = null;
      this.audits.push(this.auditRow(audit));
      return true;
    });
  }

  async closeActive(id: string, userId: string, audit: PregnancyAuditWrite): Promise<boolean> {
    return this.transaction(() => {
      const row = this.rows.find((item) => item.id === id && item.userId === userId);
      if (!row || row.status !== PREGNANCY_STATUS.active) {
        return false;
      }
      row.status = PREGNANCY_STATUS.closed;
      row.closedAt = new Date().toISOString();
      this.audits.push(this.auditRow(audit));
      return true;
    });
  }

  async readPreferences(userId: string): Promise<ContentPreferences | null> {
    return this.preferences.get(userId) ?? null;
  }

  async savePreferences(userId: string, preferences: ContentPreferences): Promise<void> {
    const current = this.preferences.get(userId);
    const spiritTheme = preferences.spiritTheme === undefined ? current?.spiritTheme ?? null : preferences.spiritTheme;
    this.preferences.set(userId, { ...preferences, spiritTheme });
  }

  async hasActiveSpiritTheme(slug: string): Promise<boolean> {
    return this.activeThemes.has(slug);
  }

  async findPublishedWeek(week: number): Promise<WeekDevelopment | null> {
    if (this.catalog.some((row) => row.week === week)) {
      const row = publishedContentRow(this.catalog, week, weekDevelopmentType);
      if (!row?.development || row.development.week !== week || row.development.sources.length === 0) {
        return null;
      }
      return row.development;
    }
    if (this.publishedCatalog) {
      return this.publishedCatalog(week);
    }
    const found = this.weeks.get(week);
    if (!found || found.sources.length === 0) {
      return null;
    }
    return found;
  }

  async findPublishedWeekSize(week: number): Promise<StoredWeekSize | null> {
    const row = publishedContentRow(this.catalog, week, weekSizeType);
    if (!row?.size || row.size.week !== week) {
      return null;
    }
    return row.size;
  }

  private owned(id: string, userId: string): StoredPregnancy | undefined {
    return this.rows.find((item) => item.id === id && item.userId === userId);
  }

  private ownedActive(id: string, userId: string): StoredPregnancy {
    const row = this.rows.find((item) => item.id === id && item.userId === userId && item.status === PREGNANCY_STATUS.active);
    if (!row) {
      throw new ActivePregnancyConflict();
    }
    return row;
  }

  private auditRow(audit: PregnancyAuditWrite): AuditRow {
    return { ...audit, id: randomUUID(), createdAt: new Date().toISOString() };
  }

  private transaction<T>(work: () => T): T {
    const rows = this.rows.map((row) => ({ ...row }));
    const audits = this.audits.map((row) => ({ ...row }));
    try {
      const result = work();
      if (this.failNextWrite) {
        this.failNextWrite = false;
        throw new Error('forced write failure');
      }
      return result;
    } catch (error) {
      this.rows.splice(0, this.rows.length, ...rows);
      this.audits.splice(0, this.audits.length, ...audits);
      throw error;
    }
  }
}

function latest(rows: StoredPregnancy[]): StoredPregnancy | null {
  return [...rows].sort((left, right) => (right.closedAt ?? '').localeCompare(left.closedAt ?? ''))[0] ?? null;
}
