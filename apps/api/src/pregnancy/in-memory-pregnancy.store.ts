import { randomUUID } from 'node:crypto';
import type { ContentPreferences, WeekDevelopment } from '@yonababy/shared';
import { PREGNANCY_STATUS } from './pregnancy-audit.js';
import {
  ActivePregnancyConflict,
  type PregnancyAuditWrite,
  type PregnancyStore,
  type StoredPregnancy,
} from './pregnancy.store.js';

type AuditRow = PregnancyAuditWrite & { id: string; createdAt: string };

export class InMemoryPregnancyStore implements PregnancyStore {
  readonly rows: StoredPregnancy[] = [];
  readonly audits: AuditRow[] = [];
  readonly preferences = new Map<string, ContentPreferences>();
  readonly weeks = new Map<number, WeekDevelopment>();
  failNextWrite = false;

  constructor(
    private readonly publishedCatalog?: (week: number) => WeekDevelopment | null,
  ) {}

  async findActive(userId: string): Promise<StoredPregnancy | null> {
    return this.rows.find((row) => row.userId === userId && row.status === PREGNANCY_STATUS.active) ?? null;
  }

  async createActive(
    row: Pick<StoredPregnancy, 'userId' | 'startDate' | 'dueDate'>,
  ): Promise<StoredPregnancy> {
    return this.transaction(() => {
      if (this.rows.some((item) => item.userId === row.userId && item.status === PREGNANCY_STATUS.active)) {
        throw new ActivePregnancyConflict();
      }
      const created: StoredPregnancy = {
        id: randomUUID(),
        userId: row.userId,
        startDate: row.startDate,
        dueDate: row.dueDate,
        status: PREGNANCY_STATUS.active,
        closedAt: null,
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
    this.preferences.set(userId, preferences);
  }

  async findPublishedWeek(week: number): Promise<WeekDevelopment | null> {
    if (this.publishedCatalog) {
      return this.publishedCatalog(week);
    }
    const found = this.weeks.get(week);
    if (!found || found.sources.length === 0) {
      return null;
    }
    return found;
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
