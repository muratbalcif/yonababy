import { Test } from '@nestjs/testing';
import type { INestApplication } from '@nestjs/common';
import request from 'supertest';
import { AppModule } from '../src/app.module.js';
import { configureApp } from '../src/configure-app.js';
import { InMemoryEditorialStore } from '../src/editorial/in-memory-editorial.store.js';
import { EDITORIAL_STORE } from '../src/editorial/editorial.store.js';
import { GOOGLE_VERIFIER } from '../src/identity/google-id-token-verifier.js';
import { IDENTITY_STORE } from '../src/identity/identity.store.js';
import { InMemoryIdentityStore } from '../src/identity/in-memory-identity.store.js';
import { InMemoryPregnancyStore } from '../src/pregnancy/in-memory-pregnancy.store.js';
import { PREGNANCY_STORE } from '../src/pregnancy/pregnancy.store.js';
import { ScriptedGoogleVerifier } from './identity-test-app.js';

const password = 'sifre12345678';

describe('editorial HTTP', () => {
  let app: INestApplication;
  let editorial: InMemoryEditorialStore;

  beforeEach(async () => {
    editorial = new InMemoryEditorialStore();
    const moduleFixture = await Test.createTestingModule({ imports: [AppModule] })
      .overrideProvider(IDENTITY_STORE)
      .useValue(new InMemoryIdentityStore())
      .overrideProvider(GOOGLE_VERIFIER)
      .useValue(new ScriptedGoogleVerifier())
      .overrideProvider(PREGNANCY_STORE)
      .useValue(new InMemoryPregnancyStore((week) => editorial.publishedWeek(week)))
      .overrideProvider(EDITORIAL_STORE)
      .useValue(editorial)
      .compile();
    app = moduleFixture.createNestApplication();
    configureApp(app, ['http://localhost:3000']);
    await app.init();
  });

  afterEach(async () => {
    await app?.close();
  });

  it('rejects outsiders and incomplete drafts, then publishes only through separate people', async () => {
    const editor = await account('editor@yonababy.dev');
    const reviewer = await account('reviewer@yonababy.dev');
    const approver = await account('approver@yonababy.dev');
    const publisher = await account('publisher@yonababy.dev');
    const outsider = await account('outsider@yonababy.dev');
    await editorial.grant(editor.id, ['content.view', 'content.edit', 'content.approve']);
    await editorial.grant(reviewer.id, ['content.view', 'content.review']);
    await editorial.grant(approver.id, ['content.view', 'content.approve']);
    await editorial.grant(publisher.id, ['content.view', 'content.publish']);

    await request(app.getHttpServer())
      .get('/api/v1/admin/content/weeks')
      .set('Authorization', `Bearer ${outsider.token}`)
      .expect(403);
    await request(app.getHttpServer())
      .put('/api/v1/admin/content/weeks/42')
      .set('Authorization', `Bearer ${editor.token}`)
      .send(draft())
      .expect(400);

    await request(app.getHttpServer())
      .put('/api/v1/admin/content/weeks/12')
      .set('Authorization', `Bearer ${editor.token}`)
      .send(draft({ url: 'notaurl' }))
      .expect(400);

    await request(app.getHttpServer())
      .put('/api/v1/admin/content/weeks/12')
      .set('Authorization', `Bearer ${editor.token}`)
      .send(draft())
      .expect(200);
    await request(app.getHttpServer())
      .post('/api/v1/admin/content/weeks/12/submit')
      .set('Authorization', `Bearer ${editor.token}`)
      .expect(200);
    await request(app.getHttpServer())
      .post('/api/v1/admin/content/weeks/12/review')
      .set('Authorization', `Bearer ${reviewer.token}`)
      .expect(200);
    await request(app.getHttpServer())
      .post('/api/v1/admin/content/weeks/12/comments')
      .set('Authorization', `Bearer ${reviewer.token}`)
      .send({ note: 'Kaynak başlığı kalsın.' })
      .expect(201);
    await request(app.getHttpServer())
      .post('/api/v1/admin/content/weeks/12/revision')
      .set('Authorization', `Bearer ${reviewer.token}`)
      .send({ note: 'Metni sadeleştir.' })
      .expect(200);
    await request(app.getHttpServer())
      .put('/api/v1/admin/content/weeks/12')
      .set('Authorization', `Bearer ${editor.token}`)
      .send(draft())
      .expect(200);
    await request(app.getHttpServer())
      .post('/api/v1/admin/content/weeks/12/submit')
      .set('Authorization', `Bearer ${editor.token}`)
      .expect(200);
    await request(app.getHttpServer())
      .post('/api/v1/admin/content/weeks/12/review')
      .set('Authorization', `Bearer ${reviewer.token}`)
      .expect(200);
    await request(app.getHttpServer())
      .post('/api/v1/admin/content/weeks/12/approve')
      .set('Authorization', `Bearer ${editor.token}`)
      .expect(403);
    await request(app.getHttpServer())
      .post('/api/v1/admin/content/weeks/12/approve')
      .set('Authorization', `Bearer ${approver.token}`)
      .expect(200);
    await request(app.getHttpServer())
      .post('/api/v1/admin/content/weeks/12/publish')
      .set('Authorization', `Bearer ${approver.token}`)
      .expect(403);

    const hidden = await request(app.getHttpServer())
      .get('/api/v1/pregnancy/weeks/12')
      .set('Authorization', `Bearer ${outsider.token}`)
      .expect(200);
    expect(hidden.body.content).toBeNull();

    await request(app.getHttpServer())
      .post('/api/v1/admin/content/weeks/12/publish')
      .set('Authorization', `Bearer ${publisher.token}`)
      .expect(200);

    const visible = await request(app.getHttpServer())
      .get('/api/v1/pregnancy/weeks/12')
      .set('Authorization', `Bearer ${outsider.token}`)
      .expect(200);
    expect(visible.body.content.summary).toBe('Kısa özet');

    await request(app.getHttpServer())
      .put('/api/v1/admin/content/weeks/12')
      .set('Authorization', `Bearer ${editor.token}`)
      .send(draft({ summary: 'İkinci özet' }))
      .expect(200);
    const unchanged = await request(app.getHttpServer())
      .get('/api/v1/pregnancy/weeks/12')
      .set('Authorization', `Bearer ${outsider.token}`)
      .expect(200);
    expect(unchanged.body.content.summary).toBe('Kısa özet');

    const listed = await request(app.getHttpServer())
      .get('/api/v1/admin/content/weeks')
      .set('Authorization', `Bearer ${reviewer.token}`)
      .expect(200);
    const week = listed.body.weeks.find((item: { week: number }) => item.week === 12);
    expect(week.published).toBe(true);
    expect(week.status).toBe('draft');
    expect(listed.body.weeks).toHaveLength(42);
  });

  it('refuses to submit a draft that has no source', async () => {
    const editor = await account('source@yonababy.dev');
    await editorial.grant(editor.id, ['content.view', 'content.edit']);
    const body = draft();
    body.sources = [];
    await request(app.getHttpServer())
      .put('/api/v1/admin/content/weeks/3')
      .set('Authorization', `Bearer ${editor.token}`)
      .send(body)
      .expect(200);
    await request(app.getHttpServer())
      .post('/api/v1/admin/content/weeks/3/submit')
      .set('Authorization', `Bearer ${editor.token}`)
      .expect(400);
  });

  async function account(email: string): Promise<{ id: string; token: string }> {
    const response = await request(app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({ email, password })
      .expect(201);
    return {
      id: response.body.user.id as string,
      token: response.body.tokens.accessToken as string,
    };
  }
});

function draft(overrides?: { url?: string; summary?: string }) {
  return {
    title: 'Başlık',
    summary: overrides?.summary ?? 'Kısa özet',
    babyDevelopment: 'Bebek notu',
    motherChanges: 'Anne notu',
    notes: 'Ek not',
    sources: [
      {
        title: 'Örnek kaynak',
        organization: 'Örnek kurum',
        url: overrides?.url ?? 'https://example.com/kaynak',
        accessedOn: '2026-10-03',
        sourceType: 'other',
        note: 'Adres doğrulama iddiası taşımaz.',
      },
    ],
  };
}
