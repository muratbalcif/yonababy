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
import { PREGNANCY_STORE } from '../src/pregnancy/pregnancy.store.js';
import { ScriptedGoogleVerifier } from './identity-test-app.js';

const password = 'sifre12345678';

describe('pregnancy HTTP', () => {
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

  it('saves a guest pregnancy, keeps it after upgrade, and stores preferences', async () => {
    const guest = await request(app.getHttpServer()).post('/api/v1/auth/guest').expect(201);
    const token = guest.body.tokens.accessToken as string;
    const today = istanbulToday(new Date());
    const date = formatIsoDate(addCalendarDays(today, -10));

    await request(app.getHttpServer()).get('/api/v1/pregnancy').expect(401);

    const created = await request(app.getHttpServer())
      .post('/api/v1/pregnancy')
      .set('Authorization', `Bearer ${token}`)
      .send({ kind: 'lastPeriod', date })
      .expect(201);
    expect(created.body).toMatchObject({ week: 1, day: 3, status: 'active', message: null });

    const other = await request(app.getHttpServer()).post('/api/v1/auth/guest').expect(201);
    const hidden = await request(app.getHttpServer())
      .get('/api/v1/pregnancy')
      .set('Authorization', `Bearer ${other.body.tokens.accessToken}`)
      .expect(204);
    expect(hidden.body).toEqual({});

    const preferences = await request(app.getHttpServer())
      .patch('/api/v1/preferences')
      .set('Authorization', `Bearer ${token}`)
      .send({ growth: true, spirit: false, care: true, journal: true })
      .expect(200);
    expect(preferences.body).toEqual({
      growth: true,
      spirit: false,
      care: true,
      journal: true,
    });
    expect(preferences.body).not.toHaveProperty('deviceToken');

    const upgraded = await request(app.getHttpServer())
      .post('/api/v1/auth/upgrade-guest')
      .set('Authorization', `Bearer ${token}`)
      .send({ method: 'password', email: 'ada@yonababy.dev', password })
      .expect(200);
    expect(upgraded.body.user.id).toBe(guest.body.user.id);

    const kept = await request(app.getHttpServer())
      .get('/api/v1/pregnancy')
      .set('Authorization', `Bearer ${upgraded.body.tokens.accessToken}`)
      .expect(200);
    expect(kept.body.week).toBe(1);
    const keptPreferences = await request(app.getHttpServer())
      .get('/api/v1/preferences')
      .set('Authorization', `Bearer ${upgraded.body.tokens.accessToken}`)
      .expect(200);
    expect(keptPreferences.body.spirit).toBe(false);
    expect(pregnancies.rows.find((row) => row.userId === guest.body.user.id)?.startDate).toBe(date);
  });

  it('rejects an impossible date and lets a registered user save', async () => {
    const today = istanbulToday(new Date());
    const registered = await request(app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({ email: 'ada@yonababy.dev', password })
      .expect(201);
    const token = registered.body.tokens.accessToken as string;

    await request(app.getHttpServer())
      .post('/api/v1/pregnancy')
      .set('Authorization', `Bearer ${token}`)
      .send({ kind: 'lastPeriod', date: formatIsoDate(addCalendarDays(today, 2)) })
      .expect(400)
      .expect((response) => {
        expect(response.body.message).toContain('daha erken');
      });

    await request(app.getHttpServer())
      .post('/api/v1/pregnancy')
      .set('Authorization', `Bearer ${token}`)
      .send({ kind: 'due', date: formatIsoDate(addCalendarDays(today, 20)) })
      .expect(201);

    const read = await request(app.getHttpServer())
      .get('/api/v1/pregnancy')
      .set('Authorization', `Bearer ${token}`)
      .expect(200);
    expect(read.body.week).toBe(37);
    expect(read.body.day).toBe(1);

    await request(app.getHttpServer())
      .post('/api/v1/pregnancy')
      .set('Authorization', `Bearer ${token}`)
      .send({ kind: 'lastPeriod', date: formatIsoDate(today) })
      .expect(201);
    expect(pregnancies.rows).toHaveLength(1);
  });

  it('returns sourced week notes and hides a week without a source', async () => {
    const guest = await request(app.getHttpServer()).post('/api/v1/auth/guest').expect(201);
    const token = guest.body.tokens.accessToken as string;
    await request(app.getHttpServer())
      .get('/api/v1/pregnancy/weeks/42')
      .set('Authorization', `Bearer ${token}`)
      .expect(400);
    await request(app.getHttpServer()).get('/api/v1/pregnancy/weeks/12').expect(401);

    const missing = await request(app.getHttpServer())
      .get('/api/v1/pregnancy/weeks/12')
      .set('Authorization', `Bearer ${token}`)
      .expect(200);
    expect(missing.body.content).toBeNull();

    pregnancies.weeks.set(12, {
      week: 12,
      title: 'Kaynaklı not',
      summary: 'Genel özet.',
      babyDevelopment: 'Genel bebek notu.',
      motherChanges: 'Genel anne notu.',
      notes: 'Teşhis değildir.',
      contentVersion: 1,
      reviewStatus: 'published',
      reviewedAt: null,
      sources: [{ title: 'Örnek kaynak', url: 'https://example.org/week', organization: 'Örnek kurum' }],
    });
    pregnancies.weeks.set(13, {
      week: 13,
      title: 'Kaynaksız',
      summary: 'Gizli kalmalı.',
      babyDevelopment: 'Gizli.',
      motherChanges: 'Gizli.',
      notes: 'Gizli.',
      contentVersion: 1,
      reviewStatus: 'published',
      reviewedAt: null,
      sources: [],
    });

    const published = await request(app.getHttpServer())
      .get('/api/v1/pregnancy/weeks/12')
      .set('Authorization', `Bearer ${token}`)
      .expect(200);
    expect(published.body.content.sources[0].title).toBe('Örnek kaynak');
    expect(published.body.content.babyDevelopment).toBe('Genel bebek notu.');

    const hidden = await request(app.getHttpServer())
      .get('/api/v1/pregnancy/weeks/13')
      .set('Authorization', `Bearer ${token}`)
      .expect(200);
    expect(hidden.body.content).toBeNull();
  });
});
