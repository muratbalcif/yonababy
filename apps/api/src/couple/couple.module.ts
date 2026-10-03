import { Module } from '@nestjs/common';
import { ContentModule } from '../content/content.module.js';
import { IdentityModule } from '../identity/identity.module.js';
import { COUPLE_DB } from './couple.db.js';
import { CoupleController } from './couple.controller.js';
import { COUPLE_READERS } from './couple.readers.js';
import { CoupleService } from './couple.service.js';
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
  ],
})
export class CoupleModule {}
