import { Module } from '@nestjs/common';
import { IdentityModule } from '../identity/identity.module.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { ACCESS_STORE } from './access.store.js';
import { AccessController, AccountRetirementController } from './access.controller.js';
import { AccessService } from './access.service.js';
import { PrismaAccessStore } from './prisma-access.store.js';

@Module({
  imports: [IdentityModule],
  controllers: [AccessController, AccountRetirementController],
  providers: [
    AccessService,
    {
      provide: ACCESS_STORE,
      inject: [PrismaService],
      useFactory: (prisma: PrismaService) => new PrismaAccessStore(prisma),
    },
  ],
  exports: [AccessService],
})
export class AccessModule {}
