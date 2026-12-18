import { randomUUID } from 'node:crypto';
import { Injectable, Logger } from '@nestjs/common';
import { ApiError } from '../common/api-error.js';
import { readStoryBookConfig, storeConfigured, type StoryBookConfig } from './story-book-config.js';
import { attachStoryPhotos, type StoryPhotoSource } from './story-book-photos.js';
import { storyBookTitle, storySections, STORY_BOOK_PRICE_LABEL } from './story-book-order.js';
import { renderStoryBookPdf, type StoryBookDocument } from './story-book-pdf.js';
import { StoryPurchaseExists, type StoryBookStore, type StoryStoreName } from './story-book.store.js';
import { createStoryStoreVerifier, type StoryStoreVerifier, type StoryVerifyInput } from './story-book-verifier.js';

export type StoryAccess = {
  entitled: boolean;
  stores: { appStore: boolean; play: boolean };
  iosProductId: string | null;
  androidProductId: string | null;
  priceLabel: typeof STORY_BOOK_PRICE_LABEL;
};

export type StoryPdfRenderer = (book: StoryBookDocument) => Promise<Buffer>;

const emptyPhotos: StoryPhotoSource = { read: async () => null };

@Injectable()
export class StoryBookService {
  private readonly logger = new Logger(StoryBookService.name);

  constructor(
    private readonly books: StoryBookStore,
    private readonly verifier: StoryStoreVerifier,
    private readonly config: StoryBookConfig,
    private readonly render: StoryPdfRenderer = renderStoryBookPdf,
    private readonly photos: StoryPhotoSource = emptyPhotos,
  ) {}

  async status(userId: string): Promise<StoryAccess> {
    const pregnancy = await this.books.findBookPregnancy(userId);
    const purchase = pregnancy ? await this.books.findPurchase(userId, pregnancy.id) : null;
    return this.access(Boolean(purchase));
  }

  async verify(userId: string, input: StoryVerifyInput): Promise<StoryAccess> {
    await this.grant(userId, input);
    return this.status(userId);
  }

  async restore(userId: string, store: StoryStoreName, purchases: StoryVerifyInput[]): Promise<StoryAccess> {
    if (!this.verifier.configured(store)) {
      throw new ApiError(503, 'story_book_not_configured', 'Satın alma henüz yapılandırılmadı.');
    }
    const owned = (await this.status(userId)).entitled;
    let accepted = false;
    for (const purchase of purchases) {
      if (purchase.store !== store) {
        continue;
      }
      try {
        await this.grant(userId, purchase);
        accepted = true;
      } catch (error) {
        if (!(error instanceof ApiError) || error.getStatus() !== 400) {
          throw error;
        }
      }
    }
    if (!owned && !accepted) {
      throw new ApiError(400, 'validation_error', 'Satın alma doğrulanamadı.');
    }
    return this.status(userId);
  }

  async preview(userId: string, title: string | undefined): Promise<Buffer> {
    const pregnancy = await this.books.findBookPregnancy(userId);
    if (!pregnancy) {
      throw new ApiError(404, 'not_found', 'Gebelik kaydı yok.');
    }
    return renderStoryBookPdf({
      title: storyBookTitle(title),
      babyName: pregnancy.babyName?.trim() || null,
      birthDate: pregnancy.birthDate,
      sections: [],
    }, true);
  }

  async pdf(userId: string, title: string | undefined): Promise<Buffer> {
    const pregnancy = await this.books.findBookPregnancy(userId);
    if (!pregnancy) {
      throw new ApiError(404, 'not_found', 'Gebelik kaydı yok.');
    }
    const purchase = await this.books.findPurchase(userId, pregnancy.id);
    const billingOn = storeConfigured(this.config, 'app_store') || storeConfigured(this.config, 'play');
    if (!purchase && billingOn) {
      throw new ApiError(403, 'story_book_locked', 'Kitabın tam PDF’i satın alma doğrulamasından sonra açılır.');
    }
    const memories = await this.books.listMemories(userId);
    const media = await this.books.listPhotos(userId);
    const attached = await attachStoryPhotos(memories, media, this.photos);
    if (attached.skipped > 0) {
      this.logger.log(`story_book_photo_skipped count=${attached.skipped}`);
    }
    const document: StoryBookDocument = {
      title: storyBookTitle(title),
      babyName: pregnancy.babyName?.trim() || null,
      birthDate: pregnancy.birthDate,
      sections: storySections(attached.memories),
    };
    try {
      return await this.render(document);
    } catch {
      throw new ApiError(500, 'story_book_pdf_failed', 'PDF oluşturulamadı. Satın alma hakkın duruyor.');
    }
  }

  private async grant(userId: string, input: StoryVerifyInput): Promise<void> {
    const pregnancy = await this.books.findBookPregnancy(userId);
    if (!pregnancy) {
      throw new ApiError(404, 'not_found', 'Gebelik kaydı yok.');
    }
    const result = await this.verifier.verify(input);
    if (!result.ok) {
      if (result.reason === 'not_configured') {
        throw new ApiError(503, 'story_book_not_configured', 'Satın alma henüz yapılandırılmadı.');
      }
      if (result.reason === 'product_mismatch') {
        throw new ApiError(400, 'validation_error', 'Ürün bu kitap için değil.');
      }
      if (result.reason === 'revoked') {
        await this.books.revokePurchase(input.store, input.transactionId);
        throw new ApiError(400, 'validation_error', 'Bu satın alma iade edildi.');
      }
      throw new ApiError(400, 'validation_error', 'Satın alma doğrulanamadı.');
    }
    const existing = await this.books.findByTransaction(input.store, result.transactionId);
    if (existing) {
      if (existing.userId !== userId || existing.pregnancyId !== pregnancy.id) {
        throw new ApiError(409, 'conflict', 'Bu satın alma başka bir hesaba bağlı.');
      }
      return;
    }
    try {
      await this.books.insertPurchase({
        id: randomUUID(),
        userId,
        pregnancyId: pregnancy.id,
        store: input.store,
        productId: result.productId,
        transactionId: result.transactionId,
        status: 'verified',
      });
    } catch (error) {
      if (!isUniquePurchase(error)) {
        throw error;
      }
      const again = await this.books.findByTransaction(input.store, result.transactionId);
      if (!again || again.userId !== userId || again.pregnancyId !== pregnancy.id) {
        throw new ApiError(409, 'conflict', 'Bu satın alma başka bir hesaba bağlı.');
      }
    }
  }

  private access(entitled: boolean): StoryAccess {
    return {
      entitled,
      stores: {
        appStore: storeConfigured(this.config, 'app_store'),
        play: storeConfigured(this.config, 'play'),
      },
      iosProductId: this.config.iosProductId || null,
      androidProductId: this.config.androidProductId || null,
      priceLabel: STORY_BOOK_PRICE_LABEL,
    };
  }
}

function isUniquePurchase(error: unknown): boolean {
  if (error instanceof StoryPurchaseExists) {
    return true;
  }
  return typeof error === 'object' && error !== null && 'code' in error && (error as { code?: string }).code === 'P2002';
}

export function storyBookFromEnv(source: Record<string, unknown>, nodeEnv: string): {
  config: StoryBookConfig;
  verifier: StoryStoreVerifier;
} {
  const config = readStoryBookConfig(source, nodeEnv);
  return { config, verifier: createStoryStoreVerifier(config) };
}
