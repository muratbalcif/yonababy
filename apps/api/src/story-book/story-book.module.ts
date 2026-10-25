import { Module } from '@nestjs/common';
import { IdentityModule } from '../identity/identity.module.js';
import { JournalModule } from '../journal/journal.module.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { OBJECT_STORAGE, type ObjectStorage } from '../storage/object-storage.js';
import { PrismaStoryBookStore } from './prisma-story-book.store.js';
import { readStoryBookConfig } from './story-book-config.js';
import { StoryBookController } from './story-book.controller.js';
import { StoryBookService } from './story-book.service.js';
import { STORY_BOOK_STORE } from './story-book.store.js';
import { createStoryStoreVerifier } from './story-book-verifier.js';

@Module({
  imports: [IdentityModule, JournalModule],
  controllers: [StoryBookController],
  providers: [
    {
      provide: STORY_BOOK_STORE,
      inject: [PrismaService],
      useFactory: (prisma: PrismaService) => new PrismaStoryBookStore(prisma),
    },
    {
      provide: StoryBookService,
      inject: [STORY_BOOK_STORE, OBJECT_STORAGE],
      useFactory: (books: PrismaStoryBookStore, storage: ObjectStorage) => {
        const config = readStoryBookConfig(process.env, process.env.NODE_ENV ?? 'development');
        return new StoryBookService(books, createStoryStoreVerifier(config), config, undefined, storage);
      },
    },
  ],
})
export class StoryBookModule {}
