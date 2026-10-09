import { Module } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { PrismaService } from '../prisma/prisma.service.js';
import { AccessTokenGuard, OptionalAccessTokenGuard } from './access-token.guard.js';
import {
  AttemptLimiter,
  IP_ATTEMPTS,
  LOGIN_ATTEMPTS,
} from './attempt-limiter.js';
import { AuthRateLimitGuard } from './auth-rate-limit.guard.js';
import { AccountDeletionController } from './account-deletion.controller.js';
import { AuthController } from './auth.controller.js';
import { AuthService } from './auth.service.js';
import { emailSenderFromConfig } from './cloudflare-email-sender.js';
import {
  EMAIL_SENDER,
  type EmailSender,
} from './email-sender.js';
import { IDENTITY_STORE, type IdentityStore } from './identity.store.js';
import { PasswordResetController } from './password-reset.controller.js';
import { PasswordResetService } from './password-reset.service.js';
import {
  GoogleAuthLibraryVerifier,
  GOOGLE_VERIFIER,
} from './google-id-token-verifier.js';
import {
  FirebaseAdminTokenVerifier,
  FIREBASE_VERIFIER,
} from './firebase-id-token-verifier.js';
import { FirebaseSessionService } from './firebase-session.service.js';
import { MeController } from './me.controller.js';
import { UsersController } from './users.controller.js';
import { PasswordService } from './password.service.js';
import { PrismaIdentityStore } from './prisma-identity.store.js';
import { TokenService } from './token.service.js';

@Module({
  controllers: [
    AuthController,
    MeController,
    UsersController,
    AccountDeletionController,
    PasswordResetController,
  ],
  providers: [
    AuthService,
    FirebaseSessionService,
    {
      provide: PasswordResetService,
      inject: [
        IDENTITY_STORE,
        PasswordService,
        EMAIL_SENDER,
        LOGIN_ATTEMPTS,
        ConfigService,
      ],
      useFactory: (
        store: IdentityStore,
        passwords: PasswordService,
        email: EmailSender,
        attempts: AttemptLimiter,
        config: ConfigService,
      ) =>
        new PasswordResetService(
          store,
          passwords,
          email,
          attempts,
          Number(config.getOrThrow<string>('PASSWORD_RESET_TTL_SECONDS')),
        ),
    },
    AccessTokenGuard,
    OptionalAccessTokenGuard,
    AuthRateLimitGuard,
    {
      provide: PasswordService,
      inject: [ConfigService],
      useFactory: (config: ConfigService) =>
        new PasswordService({
          memoryCost: Number(config.getOrThrow<string>('ARGON2_MEMORY_KIB')),
          timeCost: Number(config.getOrThrow<string>('ARGON2_TIME_COST')),
          parallelism: Number(config.getOrThrow<string>('ARGON2_PARALLELISM')),
        }),
    },
    {
      provide: TokenService,
      inject: [ConfigService],
      useFactory: (config: ConfigService) =>
        new TokenService({
          secret: config.getOrThrow<string>('AUTH_ACCESS_TOKEN_SECRET'),
          accessTtlSeconds: Number(
            config.getOrThrow<string>('AUTH_ACCESS_TOKEN_TTL_SECONDS'),
          ),
          refreshTtlSeconds: Number(
            config.getOrThrow<string>('AUTH_REFRESH_TOKEN_TTL_SECONDS'),
          ),
        }),
    },
    {
      provide: LOGIN_ATTEMPTS,
      inject: [ConfigService],
      useFactory: (config: ConfigService) =>
        new AttemptLimiter(
          Number(config.getOrThrow<string>('LOGIN_MAX_ATTEMPTS')),
          Number(config.getOrThrow<string>('LOGIN_WINDOW_SECONDS')) * 1000,
        ),
    },
    {
      provide: IP_ATTEMPTS,
      inject: [ConfigService],
      useFactory: (config: ConfigService) =>
        new AttemptLimiter(
          Number(config.getOrThrow<string>('AUTH_IP_MAX_ATTEMPTS')),
          Number(config.getOrThrow<string>('AUTH_IP_WINDOW_SECONDS')) * 1000,
        ),
    },
    {
      provide: EMAIL_SENDER,
      inject: [ConfigService],
      useFactory: (config: ConfigService): EmailSender =>
        emailSenderFromConfig({
          nodeEnv: config.get<string>('NODE_ENV') ?? 'development',
          enabled: config.get<string>('CLOUDFLARE_EMAIL_ENABLED') === 'true',
          accountId: config.get<string>('CLOUDFLARE_ACCOUNT_ID') ?? '',
          apiToken: config.get<string>('CLOUDFLARE_EMAIL_API_TOKEN') ?? '',
          from: config.get<string>('CLOUDFLARE_EMAIL_FROM') ?? '',
        }),
    },
    {
      provide: GOOGLE_VERIFIER,
      inject: [ConfigService],
      useFactory: (config: ConfigService) =>
        new GoogleAuthLibraryVerifier(readClientIds(config)),
    },
    {
      provide: FIREBASE_VERIFIER,
      inject: [ConfigService],
      useFactory: (config: ConfigService) =>
        new FirebaseAdminTokenVerifier({
          projectId: config.get<string>('FCM_PROJECT_ID') ?? '',
          clientEmail: config.get<string>('FCM_CLIENT_EMAIL') ?? '',
          privateKey: config.get<string>('FCM_PRIVATE_KEY') ?? '',
        }),
    },
    {
      provide: IDENTITY_STORE,
      inject: [PrismaService],
      useFactory: (prisma: PrismaService) => new PrismaIdentityStore(prisma),
    },
  ],
  exports: [AccessTokenGuard, OptionalAccessTokenGuard, TokenService, IDENTITY_STORE],
})
export class IdentityModule {}

function readClientIds(config: ConfigService): string[] {
  return config
    .getOrThrow<string>('GOOGLE_CLIENT_IDS')
    .split(',')
    .map((item) => item.trim())
    .filter((item) => item.length > 0);
}
