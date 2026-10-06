import { Module } from '@nestjs/common';
import { IdentityModule } from '../identity/identity.module.js';
import { BabyNameController } from './baby-name.controller.js';
import { BabyNameService } from './baby-name.service.js';

@Module({
  imports: [IdentityModule],
  controllers: [BabyNameController],
  providers: [BabyNameService],
})
export class BabyNameModule {}
