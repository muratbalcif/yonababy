import { Module } from '@nestjs/common';
import { ConfigModule } from '@nestjs/config';
import { validateApiEnv } from './config/env.js';
import { ContentModule } from './content/content.module.js';
import { QuranModule } from './quran/quran.module.js';
import { EditorialModule } from './editorial/editorial.module.js';
import { HealthModule } from './health/health.module.js';
import { GuideModule } from './guide/guide.module.js';
import { HospitalBagModule } from './hospital-bag/hospital-bag.module.js';
import { PrenatalModule } from './prenatal/prenatal.module.js';
import { IdentityModule } from './identity/identity.module.js';
import { JournalModule } from './journal/journal.module.js';
import { StoryBookModule } from './story-book/story-book.module.js';
import { PregnancyModule } from './pregnancy/pregnancy.module.js';
import { CoupleModule } from './couple/couple.module.js';
import { AccessModule } from './access/access.module.js';
import { AdsModule } from './ads/ads.module.js';
import { AnalyticsModule } from './analytics/analytics.module.js';
import { BabyNameModule } from './baby-name/baby-name.module.js';
import { ForumModule } from './forum/forum.module.js';
import { ReminderModule } from './reminder/reminder.module.js';
import { NotificationModule } from './notification/notification.module.js';
import { PrismaModule } from './prisma/prisma.module.js';

@Module({
  imports: [
    ConfigModule.forRoot({
      isGlobal: true,
      validate: validateApiEnv,
    }),
    PrismaModule,
    HealthModule,
    HospitalBagModule,
    GuideModule,
    PrenatalModule,
    IdentityModule,
    PregnancyModule,
    JournalModule,
    StoryBookModule,
    ReminderModule,
    CoupleModule,
    ForumModule,
    BabyNameModule,
    AccessModule,
    AnalyticsModule,
    AdsModule,
    ContentModule,
    NotificationModule,
    QuranModule,
    EditorialModule,
  ],
})
export class AppModule {}
