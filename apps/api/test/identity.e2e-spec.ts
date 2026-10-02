import request from 'supertest';
import {
  createIdentityApp,
  createRealGoogleIdentityApp,
} from './identity-test-app.js';

const password = 'sifre12345678';

describe('Identity HTTP', () => {
  let ctx: Awaited<ReturnType<typeof createIdentityApp>>;

  beforeEach(async () => {
    ctx = await createIdentityApp();
  });

  afterEach(async () => {
    if (ctx?.app) {
      await ctx.app.close();
    }
  });

  it('registers, rejects invalid input, and hides whether an email exists', async () => {
    const created = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({ email: ' Ada@yonababy.dev ', password })
      .expect(201);

    expect(created.body.user.email).toBe('ada@yonababy.dev');
    expect(created.body.user.status).toBe('active');
    expect(JSON.stringify(created.body)).not.toContain(password);

    await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({ email: 'not-an-email', password })
      .expect(400)
      .expect((response) => {
        expect(response.body.code).toBe('validation_error');
      });

    await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({ email: 'weak@yonababy.dev', password: 'short' })
      .expect(400);

    await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({ email: 'weak2@yonababy.dev', password: 'aaaaaaaaaaaa' })
      .expect(400)
      .expect((response) => {
        expect(response.body.code).toBe('password_too_weak');
        expect(response.body.message).not.toContain('aaaaaaaaaaaa');
      });

    const duplicate = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({ email: 'ada@yonababy.dev', password: 'baska12345678' })
      .expect(409);
    expect(duplicate.body.code).toBe('email_unavailable');
    expect(duplicate.body.message).not.toContain('ada@yonababy.dev');
  });

  it('logs in with the same error for an unknown user and a wrong password', async () => {
    await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({ email: 'ada@yonababy.dev', password })
      .expect(201);

    const success = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/login')
      .send({ email: 'ada@yonababy.dev', password })
      .expect(200);
    expect(success.body.tokens.refreshToken).toEqual(expect.any(String));

    const wrong = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/login')
      .send({ email: 'ada@yonababy.dev', password: 'yanlis1234567' })
      .expect(401);
    const missing = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/login')
      .send({ email: 'yok@yonababy.dev', password: 'yanlis1234567' })
      .expect(401);
    expect(wrong.body).toMatchObject({ code: 'invalid_credentials' });
    expect(missing.body.message).toBe(wrong.body.message);
    expect(wrong.body.message).not.toContain('yanlis1234567');
  });

  it('rejects an invalid Google token and accepts a verified mock token', async () => {
    const invalid = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/google')
      .send({ idToken: 'not-a-real-google-id-token' })
      .expect(401);
    expect(invalid.body.code).toBe('invalid_google_token');
    expect(invalid.body.message).not.toContain('not-a-real-google-id-token');

    ctx.google.tokens.set('verified-google-id-token-ada', {
      subject: 'google-subject-ada',
      email: 'ada@yonababy.dev',
      emailVerified: false,
    });
    const unverified = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/google')
      .send({ idToken: 'verified-google-id-token-ada' })
      .expect(401);
    expect(unverified.body.code).toBe('google_email_unverified');

    ctx.google.tokens.set('verified-google-id-token-ada', {
      subject: 'google-subject-ada',
      email: 'ada@yonababy.dev',
      emailVerified: true,
    });
    const created = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/google')
      .send({ idToken: 'verified-google-id-token-ada' })
      .expect(200);
    expect(created.body.user.email).toBe('ada@yonababy.dev');

    await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({ email: 'mevcut@yonababy.dev', password })
      .expect(201);
    ctx.google.tokens.set('verified-google-id-token-mevcut', {
      subject: 'google-subject-mevcut',
      email: 'mevcut@yonababy.dev',
      emailVerified: true,
    });
    const blocked = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/google')
      .send({ idToken: 'verified-google-id-token-mevcut' })
      .expect(409);
    expect(blocked.body.code).toBe('google_account_not_linked');
  });

  it('keeps guest data on the same user and refuses another account', async () => {
    const guest = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/guest')
      .expect(201);
    expect(guest.body.user).toMatchObject({ email: null, status: 'guest' });
    ctx.store.attachOwned(guest.body.user.id, 'pregnancy-1');

    const other = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({ email: 'diger@yonababy.dev', password })
      .expect(201);

    const rejected = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/upgrade-guest')
      .set('Authorization', `Bearer ${guest.body.tokens.accessToken}`)
      .send({ method: 'password', email: 'diger@yonababy.dev', password })
      .expect(409);
    expect(rejected.body.code).toBe('upgrade_rejected');
    expect(ctx.store.owned.get(guest.body.user.id)).toEqual(['pregnancy-1']);
    expect(ctx.store.owned.get(other.body.user.id)).toBeUndefined();

    const upgraded = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/upgrade-guest')
      .set('Authorization', `Bearer ${guest.body.tokens.accessToken}`)
      .send({ method: 'password', email: 'yeni@yonababy.dev', password })
      .expect(200);
    expect(upgraded.body.user).toMatchObject({
      id: guest.body.user.id,
      email: 'yeni@yonababy.dev',
      status: 'active',
    });
    expect(ctx.store.owned.get(guest.body.user.id)).toEqual(['pregnancy-1']);

    const repeated = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/upgrade-guest')
      .set('Authorization', `Bearer ${upgraded.body.tokens.accessToken}`)
      .send({ method: 'password', email: 'yeni@yonababy.dev', password })
      .expect(200);
    expect(repeated.body.user.id).toBe(guest.body.user.id);
  });

  it('rotates refresh tokens, rejects reuse, and ends the session on logout', async () => {
    const created = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({ email: 'ada@yonababy.dev', password })
      .expect(201);
    const first = created.body.tokens.refreshToken as string;
    const access = created.body.tokens.accessToken as string;

    const refreshed = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/refresh')
      .send({ refreshToken: first })
      .expect(200);
    const second = refreshed.body.tokens.refreshToken as string;
    expect(second).not.toBe(first);

    await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/refresh')
      .send({ refreshToken: first })
      .expect(401);

    await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/refresh')
      .send({ refreshToken: second })
      .expect(401);

    const next = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/login')
      .send({ email: 'ada@yonababy.dev', password })
      .expect(200);

    await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/logout')
      .send({ refreshToken: next.body.tokens.refreshToken })
      .expect(204);

    await request(ctx.app.getHttpServer())
      .get('/api/v1/me')
      .set('Authorization', `Bearer ${next.body.tokens.accessToken}`)
      .expect(401);

    await request(ctx.app.getHttpServer())
      .get('/api/v1/me')
      .query({ access_token: access })
      .expect(401);
  });

  it('records a deletion request only for the authenticated user', async () => {
    const ada = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({ email: 'ada@yonababy.dev', password })
      .expect(201);
    const deniz = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({ email: 'deniz@yonababy.dev', password })
      .expect(201);

    await request(ctx.app.getHttpServer())
      .delete('/api/v1/me')
      .set('Authorization', `Bearer ${ada.body.tokens.accessToken}`)
      .send({ userId: deniz.body.user.id })
      .expect(400);

    const denizBefore = await request(ctx.app.getHttpServer())
      .get('/api/v1/me')
      .set('Authorization', `Bearer ${deniz.body.tokens.accessToken}`)
      .expect(200);
    expect(denizBefore.body.deletionRequest).toBeNull();

    const first = await request(ctx.app.getHttpServer())
      .delete('/api/v1/me')
      .set('Authorization', `Bearer ${ada.body.tokens.accessToken}`)
      .expect(200);
    const second = await request(ctx.app.getHttpServer())
      .delete('/api/v1/me')
      .set('Authorization', `Bearer ${ada.body.tokens.accessToken}`)
      .expect(200);
    expect(second.body.id).toBe(first.body.id);
    expect(first.body.status).toBe('pending');

    const denizRequest = await request(ctx.app.getHttpServer())
      .delete('/api/v1/me')
      .set('Authorization', `Bearer ${deniz.body.tokens.accessToken}`)
      .expect(200);
    expect(denizRequest.body.id).not.toBe(first.body.id);

    const adaMe = await request(ctx.app.getHttpServer())
      .get('/api/v1/me')
      .set('Authorization', `Bearer ${ada.body.tokens.accessToken}`)
      .expect(200);
    expect(adaMe.body.deletionRequest.id).toBe(first.body.id);
  });
});

describe('Auth rate limit', () => {
  it('blocks repeated password failures for the same email', async () => {
    const ctx = await createIdentityApp();
    await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({ email: 'ada@yonababy.dev', password })
      .expect(201);

    for (let attempt = 0; attempt < 5; attempt += 1) {
      await request(ctx.app.getHttpServer())
        .post('/api/v1/auth/login')
        .send({ email: 'ada@yonababy.dev', password: 'yanlis1234567' })
        .expect(401);
    }

    const limited = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/login')
      .send({ email: 'ada@yonababy.dev', password: 'yanlis1234567' })
      .expect(429);
    expect(limited.body.code).toBe('rate_limited');
    await ctx.app.close();
  });
});

describe('Google configuration', () => {
  it('returns identity_not_configured without calling a successful login', async () => {
    const ctx = await createRealGoogleIdentityApp();
    const response = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/google')
      .send({ idToken: 'not-a-real-google-token' })
      .expect(503);

    expect(response.body).toMatchObject({
      code: 'identity_not_configured',
    });
    expect(typeof response.body.message).toBe('string');
    expect(typeof response.body.requestId).toBe('string');
    expect(response.text).not.toContain('not-a-real-google-token');
    await ctx.app.close();
  });
});
