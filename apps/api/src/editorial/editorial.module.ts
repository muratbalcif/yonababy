import { Module } from '@nestjs/common';
import { IdentityModule } from '../identity/identity.module.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { EditorialController } from './editorial.controller.js';
import { EditorialService } from './editorial.service.js';
import { WeekSizeAdminService } from '../pregnancy/week-size-admin.service.js';
import { EDITORIAL_STORE } from './editorial.store.js';
import { PrismaEditorialStore } from './prisma-editorial.store.js';

@Module({
  imports: [IdentityModule],
  controllers: [EditorialController],
  providers: [
    EditorialService,
    WeekSizeAdminService,
    {
      provide: EDITORIAL_STORE,
      inject: [PrismaService],
      useFactory: (prisma: PrismaService) => new PrismaEditorialStore(prisma),
    },
  ],
})
export class EditorialModule {}
