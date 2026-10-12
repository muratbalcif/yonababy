import { Module } from '@nestjs/common';
import { AdsAdminController } from './ads-admin.controller.js';
import { AdsController } from './ads.controller.js';
import { AdsSettingsService } from './ads-settings.service.js';

@Module({
  controllers: [AdsController, AdsAdminController],
  providers: [AdsSettingsService],
})
export class AdsModule {}
