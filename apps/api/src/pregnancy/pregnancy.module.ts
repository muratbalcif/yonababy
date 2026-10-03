import { Module } from '@nestjs/common';
import { IdentityModule } from '../identity/identity.module.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { PreferencesController } from './preferences.controller.js';
import { PregnancyController } from './pregnancy.controller.js';
import { PregnancyService } from './pregnancy.service.js';
import { PrismaPregnancyStore } from './prisma-pregnancy.store.js';
import { PREGNANCY_STORE } from './pregnancy.store.js';

@Module({
  imports: [IdentityModule],
  controllers: [PregnancyController, PreferencesController],
  exports: [PregnancyService],
  providers: [
    PregnancyService,
    {
      provide: PREGNANCY_STORE,
      inject: [PrismaService],
      useFactory: (prisma: PrismaService) => new PrismaPregnancyStore(prisma),
    },
  ],
})
export class PregnancyModule {}
