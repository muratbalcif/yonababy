import { Controller, Get } from '@nestjs/common';
import type { HealthResponse } from '@yonababy/shared';

@Controller('health')
export class HealthController {
  @Get()
  getHealth(): HealthResponse {
    return {
      status: 'ok',
      service: 'yonababy-api',
      database: 'not_checked',
    };
  }
}
