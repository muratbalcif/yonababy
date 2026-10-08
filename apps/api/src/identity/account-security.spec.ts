import { type INestApplication } from '@nestjs/common';
import { Test } from '@nestjs/testing';
import request from 'supertest';
import { afterAll, beforeAll, describe, expect, it } from 'vitest';
import { configureApp } from '../configure-app.js';
import { AttemptLimiter } from './attempt-limiter.js';
import { AuthController } from './auth.controller.js';
import { AuthRateLimitGuard } from './auth-rate-limit.guard.js';
import { AuthService } from './auth.service.js';
import { FirebaseSessionService } from './firebase-session.service.js';
import { AccessTokenGuard } from './access-token.guard.js';
import { IP_ATTEMPTS } from './attempt-limiter.js';
import { type EmailSender } from './email-sender.js';
import { identityErrors } from './identity.errors.js';
import { InMemoryIdentityStore } from './in-memory-identity.store.js';
import { IDENTITY_STORE } from './identity.store.js';
import { PasswordResetService } from './password-reset.service.js';
import { PasswordService } from './password.service.js';
import { signInMethods } from './profile-policy.js';
import { hashToken, TokenService } from './token.service.js';
import type { GoogleIdTokenVerifier } from './google-id-token-verifier.js';

const passwords = new PasswordService({
  memoryCost: 8192,
  timeCost: 1,
  parallelism: 1,
});

function authFor(store: InMemoryIdentityStore, attempts = new AttemptLimiter(3, 60_000)) {
  const tokens = {
    issue: async () => ({
      response: {
        user: {
          id: 'user',
          email: 'a@b.co',
          displayName: null,
          avatarUrl: null,
          status: 'active',
        },
        tokens: { accessToken: 'access', refreshToken: 'refresh', expiresIn: 60 },
      },
    }),
  };
  return new AuthService(
    store,
    passwords,
    tokens as unknown as TokenService,
    { verify: async () => Promise.reject(new Error('unused')) } as GoogleIdTokenVerifier,
    attempts,
  );
}

describe('account security', () => {
  it('stores the registration name on a new account and a guest upgrade', async () => {
    const store = new InMemoryIdentityStore();
    const auth = authFor(store);
    await auth.register('Ada@Example.com', 'guvenliParola12', 'Ayşe Yılmaz');
    expect((await store.findUserByEmail('ada@example.com'))?.displayName).toBe('Ayşe Yılmaz');

    const guest = await store.createGuest();
    await auth.upgradeGuestWithPassword(guest.id, 'elif@example.com', 'guvenliParola12', 'Elif Demir');
    const upgraded = await store.findUserById(guest.id);
    expect(upgraded?.id).toBe(guest.id);
    expect(upgraded?.displayName).toBe('Elif Demir');
  });

  it('reads password and Google sign-in from stored identities', () => {
    expect(
      signInMethods([
        { provider: 'password', passwordHash: 'hash' },
        { provider: 'google', passwordHash: null },
      ]),
    ).toEqual({ hasPassword: true, hasGoogle: true });
    expect(signInMethods([])).toEqual({ hasPassword: false, hasGoogle: false });
  });

  it('changes a password, revokes refresh sessions and writes an audit', async () => {
    const store = new InMemoryIdentityStore();
    const hash = await passwords.hash('EskiParola123');
    const user = await store.createPasswordUser({
      email: 'a@b.co',
      passwordHash: hash,
    });
    await store.createSession({
      userId: user.id,
      tokenHash: 'old-session',
      expiresAt: new Date(Date.now() + 60_000),
    });
    const auth = authFor(store);

    const changed = await auth.changePassword(user.id, 'EskiParola123', 'YeniParola123');

    expect(changed.tokens.refreshToken).toBe('refresh');
    expect((await store.findSessionByHash('old-session'))?.revokedAt).toBeTruthy();
    expect(store.audits.map((item) => item.action)).toContain('account_password_changed');
    const identity = await store.findPasswordIdentity(user.id);
    expect(identity?.passwordHash).not.toBe(hash);
    expect(identity?.passwordHash).not.toContain('YeniParola123');
  });

  it('rejects a wrong current password and a Google-only account', async () => {
    const store = new InMemoryIdentityStore();
    const user = await store.createPasswordUser({
      email: 'a@b.co',
      passwordHash: await passwords.hash('EskiParola123'),
    });
    const auth = authFor(store);
    await expect(
      auth.changePassword(user.id, 'yanlis-parola', 'YeniParola123'),
    ).rejects.toMatchObject({ status: 401 });
    expect(store.audits).toEqual([]);

    const google = await store.createGoogleUser({
      email: 'g@b.co',
      subject: 'google-subject',
    });
    await expect(
      auth.changePassword(google.id, 'EskiParola123', 'YeniParola123'),
    ).rejects.toMatchObject({ status: 409 });
  });

  it('rate limits repeated current-password failures', async () => {
    const store = new InMemoryIdentityStore();
    const user = await store.createPasswordUser({
      email: 'a@b.co',
      passwordHash: await passwords.hash('EskiParola123'),
    });
    const auth = authFor(store, new AttemptLimiter(2, 60_000));
    await expect(auth.changePassword(user.id, 'yanlis', 'YeniParola123')).rejects.toMatchObject({ status: 401 });
    await expect(auth.changePassword(user.id, 'yanlis', 'YeniParola123')).rejects.toMatchObject({ status: 401 });
    await expect(auth.changePassword(user.id, 'yanlis', 'YeniParola123')).rejects.toMatchObject({ status: 429 });
  });
});

describe('password reset tokens', () => {
  it('accepts one token and rejects a second use or an expired token', async () => {
    const store = new InMemoryIdentityStore();
    const sent: string[] = [];
    const email: EmailSender = {
      configured: true,
      sendPasswordReset: async (message) => {
        sent.push(message.token);
      },
    };
    const resets = new PasswordResetService(
      store,
      passwords,
      email,
      new AttemptLimiter(5, 60_000),
      60,
    );
    const user = await store.createPasswordUser({
      email: 'a@b.co',
      passwordHash: await passwords.hash('EskiParola123'),
    });
    await resets.requestReset('a@b.co');
    await resets.requestReset('yok@b.co');
    expect(sent).toHaveLength(1);

    await resets.confirmReset(sent[0] ?? '', 'YeniParola123');
    await expect(resets.confirmReset(sent[0] ?? '', 'BaskaParola123')).rejects.toMatchObject({
      status: 401,
    });

    await store.createPasswordReset({
      userId: user.id,
      tokenHash: hashToken('expired-reset-token-value'),
      expiresAt: new Date(Date.now() - 1_000),
    });
    await expect(
      resets.confirmReset('expired-reset-token-value', 'YeniParola123'),
    ).rejects.toMatchObject({ status: 401 });
    expect(identityErrors.invalidResetToken().getStatus()).toBe(401);
  });

  it('does not send mail when the sender is not configured', async () => {
    const resets = new PasswordResetService(
      new InMemoryIdentityStore(),
      passwords,
      { configured: false, sendPasswordReset: async () => undefined },
      new AttemptLimiter(5, 60_000),
      60,
    );
    await expect(resets.requestReset('a@b.co')).rejects.toMatchObject({ status: 503 });
  });
});

describe('password change without a session', () => {
  let app: INestApplication;

  beforeAll(async () => {
    const moduleRef = await Test.createTestingModule({
      controllers: [AuthController],
      providers: [
        AccessTokenGuard,
        AuthRateLimitGuard,
        { provide: IP_ATTEMPTS, useValue: new AttemptLimiter(20, 60_000) },
        { provide: AuthService, useValue: {} },
        { provide: FirebaseSessionService, useValue: {} },
        {
          provide: TokenService,
          useValue: {
            readAccess: () => Promise.reject(identityErrors.invalidAccessToken()),
          },
        },
        { provide: IDENTITY_STORE, useValue: {} },
      ],
    }).compile();
    app = moduleRef.createNestApplication();
    configureApp(app, ['http://localhost:3000']);
    await app.init();
  });

  afterAll(async () => {
    await app.close();
  });

  it('refuses the password change', async () => {
    const server = app.getHttpServer();
    expect(
      (await request(server).post('/api/v1/auth/password').send({
        currentPassword: 'EskiParola123',
        password: 'YeniParola123',
      })).status,
    ).toBe(401);
    expect(
      (await request(server).post('/api/v1/auth/password').set('Authorization', 'Bearer bozuk').send({
        currentPassword: 'EskiParola123',
        password: 'YeniParola123',
      })).status,
    ).toBe(401);
  });
});
