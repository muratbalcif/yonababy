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
    expect(missing.body.size).toBeNull();
    expect(missing.body).toMatchObject({ week: 12, timing: 'unknown' });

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
    expect(published.body.size).toBeNull();
    expect(published.body).toMatchObject({ week: 12, currentWeek: null, timing: 'unknown' });

    const hidden = await request(app.getHttpServer())
      .get('/api/v1/pregnancy/weeks/13')
      .set('Authorization', `Bearer ${token}`)
      .expect(200);
    expect(hidden.body.content).toBeNull();
    expect(hidden.body.size).toBeNull();
  });

  it('returns a published size without replacing the development note', async () => {
    const withPregnancy = await request(app.getHttpServer()).post('/api/v1/auth/guest').expect(201);
    const withoutPregnancy = await request(app.getHttpServer()).post('/api/v1/auth/guest').expect(201);
    const today = istanbulToday(new Date());
    await request(app.getHttpServer())
      .post('/api/v1/pregnancy')
      .set('Authorization', `Bearer ${withPregnancy.body.tokens.accessToken}`)
      .send({ kind: 'lastPeriod', date: formatIsoDate(today) })
      .expect(201);

    pregnancies.catalog.push(
      {
        type: 'week_development',
        status: 'published',
        version: 1,
        week: 8,
        development: {
          week: 8,
          title: 'Gelişim',
          summary: 'Gelişim özeti',
          babyDevelopment: 'Bebek notu',
          motherChanges: 'Anne notu',
          notes: 'Not',
          contentVersion: 1,
          reviewStatus: 'published',
          reviewedAt: null,
          sources: [{ title: 'Not kaynağı', url: 'https://example.test/note', organization: null }],
        },
        size: null,
      },
      {
        type: 'week_size',
        status: 'published',
        version: 8,
        week: 8,
        development: {
          week: 8,
          title: 'Boyut satırı notu değil',
          summary: 'Bu özet görünmemeli',
          babyDevelopment: 'Gizli',
          motherChanges: 'Gizli',
          notes: 'Gizli',
          contentVersion: 8,
          reviewStatus: 'published',
          reviewedAt: null,
          sources: [{ title: 'Yanlış', url: 'https://example.test/wrong', organization: null }],
        },
        size: {
          week: 8,
          status: 'published',
          comparisonName: 'test-nesne',
          lengthValue: 25,
          lengthUnit: 'mm',
          lengthMeasurementType: 'crown_rump',
          weightValue: null,
          weightUnit: null,
          imageKey: 'week-size-test',
          reviewedAt: '2026-10-01T00:00:00.000Z',
          sourceName: 'Test kuruluşu',
          sourceUrl: 'https://example.test/size',
        },
      },
      {
        type: 'week_size',
        status: 'draft',
        version: 9,
        week: 8,
        development: null,
        size: {
          week: 8,
          status: 'draft',
          comparisonName: 'taslak-nesne',
          lengthValue: 99,
          lengthUnit: 'cm',
          lengthMeasurementType: 'crown_heel',
          weightValue: 1,
          weightUnit: 'kg',
          imageKey: 'draft',
          reviewedAt: '2026-10-01',
          sourceName: 'Taslak',
          sourceUrl: 'https://example.test/draft',
        },
      },
    );

    const dated = await request(app.getHttpServer())
      .get('/api/v1/pregnancy/weeks/8')
      .set('Authorization', `Bearer ${withPregnancy.body.tokens.accessToken}`)
      .expect(200);
    const undated = await request(app.getHttpServer())
      .get('/api/v1/pregnancy/weeks/8')
      .set('Authorization', `Bearer ${withoutPregnancy.body.tokens.accessToken}`)
      .expect(200);

    expect(dated.body.content.summary).toBe('Gelişim özeti');
    expect(dated.body.content.summary).not.toBe('Bu özet görünmemeli');
    expect(dated.body.size).toEqual({
      comparisonName: 'test-nesne',
      length: { value: 2.5, unit: 'cm', measurementType: 'crown_rump' },
      source: {
        name: 'Test kuruluşu',
        url: 'https://example.test/size',
        reviewedAt: '2026-10-01',
      },
      imageKey: 'week-size-test',
    });
    expect(dated.body.size.weight).toBeUndefined();
    expect(dated.body.currentWeek).toBe(0);
    expect(dated.body.timing).toBe('future');
    expect(undated.body.currentWeek).toBeNull();
    expect(undated.body.timing).toBe('unknown');
    expect(undated.body.content.summary).toBe('Gelişim özeti');
    expect(undated.body.size.comparisonName).toBe('test-nesne');
  });
});
