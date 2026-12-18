import type { JournalMood } from '@yonababy/shared';
import { PrismaService } from '../prisma/prisma.service.js';
import type { StoryMemory } from './story-book-order.js';
import type { StoryBookStore, StoryPhotoMeta, StoryPregnancy, StoryPurchase, StoryStoreName } from './story-book.store.js';

export class PrismaStoryBookStore implements StoryBookStore {
  constructor(private readonly prisma: PrismaService) {}

  async findBookPregnancy(userId: string): Promise<StoryPregnancy | null> {
    const born = await this.prisma.pregnancy.findFirst({
      where: { userId, birthDate: { not: null } },
      orderBy: { closedAt: 'desc' },
    });
    const row = born ?? await this.prisma.pregnancy.findFirst({
      where: { userId, status: 'active' },
      orderBy: { id: 'asc' },
    }) ?? await this.prisma.pregnancy.findFirst({
      where: { userId },
      orderBy: { closedAt: 'desc' },
    });
    if (!row) {
      return null;
    }
    return {
      id: row.id,
      userId: row.userId,
      babyName: row.babyName,
      birthDate: row.birthDate ? isoDay(row.birthDate) : null,
    };
  }

  async listMemories(userId: string): Promise<StoryMemory[]> {
    const rows = await this.prisma.journalEntry.findMany({ where: { userId } });
    return rows.map((row) => ({
      id: row.id,
      userId: row.userId,
      title: row.title,
      body: row.body,
      entryDate: isoDay(row.entryDate),
      pregnancyWeek: row.pregnancyWeek,
      pregnancyDay: row.pregnancyDay,
      mood: row.mood as JournalMood | null,
      entryType: row.entryType,
    }));
  }

  async listPhotos(userId: string): Promise<StoryPhotoMeta[]> {
    const rows = await this.prisma.journalMedia.findMany({
      where: { deletedAt: null, entry: { userId } },
      orderBy: [{ createdAt: 'asc' }, { id: 'asc' }],
    });
    return rows.map((row) => ({
      id: row.id,
      entryId: row.entryId,
      mimeType: row.mimeType ?? '',
      width: row.width ?? 0,
      height: row.height ?? 0,
      storageKey: row.storageKey,
      createdAt: row.createdAt.toISOString(),
    }));
  }

  async findPurchase(userId: string, pregnancyId: string): Promise<StoryPurchase | null> {
    const row = await this.prisma.storyBookPurchase.findFirst({
      where: { userId, pregnancyId, status: 'verified' },
      orderBy: { createdAt: 'asc' },
    });
    return row ? toPurchase(row) : null;
  }

  async findByTransaction(store: StoryStoreName, transactionId: string): Promise<StoryPurchase | null> {
    const row = await this.prisma.storyBookPurchase.findUnique({
      where: { store_transactionId: { store, transactionId } },
    });
    return row ? toPurchase(row) : null;
  }

  async insertPurchase(row: StoryPurchase): Promise<StoryPurchase> {
    const created = await this.prisma.storyBookPurchase.create({ data: row });
    return toPurchase(created);
  }

  async revokePurchase(store: StoryStoreName, transactionId: string): Promise<void> {
    await this.prisma.storyBookPurchase.updateMany({
      where: { store, transactionId, status: 'verified' },
      data: { status: 'revoked' },
    });
  }
}

function toPurchase(row: {
  id: string;
  userId: string;
  pregnancyId: string;
  store: string;
  productId: string;
  transactionId: string;
  status: string;
}): StoryPurchase {
  return {
    id: row.id,
    userId: row.userId,
    pregnancyId: row.pregnancyId,
    store: row.store as StoryStoreName,
    productId: row.productId,
    transactionId: row.transactionId,
    status: row.status === 'revoked' ? 'revoked' : 'verified',
  };
}

function isoDay(value: Date): string {
  return value.toISOString().slice(0, 10);
}
