import { type INestApplication } from '@nestjs/common';
import { Test } from '@nestjs/testing';
import request from 'supertest';
import { afterAll, beforeAll, describe, expect, it } from 'vitest';
import { ApiError } from '../common/api-error.js';
import { configureApp } from '../configure-app.js';
import { InMemoryPregnancyStore } from '../pregnancy/in-memory-pregnancy.store.js';
import { PregnancyController } from '../pregnancy/pregnancy.controller.js';
import { PregnancyService } from '../pregnancy/pregnancy.service.js';
import { AccessTokenGuard } from './access-token.guard.js';
import { AuthService } from './auth.service.js';
import { identityErrors } from './identity.errors.js';
import { InMemoryIdentityStore } from './in-memory-identity.store.js';
import { emailVerifiedStatus, parseProfileUpdate } from './profile-policy.js';
import { UsersController } from './users.controller.js';
import { IDENTITY_STORE } from './identity.store.js';
import { TokenService } from './token.service.js';

describe('profile and pregnancy access', () => {
  it('hides email verification for a guest and reads provider status', () => {
    expect(emailVerifiedStatus(null, [{ emailVerified: false }])).toBeNull();
    expect(emailVerifiedStatus('a@b.co', [])).toBeNull();
    expect(emailVerifiedStatus('a@b.co', [{ emailVerified: false }])).toBe(false);
    expect(
      emailVerifiedStatus('a@b.co', [
        { emailVerified: false },
        { emailVerified: true },
      ]),
    ).toBe(true);
  });

  it('rejects a display name that is too long', () => {
    expect(() => parseProfileUpdate({ displayName: 'a'.repeat(81) })).toThrow(ApiError);
  });

  it('keeps the same user id when a guest adds a password', async () => {
    const store = new InMemoryIdentityStore();
    const guest = await store.createGuest();
    const upgraded = await store.attachPassword(guest.id, 'a@b.co', 'hash');
    expect(upgraded.id).toBe(guest.id);
    expect(upgraded.email).toBe('a@b.co');
    expect(upgraded.status).not.toBe('guest');
  });

  it('keeps pregnancy rows on the owner and rejects an invalid date', async () => {
    const service = new PregnancyService(new InMemoryPregnancyStore());
    const now = new Date('2026-06-01T09:00:00.000Z');
    const saved = await service.save(
      'owner',
      { kind: 'lastPeriod', date: '2026-01-01' },
      now,
    );
    expect(saved.week).not.toBeNull();
    expect(await service.read('other', now)).toBeNull();
    await service.save('other', { kind: 'due', date: '2026-10-08' }, now);
    const owner = await service.read('owner', now);
    expect(owner?.startDate).toBe(saved.startDate);
    expect(owner?.dueDate).toBe(saved.dueDate);
    await expect(
      service.save('owner', { kind: 'lastPeriod', date: '2026-02-31' }, now),
    ).rejects.toBeInstanceOf(ApiError);
  });
});

describe('profile routes without a session', () => {
  let app: INestApplication;

  beforeAll(async () => {
    const moduleRef = await Test.createTestingModule({
      controllers: [UsersController, PregnancyController],
      providers: [
        AccessTokenGuard,
        { provide: AuthService, useValue: {} },
        { provide: PregnancyService, useValue: {} },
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

  it('refuses profile and pregnancy reads and writes', async () => {
    const server = app.getHttpServer();
    expect((await request(server).get('/api/v1/users/me')).status).toBe(401);
    expect((await request(server).patch('/api/v1/users/me').send({ displayName: 'Ayşe' })).status).toBe(401);
    expect((await request(server).get('/api/v1/pregnancy')).status).toBe(401);
    expect(
      (await request(server).post('/api/v1/pregnancy').send({ kind: 'due', date: '2026-10-08' })).status,
    ).toBe(401);
    expect((await request(server).get('/api/v1/users/me').set('Authorization', 'Bearer bozuk')).status).toBe(401);
  });
});
