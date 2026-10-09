import { Module } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { ContentModule } from '../content/content.module.js';
import { IdentityModule } from '../identity/identity.module.js';
import { CloudflareEmailSender, cloudflareEmailConfig } from '../identity/cloudflare-email-sender.js';
import { COUPLE_DB } from './couple.db.js';
import { CoupleController } from './couple.controller.js';
import { COUPLE_READERS } from './couple.readers.js';
import { COUPLE_MAIL, type CoupleMail, CoupleService } from './couple.service.js';
import { PrismaCoupleDb, PrismaCoupleReaders } from './prisma-couple.db.js';

@Module({
  imports: [IdentityModule, ContentModule],
  controllers: [CoupleController],
  providers: [
    CoupleService,
    PrismaCoupleDb,
    PrismaCoupleReaders,
    { provide: COUPLE_DB, useExisting: PrismaCoupleDb },
    { provide: COUPLE_READERS, useExisting: PrismaCoupleReaders },
    {
      provide: COUPLE_MAIL,
      inject: [ConfigService],
      useFactory: (config: ConfigService): CoupleMail => {
        const ready = cloudflareEmailConfig({
          nodeEnv: config.get<string>('NODE_ENV') ?? 'development',
          enabled: config.get<string>('CLOUDFLARE_EMAIL_ENABLED') === 'true',
          accountId: config.get<string>('CLOUDFLARE_ACCOUNT_ID') ?? '',
          apiToken: config.get<string>('CLOUDFLARE_EMAIL_API_TOKEN') ?? '',
          from: config.get<string>('CLOUDFLARE_EMAIL_FROM') ?? '',
        });
        if (!ready) {
          return { sendInvite: async () => false };
        }
        const sender = new CloudflareEmailSender(ready);
        return { sendInvite: (message) => sender.sendInvite(message) };
      },
    },
  ],
})
export class CoupleModule {}
