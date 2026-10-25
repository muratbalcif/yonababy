import { randomUUID } from 'node:crypto';
import { highestPublished, mobileWeekView, type EditorialContent, type EditorialStatus, type WeekDevelopment } from '@yonababy/shared';
import type { AuditEntry, EditorialStore } from './editorial.store.js';

export class InMemoryEditorialStore implements EditorialStore {
  readonly rows: EditorialContent[] = [];
  readonly grants = new Map<string, Set<string>>();
  readonly audits: AuditEntry[] = [];

  async permissions(userId: string): Promise<string[]> {
    return [...(this.grants.get(userId) ?? [])];
  }

  async access(userId: string) {
    return { direct: await this.permissions(userId), roleKeys: [] as string[], granted: [] as string[] };
  }

  async grant(userId: string, permissions: string[]): Promise<void> {
    const current = this.grants.get(userId) ?? new Set<string>();
    permissions.forEach((permission) => current.add(permission));
    this.grants.set(userId, current);
  }

  async listContent(): Promise<EditorialContent[]> {
    return this.rows.map(clone);
  }

  async save(content: EditorialContent): Promise<void> {
    const index = this.rows.findIndex((row) => row.id === content.id);
    if (index === -1) {
      this.rows.push(clone(content));
      return;
    }
    this.rows[index] = clone(content);
  }

  async setStatus(id: string, status: EditorialStatus): Promise<void> {
    const row = this.rows.find((item) => item.id === id);
    if (row) {
      row.status = status;
    }
  }

  async record(entry: Omit<AuditEntry, 'id' | 'createdAt'>): Promise<AuditEntry> {
    const saved: AuditEntry = {
      ...entry,
      id: randomUUID(),
      createdAt: new Date().toISOString(),
    };
    this.audits.push(saved);
    return saved;
  }

  async events(targetIds: string[]): Promise<AuditEntry[]> {
    return this.audits.filter((entry) => targetIds.includes(entry.targetId));
  }

  publishedWeek(week: number): WeekDevelopment | null {
    const published = highestPublished(this.rows.filter((row) => row.week === week));
    return published ? mobileWeekView(published) : null;
  }
}

function clone(content: EditorialContent): EditorialContent {
  return {
    ...content,
    sources: content.sources.map((source) => ({ ...source })),
  };
}
