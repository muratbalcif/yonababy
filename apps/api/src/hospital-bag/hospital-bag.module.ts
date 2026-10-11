import { Module } from '@nestjs/common';
import { IdentityModule } from '../identity/identity.module.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { HospitalBagAdminController } from './hospital-bag-admin.controller.js';
import { HospitalBagAdminService } from './hospital-bag-admin.service.js';
import { HospitalBagController } from './hospital-bag.controller.js';
import { HospitalBagService } from './hospital-bag.service.js';
import { PrismaHospitalBagDb } from './prisma-hospital-bag.db.js';

@Module({
  imports: [IdentityModule],
  controllers: [HospitalBagController, HospitalBagAdminController],
  providers: [
    HospitalBagAdminService,
    {
      provide: HospitalBagService,
      inject: [PrismaService],
      useFactory: (prisma: PrismaService) => new HospitalBagService(new PrismaHospitalBagDb(prisma)),
    },
  ],
})
export class HospitalBagModule {}
