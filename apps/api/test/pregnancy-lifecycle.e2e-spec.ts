import { Test } from '@nestjs/testing';
import type { INestApplication } from '@nestjs/common';
import { addCalendarDays, formatIsoDate, istanbulToday } from '@yonababy/shared';
import request from 'supertest';
import { AppModule } from '../src/app.module.js';
import { configureApp } from '../src/configure-app.js';
import { GOOGLE_VERIFIER } from '../src/identity/google-id-token-verifier.js';
import { IDENTITY_STORE } from '../src/identity/identity.store.js';
import { InMemoryIdentityStore } from '../src/identity/in-memory-identity.store.js';
import { InMemoryPregnancyStore } from '../src/pregnancy/in-memory-pregnancy.store.js';
import { ActivePregnancyConflict, PREGNANCY_STORE } from '../src/pregnancy/pregnancy.store.js';
import { ScriptedGoogleVerifier } from './identity-test-app.js';

const password = 'sifre12345678';

describe('pregnancy lifecycle HTTP', () => {
  let app: INestApplication;
  let pregnancies: InMemoryPregnancyStore;

  beforeEach(async () => {
    pregnancies = new InMemoryPregnancyStore();
    const moduleFixture = await Test.createTestingModule({ imports: [AppModule] })
      .overrideProvider(IDENTITY_STORE)
      .useValue(new InMemoryIdentityStore())
      .overrideProvider(GOOGLE_VERIFIER)
      .useValue(new ScriptedGoogleVerifier())
      .overrideProvider(PREGNANCY_STORE)
      .useValue(pregnancies)
      .compile();
    app = moduleFixture.createNestApplication();
    configureApp(app, ['http://localhost:3000']);
    await app.init();
  });

  afterEach(async () => {
    await app?.close();
  });

  it('audits a date change, skips an unchanged save, and keeps one active row', async () => {
    const today = istanbulToday(new Date());
    const first = formatIsoDate(addCalendarDays(today, -10));
    const next = formatIsoDate(addCalendarDays(today, -20));
    const guest = await request(app.getHttpServer()).post('/api/v1/auth/guest').expect(201);
    const token = guest.body.tokens.accessToken as string;

    await request(app.getHttpServer())
      .post('/api/v1/pregnancy')
      .set('Authorization', `Bearer ${token}`)
      .send({ kind: 'lastPeriod', date: first })
      .expect(201);
    expect(pregnancies.audits).toHaveLength(0);

    await request(app.getHttpServer())
      .post('/api/v1/pregnancy')
      .set('Authorization', `Bearer ${token}`)
      .send({ kind: 'lastPeriod', date: first })
      .expect(201);
    expect(pregnancies.audits).toHaveLength(0);
    expect(pregnancies.rows).toHaveLength(1);

    await request(app.getHttpServer())
      .post('/api/v1/pregnancy')
      .set('Authorization', `Bearer ${token}`)
      .send({ kind: 'lastPeriod', date: next })
      .expect(201);

    expect(pregnancies.rows).toHaveLength(1);
    expect(pregnancies.rows[0]?.status).toBe('active');
    expect(pregnancies.audits).toHaveLength(1);
    expect(pregnancies.audits[0]).toMatchObject({
      actorId: guest.body.user.id,
      action: 'pregnancy.dates_updated',
      targetId: pregnancies.rows[0]?.id,
    });
    expect(pregnancies.audits[0]?.note).toContain(first);
    expect(pregnancies.audits[0]?.note).toContain(next);
    expect(pregnancies.audits[0]?.note).not.toContain('reason');
  });

  it('rolls back a date change when the write fails', async () => {
    const today = istanbulToday(new Date());
    const first = formatIsoDate(today);
    const guest = await request(app.getHttpServer()).post('/api/v1/auth/guest').expect(201);
    const token = guest.body.tokens.accessToken as string;
    await request(app.getHttpServer())
      .post('/api/v1/pregnancy')
      .set('Authorization', `Bearer ${token}`)
      .send({ kind: 'lastPeriod', date: first })
      .expect(201);

    pregnancies.failNextWrite = true;
    await request(app.getHttpServer())
      .post('/api/v1/pregnancy')
      .set('Authorization', `Bearer ${token}`)
      .send({ kind: 'lastPeriod', date: formatIsoDate(addCalendarDays(today, -7)) })
      .expect(500);

    expect(pregnancies.rows[0]?.startDate).toBe(first);
    expect(pregnancies.audits).toHaveLength(0);
    const read = await request(app.getHttpServer())
      .get('/api/v1/pregnancy')
      .set('Authorization', `Bearer ${token}`)
      .expect(200);
    expect(read.body.week).toBe(0);
    expect(read.body.day).toBe(0);
  });

  it('closes without a reason, refuses a second close, and starts a new row', async () => {
    const today = istanbulToday(new Date());
    const owner = await request(app.getHttpServer()).post('/api/v1/auth/guest').expect(201);
    const other = await request(app.getHttpServer()).post('/api/v1/auth/guest').expect(201);
    const token = owner.body.tokens.accessToken as string;
    const date = formatIsoDate(addCalendarDays(today, -14));
    await request(app.getHttpServer())
      .post('/api/v1/pregnancy')
      .set('Authorization', `Bearer ${token}`)
      .send({ kind: 'lastPeriod', date })
      .expect(201);
    const closedId = pregnancies.rows[0]?.id;

    await request(app.getHttpServer())
      .post('/api/v1/pregnancy/close')
      .set('Authorization', `Bearer ${other.body.tokens.accessToken}`)
      .expect(404);
    await request(app.getHttpServer())
      .get('/api/v1/pregnancy')
      .set('Authorization', `Bearer ${other.body.tokens.accessToken}`)
      .expect(204);

    const closed = await request(app.getHttpServer())
      .post('/api/v1/pregnancy/close')
      .set('Authorization', `Bearer ${token}`)
      .expect(200);
    expect(closed.body).toEqual({ status: 'closed' });
    expect(pregnancies.rows[0]).toMatchObject({ id: closedId, status: 'closed' });
    expect(pregnancies.audits.some((entry) => entry.action === 'pregnancy.closed')).toBe(true);

    await request(app.getHttpServer()).post('/api/v1/pregnancy/close').set('Authorization', `Bearer ${token}`).expect(404);
    const hidden = await request(app.getHttpServer())
      .get('/api/v1/pregnancy')
      .set('Authorization', `Bearer ${token}`)
      .expect(204);
    expect(hidden.body).toEqual({});

    const week = await request(app.getHttpServer())
      .get('/api/v1/pregnancy/weeks/4')
      .set('Authorization', `Bearer ${token}`)
      .expect(200);
    expect(week.body.currentWeek).toBeNull();
    expect(week.body.timing).toBe('unknown');

    await request(app.getHttpServer())
      .post('/api/v1/pregnancy')
      .set('Authorization', `Bearer ${token}`)
      .send({ kind: 'lastPeriod', date: formatIsoDate(today) })
      .expect(201);
    expect(pregnancies.rows.filter((row) => row.status === 'closed')).toHaveLength(1);
    expect(pregnancies.rows.filter((row) => row.status === 'active')).toHaveLength(1);
    expect(pregnancies.rows.find((row) => row.id === closedId)?.status).toBe('closed');
    await expect(
      pregnancies.updateActiveDates(
        closedId ?? '',
        owner.body.user.id as string,
        { startDate: date, dueDate: formatIsoDate(addCalendarDays(today, 266)) },
        {
          actorId: owner.body.user.id as string,
          action: 'pregnancy.dates_updated',
          targetId: closedId ?? '',
          note: '{}',
        },
      ),
    ).rejects.toBeInstanceOf(ActivePregnancyConflict);
    expect(pregnancies.rows.find((row) => row.id === closedId)?.status).toBe('closed');
  });

  it('keeps the guest id after upgrade and does not reopen a closed pregnancy', async () => {
    const today = istanbulToday(new Date());
    const guest = await request(app.getHttpServer()).post('/api/v1/auth/guest').expect(201);
    const token = guest.body.tokens.accessToken as string;
    await request(app.getHttpServer())
      .post('/api/v1/pregnancy')
      .set('Authorization', `Bearer ${token}`)
      .send({ kind: 'due', date: formatIsoDate(addCalendarDays(today, 20)) })
      .expect(201);
    const upgraded = await request(app.getHttpServer())
      .post('/api/v1/auth/upgrade-guest')
      .set('Authorization', `Bearer ${token}`)
      .send({ method: 'password', email: 'ada-close@yonababy.dev', password })
      .expect(200);
    expect(upgraded.body.user.id).toBe(guest.body.user.id);

    await request(app.getHttpServer())
      .post('/api/v1/pregnancy/close')
      .set('Authorization', `Bearer ${upgraded.body.tokens.accessToken}`)
      .expect(200);
    expect(pregnancies.rows[0]?.userId).toBe(guest.body.user.id);
    expect(pregnancies.rows[0]?.status).toBe('closed');
  });

  it('rejects a second active row for the same user', async () => {
    const today = istanbulToday(new Date());
    await pregnancies.createActive({
      userId: 'user-1',
      startDate: formatIsoDate(today),
      dueDate: formatIsoDate(addCalendarDays(today, 280)),
    });
    await expect(
      pregnancies.createActive({
        userId: 'user-1',
        startDate: formatIsoDate(addCalendarDays(today, -7)),
        dueDate: formatIsoDate(addCalendarDays(today, 273)),
      }),
    ).rejects.toBeInstanceOf(ActivePregnancyConflict);
    expect(pregnancies.rows.filter((row) => row.status === 'active')).toHaveLength(1);
  });
});
