import type { StoryMemory } from './story-book-order.js';

export const STORY_BOOK_STORE = Symbol('STORY_BOOK_STORE');

export type StoryStoreName = 'app_store' | 'play';

export type StoryPregnancy = {
  id: string;
  userId: string;
  babyName: string | null;
  birthDate: string | null;
};

export type StoryPurchase = {
  id: string;
  userId: string;
  pregnancyId: string;
  store: StoryStoreName;
  productId: string;
  transactionId: string;
  status: 'verified' | 'revoked';
};

export class StoryPurchaseExists extends Error {
  constructor() {
    super('Story purchase already exists.');
  }
}

export type StoryPhotoMeta = {
  id: string;
  entryId: string;
  mimeType: string;
  width: number;
  height: number;
  storageKey: string;
  createdAt: string;
};

export interface StoryBookStore {
  findBookPregnancy(userId: string): Promise<StoryPregnancy | null>;
  listMemories(userId: string): Promise<StoryMemory[]>;
  listPhotos(userId: string): Promise<StoryPhotoMeta[]>;
  findPurchase(userId: string, pregnancyId: string): Promise<StoryPurchase | null>;
  findByTransaction(store: StoryStoreName, transactionId: string): Promise<StoryPurchase | null>;
  insertPurchase(row: StoryPurchase): Promise<StoryPurchase>;
  revokePurchase(store: StoryStoreName, transactionId: string): Promise<void>;
}
