import request from 'supertest';
import type { EmailSender } from '../src/identity/email-sender.js';
import {
  createIdentityApp,
  createIdentityAppWithEmail,
} from './identity-test-app.js';

const password = 'sifre12345678';
const nextPassword = 'yeniSifre123456';

class RecordingEmailSender implements EmailSender {
  readonly configured = true;
  readonly messages: Array<{ to: string; token: string }> = [];
  fail = false;

  async sendPasswordReset(message: { to: string; token: string }): Promise<void> {
    if (this.fail) {
      throw new Error('delivery failed');
    }
    this.messages.push(message);
    if (message.token.length < 20) {
      throw new Error('token was not random');
    }
  }
}

describe('Password reset', () => {
  it('does not pretend mail was sent when transport is unconfigured', async () => {
    const ctx = await createIdentityApp();
    const missing = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/password-reset/request')
      .send({ email: 'yok@yonababy.dev' })
      .expect(503);
    const known = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/password-reset/request')
      .send({ email: 'ada@yonababy.dev' })
      .expect(503);

    expect(missing.body.code).toBe('email_not_configured');
    expect(known.body.code).toBe(missing.body.code);
    expect(missing.body.message).toBe(known.body.message);
    await ctx.app.close();
  });

  it('stores only a hash, rejects reuse, and revokes sessions', async () => {
    const email = new RecordingEmailSender();
    const ctx = await createIdentityAppWithEmail(email);
    const created = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({ email: 'ada@yonababy.dev', password })
      .expect(201);

    const absent = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/password-reset/request')
      .send({ email: 'yok@yonababy.dev' })
      .expect(202);
    const present = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/password-reset/request')
      .send({ email: 'ada@yonababy.dev' })
      .expect(202);
    expect(present.body).toEqual(absent.body);
    expect(email.messages).toHaveLength(1);
    const token = email.messages[0]?.token ?? '';
    const stored = (
      ctx.store as unknown as { resets: Array<{ tokenHash: string }> }
    ).resets;
    expect(stored).toHaveLength(1);
    expect(stored[0]?.tokenHash).not.toBe(token);
    expect(stored[0]?.tokenHash).toHaveLength(64);

    await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/password-reset/confirm')
      .send({ token, password: nextPassword })
      .expect(200);

    await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/password-reset/confirm')
      .send({ token, password: nextPassword })
      .expect(401);

    await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/refresh')
      .send({ refreshToken: created.body.tokens.refreshToken })
      .expect(401);

    await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/login')
      .send({ email: 'ada@yonababy.dev', password })
      .expect(401);
    await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/login')
      .send({ email: 'ada@yonababy.dev', password: nextPassword })
      .expect(200);
    await ctx.app.close();
  });

  it('does not keep a token when delivery fails', async () => {
    const email = new RecordingEmailSender();
    email.fail = true;
    const ctx = await createIdentityAppWithEmail(email);
    await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({ email: 'ada@yonababy.dev', password })
      .expect(201);

    const response = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/password-reset/request')
      .send({ email: 'ada@yonababy.dev' })
      .expect(202);
    expect(response.body.message).not.toContain('gönderildi');

    await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/password-reset/confirm')
      .send({ token: 'a'.repeat(32), password: nextPassword })
      .expect(401);
    await ctx.app.close();
  });

  it('does not expose admin deletion operations', async () => {
    const ctx = await createIdentityApp();
    const created = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({ email: 'ada@yonababy.dev', password })
      .expect(201);

    await request(ctx.app.getHttpServer())
      .get('/api/v1/admin/account-deletion-requests')
      .set('Authorization', `Bearer ${created.body.tokens.accessToken}`)
      .expect(404);
    await request(ctx.app.getHttpServer())
      .post('/api/v1/admin/account-deletion-requests/complete')
      .set('Authorization', `Bearer ${created.body.tokens.accessToken}`)
      .send({ status: 'completed' })
      .expect(404);
    await ctx.app.close();
  });
});
