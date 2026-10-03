import { Module } from '@nestjs/common';
import { IdentityModule } from '../identity/identity.module.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { JournalController } from './journal.controller.js';
import { PrismaJournalDb } from './prisma-journal.db.js';
import { JournalService } from './journal.service.js';

@Module({
  imports: [IdentityModule],
  controllers: [JournalController],
  providers: [
    {
      provide: JournalService,
      inject: [PrismaService],
      useFactory: (prisma: PrismaService) => new JournalService(new PrismaJournalDb(prisma)),
    },
  ],
})
export class JournalModule {}
