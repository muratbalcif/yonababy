import { Module } from '@nestjs/common';
import { IdentityModule } from '../identity/identity.module.js';
import { PregnancyModule } from '../pregnancy/pregnancy.module.js';
import { ContentController } from './content.controller.js';
import { ContentService } from './content.service.js';
import { DailyIntentionAdminController } from './daily-intention-admin.controller.js';
import { DailyIntentionService } from './daily-intention.service.js';
import { DailyAdminController } from './daily-admin.controller.js';
import { DailyAdminService } from './daily-admin.service.js';
import { DailyController } from './daily.controller.js';
import { DailyService } from './daily.service.js';
import { SpiritAdminController } from './spirit-admin.controller.js';
import { SpiritAdminService } from './spirit-admin.service.js';

@Module({
  imports: [IdentityModule, PregnancyModule],
  controllers: [ContentController, DailyController, DailyAdminController, SpiritAdminController, DailyIntentionAdminController],
  providers: [ContentService, DailyService, DailyAdminService, SpiritAdminService, DailyIntentionService],
  exports: [DailyService, ContentService],
})
export class ContentModule {}
