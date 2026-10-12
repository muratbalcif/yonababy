import { Controller, Get } from '@nestjs/common';
import { AdsSettingsService } from './ads-settings.service.js';

@Controller('ads')
export class AdsController {
  constructor(private readonly settings: AdsSettingsService) {}

  @Get('settings')
  current() {
    return this.settings.current();
  }
}
