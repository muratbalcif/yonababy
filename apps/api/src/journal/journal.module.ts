import { Module } from '@nestjs/common';
import { IdentityModule } from '../identity/identity.module.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { UnconfiguredObjectStorage } from '../storage/object-storage.js';
import { JournalController } from './journal.controller.js';
import { JournalMediaController } from './journal-media.controller.js';
import { JournalMediaService, readDiaryMediaConfig } from './journal-media.service.js';
import { PrismaJournalDb } from './prisma-journal.db.js';
import { PrismaJournalMediaStore } from './prisma-journal-media.db.js';
import { JournalService } from './journal.service.js';

@Module({
  imports: [IdentityModule],
  controllers: [JournalController, JournalMediaController],
  providers: [
    {
      provide: JournalMediaService,
      inject: [PrismaService],
      useFactory: (prisma: PrismaService) =>
        new JournalMediaService(new PrismaJournalMediaStore(prisma), new UnconfiguredObjectStorage(), readDiaryMediaConfig(process.env)),
    },
    {
      provide: JournalService,
      inject: [PrismaService, JournalMediaService],
      useFactory: (prisma: PrismaService, media: JournalMediaService) => new JournalService(new PrismaJournalDb(prisma), media),
    },
  ],
})
export class JournalModule {}
