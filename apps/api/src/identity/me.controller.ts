import {
  Controller,
  Delete,
  Get,
  HttpCode,
  UseGuards,
  Body,
} from '@nestjs/common';
import { AccessTokenGuard } from './access-token.guard.js';
import { AuthRateLimitGuard } from './auth-rate-limit.guard.js';
import { AuthService } from './auth.service.js';
import { CurrentAuth } from './current-auth.decorator.js';
import { RejectUnexpectedBodyPipe } from './reject-unexpected-body.pipe.js';
import type { AccessPrincipal } from './token.service.js';

@Controller()
@UseGuards(AccessTokenGuard)
export class MeController {
  constructor(private readonly auth: AuthService) {}

  @Get('me')
  me(@CurrentAuth() principal: AccessPrincipal) {
    return this.auth.me(principal.userId);
  }

  @Delete('me')
  @HttpCode(200)
  @UseGuards(AuthRateLimitGuard)
  deleteMe(
    @Body(RejectUnexpectedBodyPipe) _body: unknown,
    @CurrentAuth() principal: AccessPrincipal,
  ) {
    return this.auth.requestDeletion(principal.userId);
  }
}
