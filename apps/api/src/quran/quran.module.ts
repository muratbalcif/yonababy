import { Module } from '@nestjs/common';
import { IdentityModule } from '../identity/identity.module.js';
import { HadithService } from './hadith.service.js';
import { QuranController } from './quran.controller.js';
import { QuranService } from './quran.service.js';

@Module({
  imports: [IdentityModule],
  controllers: [QuranController],
  providers: [QuranService, HadithService],
})
export class QuranModule {}
