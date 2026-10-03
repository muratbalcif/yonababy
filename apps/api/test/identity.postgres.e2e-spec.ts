import { ConfigService } from '@nestjs/config';
import request from 'supertest';
import { Prisma } from '../src/generated/prisma/client.js';
import { PrismaService } from '../src/prisma/prisma.service.js';

const databaseUrl = process.env.YONABABY_TEST_DATABASE_URL ?? '';
if (databaseUrl.length > 0) {
  process.env.DATABASE_URL = databaseUrl;
}

const suite = databaseUrl.length > 0 ? describe : describe.skip;
const password = 'sifre12345678';

suite('Identity PostgreSQL', () => {
  let ctx: {
    app: Awaited<
      ReturnType<
        typeof import('./identity-test-app.js').createPostgresIdentityApp
      >
    >['app'];
  };

  beforeAll(async () => {
    const port = new URL(databaseUrl).port;
    if (port !== '55432') {
      throw new Error('PostgreSQL testi yalnız izole 55432 kapısını kullanır.');
    }
    const { createPostgresIdentityApp } = await import('./identity-test-app.js');
    const created = await createPostgresIdentityApp();
    const configured = new URL(
      created.app.get(ConfigService).getOrThrow<string>('DATABASE_URL'),
    ).port;
    if (configured !== '55432') {
      await created.app.close();
      throw new Error(`API yanlış veritabanı kapısına bağlandı: ${configured}`);
    }
    ctx = created;
    await clearIdentityRows(created.app.get(PrismaService));
  });

  afterAll(async () => {
    if (ctx?.app) {
      await clearIdentityRows(ctx.app.get(PrismaService));
      await ctx.app.close();
    }
  });

  it('applies the identity schema and migration history', async () => {
    const prisma = ctx.app.get(PrismaService);
    const migrations = await prisma.$queryRaw<Array<{ migration_name: string }>>(
      Prisma.sql`SELECT migration_name FROM _prisma_migrations ORDER BY finished_at`,
    );
    expect(migrations.map((row) => row.migration_name)).toEqual([
      '20261002100000_init',
      '20261002140000_identity',
      '20261002150000_profile_and_deletion_ops',
      '20261002160000_password_reset',
      '20261003120000_user_preference',
      '20261003123000_week_content',
      '20261003140000_editorial_workflow',
      '20261003160000_pregnancy_lifecycle',
      '20261003190000_week_size',
    ]);

    const email = await prisma.$queryRaw<Array<{ is_nullable: string }>>(
      Prisma.sql`SELECT is_nullable FROM information_schema.columns WHERE table_schema = 'public' AND table_name = 'User' AND column_name = 'email'`,
    );
    expect(email[0]?.is_nullable).toBe('YES');

    const profile = await prisma.$queryRaw<Array<{ column_name: string }>>(
      Prisma.sql`SELECT column_name FROM information_schema.columns WHERE table_schema = 'public' AND table_name = 'User' AND column_name IN ('displayName', 'avatarUrl', 'updatedAt') ORDER BY column_name`,
    );
    expect(profile.map((row) => row.column_name)).toEqual([
      'avatarUrl',
      'displayName',
      'updatedAt',
    ]);
  });

  it('registers and logs in on PostgreSQL', async () => {
    const created = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({ email: 'pg-ada@yonababy.dev', password })
      .expect(201);
    expect(created.body.user.email).toBe('pg-ada@yonababy.dev');

    const loggedIn = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/login')
      .send({ email: 'pg-ada@yonababy.dev', password })
      .expect(200);
    expect(loggedIn.body.user.id).toBe(created.body.user.id);

    const wrong = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/login')
      .send({ email: 'pg-yok@yonababy.dev', password: 'yanlis1234567' })
      .expect(401);
    expect(wrong.body.code).toBe('invalid_credentials');
  });

  it('keeps the guest id and owned pregnancy on upgrade', async () => {
    const guest = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/guest')
      .expect(201);
    const prisma = ctx.app.get(PrismaService);
    await prisma.pregnancy.create({
      data: {
        userId: guest.body.user.id as string,
        dueDate: new Date('2026-12-01'),
        startDate: new Date('2026-03-01'),
        status: 'active',
      },
    });

    const upgraded = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/upgrade-guest')
      .set('Authorization', `Bearer ${guest.body.tokens.accessToken}`)
      .send({
        method: 'password',
        email: 'pg-yeni@yonababy.dev',
        password,
      })
      .expect(200);
    expect(upgraded.body.user.id).toBe(guest.body.user.id);
    expect(upgraded.body.user.status).toBe('active');

    const pregnancy = await prisma.pregnancy.findFirst({
      where: { userId: guest.body.user.id as string },
    });
    expect(pregnancy?.userId).toBe(guest.body.user.id);
  });

  it('allows history rows and rejects a second active pregnancy', async () => {
    const guest = await request(ctx.app.getHttpServer()).post('/api/v1/auth/guest').expect(201);
    const prisma = ctx.app.get(PrismaService);
    const userId = guest.body.user.id as string;
    await prisma.pregnancy.create({
      data: {
        userId,
        dueDate: new Date('2026-12-01'),
        startDate: new Date('2026-03-01'),
        status: 'closed',
        closedAt: new Date('2026-09-01T00:00:00.000Z'),
      },
    });
    await prisma.pregnancy.create({
      data: {
        userId,
        dueDate: new Date('2027-02-01'),
        startDate: new Date('2026-05-01'),
        status: 'active',
      },
    });
    await expect(
      prisma.pregnancy.create({
        data: {
          userId,
          dueDate: new Date('2027-03-01'),
          startDate: new Date('2026-06-01'),
          status: 'active',
        },
      }),
    ).rejects.toMatchObject({ code: 'P2002' });
    const active = await prisma.pregnancy.count({ where: { userId, status: 'active' } });
    expect(active).toBe(1);
  });

  it('rejects a guest upgrade onto another account', async () => {
    const owner = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({ email: 'pg-sahip@yonababy.dev', password })
      .expect(201);
    const guest = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/guest')
      .expect(201);

    const rejected = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/upgrade-guest')
      .set('Authorization', `Bearer ${guest.body.tokens.accessToken}`)
      .send({
        method: 'password',
        email: 'pg-sahip@yonababy.dev',
        password,
      })
      .expect(409);
    expect(rejected.body.code).toBe('upgrade_rejected');

    const guestRow = await ctx.app.get(PrismaService).user.findUnique({
      where: { id: guest.body.user.id as string },
    });
    expect(guestRow?.status).toBe('guest');
    expect(guestRow?.id).not.toBe(owner.body.user.id);
  });

  it('rotates refresh tokens and allows only one concurrent refresh', async () => {
    const created = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({ email: 'pg-oturum@yonababy.dev', password })
      .expect(201);
    const refreshToken = created.body.tokens.refreshToken as string;

    const rotated = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/refresh')
      .send({ refreshToken })
      .expect(200);
    expect(rotated.body.tokens.refreshToken).not.toBe(refreshToken);

    await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/refresh')
      .send({ refreshToken })
      .expect(401);

    const fresh = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/login')
      .send({ email: 'pg-oturum@yonababy.dev', password })
      .expect(200);
    const raced = await Promise.all([
      request(ctx.app.getHttpServer())
        .post('/api/v1/auth/refresh')
        .send({ refreshToken: fresh.body.tokens.refreshToken }),
      request(ctx.app.getHttpServer())
        .post('/api/v1/auth/refresh')
        .send({ refreshToken: fresh.body.tokens.refreshToken }),
    ]);
    const succeeded = raced.filter((result) => result.status === 200);
    expect(succeeded).toHaveLength(1);
    expect(raced.every((result) => result.status === 200 || result.status === 401)).toBe(
      true,
    );
  });

  it('creates a deletion request only for the authenticated user', async () => {
    const ada = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({ email: 'pg-ada-sil@yonababy.dev', password })
      .expect(201);
    const deniz = await request(ctx.app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({ email: 'pg-deniz@yonababy.dev', password })
      .expect(201);

    await request(ctx.app.getHttpServer())
      .delete('/api/v1/me')
      .set('Authorization', `Bearer ${ada.body.tokens.accessToken}`)
      .send({ userId: deniz.body.user.id })
      .expect(400);

    const created = await request(ctx.app.getHttpServer())
      .delete('/api/v1/me')
      .set('Authorization', `Bearer ${ada.body.tokens.accessToken}`)
      .expect(200);
    expect(created.body.status).toBe('pending');

    const other = await request(ctx.app.getHttpServer())
      .get('/api/v1/me')
      .set('Authorization', `Bearer ${deniz.body.tokens.accessToken}`)
      .expect(200);
    expect(other.body.deletionRequest).toBeNull();
    const otherRows = await ctx.app.get(PrismaService).accountDeletionRequest.findMany({
      where: { userId: deniz.body.user.id as string },
    });
    expect(otherRows).toHaveLength(0);

    const audits = await ctx.app.get(PrismaService).auditLog.findMany({
      where: { actorId: ada.body.user.id as string },
    });
    expect(audits.map((audit) => audit.action)).toContain(
      'account_deletion_requested',
    );
  });
});

async function clearIdentityRows(prisma: PrismaService): Promise<void> {
  await prisma.pregnancy.deleteMany();
  await prisma.userPreference.deleteMany();
  await prisma.staffPermission.deleteMany();
  await prisma.content.updateMany({ data: { authorId: null, approvedById: null } });
  await prisma.passwordResetToken.deleteMany();
  await prisma.auditLog.deleteMany();
  await prisma.accountDeletionRequest.deleteMany();
  await prisma.refreshSession.deleteMany();
  await prisma.identityProviderAccount.deleteMany();
  await prisma.user.deleteMany();
}
