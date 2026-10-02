import request from 'supertest';
import { createIdentityApp } from './identity-test-app.js';

const password = 'sifre12345678';

describe('Identity profile and linking', () => {
  let ctx: Awaited<ReturnType<typeof createIdentityApp>>;

  beforeEach(async () => {
    ctx = await createIdentityApp();
  });

  afterEach(async () => {
    if (ctx?.app) {
      await ctx.app.close();
    }
  });

  it('updates only the authenticated profile and writes a deletion audit', async () => {
    const ada = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({ email: 'ada@yonababy.dev', password })
      .expect(201);
    const deniz = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({ email: 'deniz@yonababy.dev', password })
      .expect(201);

    const updated = await request(ctx.app.getHttpServer())
      .patch('/api/v1/users/me')
      .set('Authorization', `Bearer ${ada.body.tokens.accessToken}`)
      .send({
        displayName: 'Ada',
        avatarUrl: 'https://cdn.example/ada.png',
      })
      .expect(200);
    expect(updated.body).toMatchObject({
      id: ada.body.user.id,
      displayName: 'Ada',
      avatarUrl: 'https://cdn.example/ada.png',
    });

    const denizProfile = await request(ctx.app.getHttpServer())
      .get('/api/v1/users/me')
      .set('Authorization', `Bearer ${deniz.body.tokens.accessToken}`)
      .expect(200);
    expect(denizProfile.body.displayName).toBeNull();

    await request(ctx.app.getHttpServer())
      .patch('/api/v1/users/me')
      .set('Authorization', `Bearer ${ada.body.tokens.accessToken}`)
      .send({ avatarUrl: 'http://cdn.example/ada.png' })
      .expect(400);

    const absent = await request(ctx.app.getHttpServer())
      .get('/api/v1/account-deletion-requests/me')
      .set('Authorization', `Bearer ${ada.body.tokens.accessToken}`)
      .expect(200)
      .expect('Content-Type', /json/);
    expect(absent.text).toBe('null');
    expect(absent.body).toBeNull();

    const meBefore = await request(ctx.app.getHttpServer())
      .get('/api/v1/me')
      .set('Authorization', `Bearer ${ada.body.tokens.accessToken}`)
      .expect(200);
    expect(meBefore.body.deletionRequest).toBeNull();

    const created = await request(ctx.app.getHttpServer())
      .delete('/api/v1/me')
      .set('Authorization', `Bearer ${ada.body.tokens.accessToken}`)
      .expect(200);
    expect(
      ctx.store.audits.some(
        (entry) =>
          entry.actorId === ada.body.user.id &&
          entry.action === 'account_deletion_requested',
      ),
    ).toBe(true);

    const own = await request(ctx.app.getHttpServer())
      .get('/api/v1/account-deletion-requests/me')
      .set('Authorization', `Bearer ${ada.body.tokens.accessToken}`)
      .expect(200);
    expect(own.body.id).toBe(created.body.id);
    expect(JSON.stringify(own.body)).not.toContain('internalNote');

    const cancelled = await request(ctx.app.getHttpServer())
      .post('/api/v1/account-deletion-requests/me/cancel')
      .set('Authorization', `Bearer ${ada.body.tokens.accessToken}`)
      .expect(200);
    expect(cancelled.body.status).toBe('cancelled');

    const afterCancel = await request(ctx.app.getHttpServer())
      .get('/api/v1/account-deletion-requests/me')
      .set('Authorization', `Bearer ${ada.body.tokens.accessToken}`)
      .expect(200);
    expect(afterCancel.text).toBe('null');
    const meAfterCancel = await request(ctx.app.getHttpServer())
      .get('/api/v1/me')
      .set('Authorization', `Bearer ${ada.body.tokens.accessToken}`)
      .expect(200);
    expect(meAfterCancel.body.deletionRequest).toBeNull();

    const again = await request(ctx.app.getHttpServer())
      .delete('/api/v1/me')
      .set('Authorization', `Bearer ${ada.body.tokens.accessToken}`)
      .expect(200);
    expect(again.body.id).not.toBe(created.body.id);
  });

  it('links a verified Google subject only to the matching signed-in account', async () => {
    const ada = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({ email: 'ada@yonababy.dev', password })
      .expect(201);
    ctx.google.tokens.set('google-token-for-ada', {
      subject: 'google-ada',
      email: 'ada@yonababy.dev',
      emailVerified: true,
    });
    ctx.google.tokens.set('google-token-for-other', {
      subject: 'google-other',
      email: 'other@yonababy.dev',
      emailVerified: true,
    });

    const linked = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/link-account')
      .set('Authorization', `Bearer ${ada.body.tokens.accessToken}`)
      .send({ method: 'google', idToken: 'google-token-for-ada' })
      .expect(200);
    expect(linked.body.user.id).toBe(ada.body.user.id);

    const rejected = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/link-account')
      .set('Authorization', `Bearer ${ada.body.tokens.accessToken}`)
      .send({ method: 'google', idToken: 'google-token-for-other' })
      .expect(409);
    expect(rejected.body.code).toBe('link_rejected');

    const deniz = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({ email: 'deniz@yonababy.dev', password })
      .expect(201);
    const taken = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/link-account')
      .set('Authorization', `Bearer ${deniz.body.tokens.accessToken}`)
      .send({ method: 'google', idToken: 'google-token-for-ada' })
      .expect(409);
    expect(taken.body.code).toBe('link_rejected');
    expect(deniz.body.user.id).not.toBe(ada.body.user.id);
  });

  it('rate limits repeated failed logins', async () => {
    for (let attempt = 0; attempt < 5; attempt += 1) {
      await request(ctx.app.getHttpServer())
        .post('/api/v1/auth/login')
        .send({ email: 'yok@yonababy.dev', password: 'yanlis1234567' })
        .expect(401);
    }
    const limited = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/login')
      .send({ email: 'yok@yonababy.dev', password: 'yanlis1234567' })
      .expect(429);
    expect(limited.body.code).toBe('rate_limited');
    expect(limited.body.message).not.toContain('yanlis1234567');
  });
});
