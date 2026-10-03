import { Module } from '@nestjs/common';
import { IdentityModule } from '../identity/identity.module.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { PrismaReminderDb } from './prisma-reminder.db.js';
import { ReminderController } from './reminder.controller.js';
import { ReminderService } from './reminder.service.js';

@Module({
  imports: [IdentityModule],
  controllers: [ReminderController],
  providers: [
    {
      provide: ReminderService,
      inject: [PrismaService],
      useFactory: (prisma: PrismaService) => new ReminderService(new PrismaReminderDb(prisma)),
    },
  ],
})
export class ReminderModule {}
