import type { StoryMemory } from './story-book-order.js';
import {
  StoryPurchaseExists,
  type StoryBookStore,
  type StoryPhotoMeta,
  type StoryPregnancy,
  type StoryPurchase,
  type StoryStoreName,
} from './story-book.store.js';

export class InMemoryStoryBookStore implements StoryBookStore {
  pregnancies: StoryPregnancy[] = [];
  memories: StoryMemory[] = [];
  photos: StoryPhotoMeta[] = [];
  purchases: StoryPurchase[] = [];

  async findBookPregnancy(userId: string): Promise<StoryPregnancy | null> {
    const owned = this.pregnancies.filter((row) => row.userId === userId);
    return owned.find((row) => row.birthDate) ?? owned[0] ?? null;
  }

  async listMemories(userId: string): Promise<StoryMemory[]> {
    return this.memories.filter((row) => row.userId === userId).map((row) => ({ ...row, photos: undefined }));
  }

  async listPhotos(userId: string): Promise<StoryPhotoMeta[]> {
    const owned = new Set(this.memories.filter((row) => row.userId === userId).map((row) => row.id));
    return this.photos
      .filter((row) => owned.has(row.entryId))
      .sort((left, right) => left.createdAt.localeCompare(right.createdAt) || left.id.localeCompare(right.id))
      .map((row) => ({ ...row }));
  }

  async findPurchase(userId: string, pregnancyId: string): Promise<StoryPurchase | null> {
    return this.purchases.find((row) => row.userId === userId && row.pregnancyId === pregnancyId && row.status === 'verified') ?? null;
  }

  async findByTransaction(store: StoryStoreName, transactionId: string): Promise<StoryPurchase | null> {
    return this.purchases.find((row) => row.store === store && row.transactionId === transactionId) ?? null;
  }

  async insertPurchase(row: StoryPurchase): Promise<StoryPurchase> {
    if (this.purchases.some((item) => item.store === row.store && item.transactionId === row.transactionId)) {
      throw new StoryPurchaseExists();
    }
    this.purchases.push({ ...row });
    return { ...row };
  }

  async revokePurchase(store: StoryStoreName, transactionId: string): Promise<void> {
    const row = this.purchases.find((item) => item.store === store && item.transactionId === transactionId);
    if (row) {
      row.status = 'revoked';
    }
  }
}
