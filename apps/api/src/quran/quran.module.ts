import { Module } from '@nestjs/common';
import { IdentityModule } from '../identity/identity.module.js';
import { HadithService } from './hadith.service.js';
import { QuranController } from './quran.controller.js';
import { QuranService } from './quran.service.js';
import { HadithTranslationService } from './hadith-translation.service.js';

@Module({
  imports: [IdentityModule],
  controllers: [QuranController],
  providers: [QuranService, HadithService, HadithTranslationService],
})
export class QuranModule {}
