import { Test, type TestingModule } from '@nestjs/testing';
import type { INestApplication } from '@nestjs/common';
import request from 'supertest';
import type { App } from 'supertest/types.js';
import { AppModule } from './../src/app.module.js';
import { configureApp } from './../src/configure-app.js';

describe('Health (e2e)', () => {
  let app: INestApplication<App>;

  beforeEach(async () => {
    process.env.NODE_ENV = 'test';
    process.env.DATABASE_URL =
      'postgresql://yonababy:yonababy@localhost:5432/yonababy?schema=public';
    process.env.CORS_ORIGINS = 'http://localhost:3000';
    process.env.SWAGGER_ENABLED = 'false';
    process.env.AUTH_ACCESS_TOKEN_SECRET =
      'test-only-access-token-secret-32chars-min';
    process.env.ARGON2_MEMORY_KIB = '8192';
    process.env.ARGON2_TIME_COST = '1';
    process.env.ARGON2_PARALLELISM = '1';
    process.env.AUTH_IP_MAX_ATTEMPTS = '1000';

    const moduleFixture: TestingModule = await Test.createTestingModule({
      imports: [AppModule],
    }).compile();

    app = moduleFixture.createNestApplication();
    configureApp(app, ['http://localhost:3000']);
    await app.init();
  });

  it('GET /api/v1/health does not claim the database is healthy', () => {
    return request(app.getHttpServer())
      .get('/api/v1/health')
      .expect(200)
      .expect({
        status: 'ok',
        service: 'yonababy-api',
        database: 'not_checked',
      });
  });

  afterEach(async () => {
    if (app) {
      await app.close();
    }
  });
});
