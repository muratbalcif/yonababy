import { Body, Controller, HttpCode, Post, UseGuards } from '@nestjs/common';
import { AuthRateLimitGuard } from './auth-rate-limit.guard.js';
import { AccessTokenGuard } from './access-token.guard.js';
import { AuthService } from './auth.service.js';
import { CurrentAuth } from './current-auth.decorator.js';
import {
  ChangePasswordDto,
  FirebaseAuthDto,
  GoogleTokenDto,
  LoginDto,
  RefreshTokenDto,
  RegisterDto,
  LinkAccountDto,
  UpgradeGuestDto,
} from './dto/auth.dto.js';
import { FirebaseSessionService } from './firebase-session.service.js';
import type { AccessPrincipal } from './token.service.js';

@Controller('auth')
export class AuthController {
  constructor(
    private readonly auth: AuthService,
    private readonly firebaseSessions: FirebaseSessionService,
  ) {}

  @Post('register')
  @HttpCode(201)
  @UseGuards(AuthRateLimitGuard)
  register(@Body() dto: RegisterDto) {
    return this.auth.register(dto.email, dto.password, dto.displayName);
  }

  @Post('login')
  @HttpCode(200)
  @UseGuards(AuthRateLimitGuard)
  login(@Body() dto: LoginDto) {
    return this.auth.login(dto.email, dto.password);
  }

  @Post('google')
  @HttpCode(200)
  @UseGuards(AuthRateLimitGuard)
  google(@Body() dto: GoogleTokenDto) {
    return this.auth.signInWithGoogle(dto.idToken);
  }

  @Post('firebase')
  @HttpCode(200)
  @UseGuards(AuthRateLimitGuard)
  firebase(@Body() dto: FirebaseAuthDto) {
    return this.firebaseSessions.signIn(dto.idToken, dto.displayName);
  }

  @Post('guest')
  @HttpCode(201)
  @UseGuards(AuthRateLimitGuard)
  guest() {
    return this.auth.createGuest();
  }

  @Post('upgrade-guest')
  @HttpCode(200)
  @UseGuards(AccessTokenGuard)
  upgrade(
    @CurrentAuth() principal: AccessPrincipal,
    @Body() dto: UpgradeGuestDto,
  ) {
    if (dto.method === 'google') {
      return this.auth.upgradeGuestWithGoogle(
        principal.userId,
        dto.idToken ?? '',
      );
    }
    if (dto.method === 'firebase') {
      return this.firebaseSessions.upgradeGuest(
        principal.userId,
        dto.idToken ?? '',
        dto.displayName,
      );
    }
    return this.auth.upgradeGuestWithPassword(
      principal.userId,
      dto.email ?? '',
      dto.password ?? '',
      dto.displayName,
    );
  }

  @Post('refresh')
  @HttpCode(200)
  refresh(@Body() dto: RefreshTokenDto) {
    return this.auth.refresh(dto.refreshToken);
  }

  @Post('password')
  @HttpCode(200)
  @UseGuards(AccessTokenGuard, AuthRateLimitGuard)
  changePassword(
    @CurrentAuth() principal: AccessPrincipal,
    @Body() dto: ChangePasswordDto,
  ) {
    return this.auth.changePassword(
      principal.userId,
      dto.currentPassword,
      dto.password,
    );
  }

  @Post('logout')
  @HttpCode(204)
  logout(@Body() dto: RefreshTokenDto) {
    return this.auth.logout(dto.refreshToken);
  }

  @Post('link-account')
  @HttpCode(200)
  @UseGuards(AccessTokenGuard)
  link(
    @CurrentAuth() principal: AccessPrincipal,
    @Body() dto: LinkAccountDto,
  ) {
    return this.auth.linkGoogle(principal.userId, dto.idToken);
  }

  @Post('link-firebase')
  @HttpCode(200)
  @UseGuards(AccessTokenGuard)
  linkFirebase(
    @CurrentAuth() principal: AccessPrincipal,
    @Body() dto: FirebaseAuthDto,
  ) {
    return this.firebaseSessions.link(principal.userId, dto.idToken);
  }
}
