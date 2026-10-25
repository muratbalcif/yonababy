import { Body, Controller, HttpCode, Post, UseGuards } from '@nestjs/common';
import { AuthRateLimitGuard } from './auth-rate-limit.guard.js';
import {
  PasswordResetConfirmDto,
  PasswordResetRequestDto,
} from './dto/auth.dto.js';
import {
  PASSWORD_RESET_ACCEPTED,
  PasswordResetService,
} from './password-reset.service.js';

@Controller('auth/password-reset')
@UseGuards(AuthRateLimitGuard)
export class PasswordResetController {
  constructor(private readonly resets: PasswordResetService) {}

  @Post('request')
  @HttpCode(202)
  async request(@Body() dto: PasswordResetRequestDto) {
    await this.resets.requestReset(dto.email);
    return { message: PASSWORD_RESET_ACCEPTED };
  }

  @Post('confirm')
  @HttpCode(200)
  async confirm(@Body() dto: PasswordResetConfirmDto) {
    await this.resets.confirmReset(dto.token, dto.password);
    return { reset: true };
  }
}
