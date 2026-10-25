import { Module } from '@nestjs/common';
import { IdentityModule } from '../identity/identity.module.js';
import { JournalModule } from '../journal/journal.module.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { OBJECT_STORAGE, type ObjectStorage } from '../storage/object-storage.js';
import { PrenatalAdminController } from './prenatal-admin.controller.js';
import { PrenatalAdminService } from './prenatal-admin.service.js';
import { PrenatalFileService } from './prenatal-files.js';
import { PrenatalReminderService } from './prenatal-reminder.js';
import { PrenatalController } from './prenatal.controller.js';
import { PrenatalService } from './prenatal.service.js';
import { PrismaPrenatalDb } from './prisma-prenatal.db.js';

@Module({
  imports: [IdentityModule, JournalModule],
  controllers: [PrenatalController, PrenatalAdminController],
  providers: [
    PrenatalAdminService,
    {
      provide: PrenatalService,
      inject: [PrismaService],
      useFactory: (prisma: PrismaService) => new PrenatalService(new PrismaPrenatalDb(prisma)),
    },
    {
      provide: PrenatalFileService,
      inject: [PrismaService, OBJECT_STORAGE],
      useFactory: (prisma: PrismaService, storage: ObjectStorage) => new PrenatalFileService(new PrismaPrenatalDb(prisma), storage),
    },
    {
      provide: PrenatalReminderService,
      inject: [PrismaService],
      useFactory: (prisma: PrismaService) => new PrenatalReminderService(new PrismaPrenatalDb(prisma)),
    },
  ],
  exports: [PrenatalReminderService],
})
export class PrenatalModule {}
