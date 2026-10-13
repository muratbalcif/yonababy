import { Module } from '@nestjs/common';
import { IdentityModule } from '../identity/identity.module.js';
import { AdsAdminController } from './ads-admin.controller.js';
import { AdsController } from './ads.controller.js';
import { AdsSettingsService } from './ads-settings.service.js';

@Module({
  imports: [IdentityModule],
  controllers: [AdsController, AdsAdminController],
  providers: [AdsSettingsService],
})
export class AdsModule {}
