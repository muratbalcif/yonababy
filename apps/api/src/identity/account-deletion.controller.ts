import { Controller, Get, HttpCode, Post, UseGuards } from '@nestjs/common';
import { AccessTokenGuard } from './access-token.guard.js';
import { AuthRateLimitGuard } from './auth-rate-limit.guard.js';
import { AuthService } from './auth.service.js';
import { CurrentAuth } from './current-auth.decorator.js';
import type { AccessPrincipal } from './token.service.js';

class JsonNull {
  toJSON(): null {
    return null;
  }
}

const jsonNull = new JsonNull();

@Controller('account-deletion-requests')
@UseGuards(AuthRateLimitGuard, AccessTokenGuard)
export class AccountDeletionController {
  constructor(private readonly auth: AuthService) {}

  @Get('me')
  async me(@CurrentAuth() principal: AccessPrincipal) {
    const deletion = await this.auth.ownDeletion(principal.userId);
    return deletion ?? jsonNull;
  }

  @Post('me/cancel')
  @HttpCode(200)
  cancel(@CurrentAuth() principal: AccessPrincipal) {
    return this.auth.cancelDeletion(principal.userId);
  }
}
