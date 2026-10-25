import { Module } from '@nestjs/common';
import { IdentityModule } from '../identity/identity.module.js';
import { PregnancyModule } from '../pregnancy/pregnancy.module.js';
import { GuideAdminController } from './guide-admin.controller.js';
import { GuideAdminService } from './guide-admin.service.js';
import { GuideController } from './guide.controller.js';
import { GuideService } from './guide.service.js';

@Module({
  imports: [IdentityModule, PregnancyModule],
  controllers: [GuideController, GuideAdminController],
  providers: [GuideService, GuideAdminService],
})
export class GuideModule {}
