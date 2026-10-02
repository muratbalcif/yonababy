import type { ContentPreferences } from '@yonababy/shared';
import type { PregnancyStore, StoredPregnancy } from './pregnancy.store.js';

export class InMemoryPregnancyStore implements PregnancyStore {
  readonly pregnancies = new Map<string, StoredPregnancy>();
  readonly preferences = new Map<string, ContentPreferences>();

  async findActive(userId: string): Promise<StoredPregnancy | null> {
    return this.pregnancies.get(userId) ?? null;
  }

  async saveActive(row: StoredPregnancy): Promise<void> {
    this.pregnancies.set(row.userId, row);
  }

  async readPreferences(userId: string): Promise<ContentPreferences | null> {
    return this.preferences.get(userId) ?? null;
  }

  async savePreferences(userId: string, preferences: ContentPreferences): Promise<void> {
    this.preferences.set(userId, preferences);
  }
}
