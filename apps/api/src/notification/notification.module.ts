import { Module } from '@nestjs/common';
import { ContentModule } from '../content/content.module.js';
import { IdentityModule } from '../identity/identity.module.js';
import { PregnancyModule } from '../pregnancy/pregnancy.module.js';
import { PrenatalModule } from '../prenatal/prenatal.module.js';
import { FcmProvider } from './fcm.provider.js';
import { FcmService } from './fcm.service.js';
import { AdminNotificationService } from './admin-notification.service.js';
import { NotificationAdminController } from './notification-admin.controller.js';
import { NotificationConfigService } from './notification-config.service.js';
import { NotificationController } from './notification.controller.js';
import { NotificationJobs } from './notification.jobs.js';
import { NotificationScheduleRunner } from './notification-schedule.runner.js';
import { NotificationScheduleService } from './notification-schedule.service.js';
import { NotificationService } from './notification.service.js';
import { SpouseInviteReminderService } from './spouse-invite-reminder.js';
import { PUSH_PROVIDER } from './push-provider.js';

@Module({
  imports: [IdentityModule, ContentModule, PregnancyModule, PrenatalModule],
  controllers: [NotificationController, NotificationAdminController],
  providers: [
    NotificationService,
    NotificationConfigService,
    AdminNotificationService,
    NotificationScheduleService,
    NotificationScheduleRunner,
    NotificationJobs,
    SpouseInviteReminderService,
    FcmService,
    FcmProvider,
    { provide: PUSH_PROVIDER, useExisting: FcmProvider },
  ],
  exports: [NotificationService],
})
export class NotificationModule {}
