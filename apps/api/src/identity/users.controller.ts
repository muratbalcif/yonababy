import { Body, Controller, Get, Patch, UseGuards } from '@nestjs/common';
import { AccessTokenGuard } from './access-token.guard.js';
import { AuthService } from './auth.service.js';
import { CurrentAuth } from './current-auth.decorator.js';
import { UpdateProfileDto } from './dto/auth.dto.js';
import { parseProfileUpdate } from './profile-policy.js';
import type { AccessPrincipal } from './token.service.js';

@Controller('users')
@UseGuards(AccessTokenGuard)
export class UsersController {
  constructor(private readonly auth: AuthService) {}

  @Get('me')
  me(@CurrentAuth() principal: AccessPrincipal) {
    return this.auth.profile(principal.userId);
  }

  @Patch('me')
  update(
    @CurrentAuth() principal: AccessPrincipal,
    @Body() dto: UpdateProfileDto,
  ) {
    return this.auth.updateProfile(principal.userId, parseProfileUpdate(dto));
  }
}
