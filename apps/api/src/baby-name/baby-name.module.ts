import { Module } from '@nestjs/common';
import { IdentityModule } from '../identity/identity.module.js';
import { BabyNameAdminController } from './baby-name-admin.controller.js';
import { BabyNameAdminService } from './baby-name-admin.service.js';
import { BabyNameController } from './baby-name.controller.js';
import { BabyNameService } from './baby-name.service.js';

@Module({
  imports: [IdentityModule],
  controllers: [BabyNameController, BabyNameAdminController],
  providers: [BabyNameService, BabyNameAdminService],
})
export class BabyNameModule {}
