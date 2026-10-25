import type { INestApplication } from '@nestjs/common';
import { Test } from '@nestjs/testing';
import type { App } from 'supertest/types.js';
import { AppModule } from '../src/app.module.js';
import { configureApp } from '../src/configure-app.js';
import { EMAIL_SENDER } from '../src/identity/email-sender.js';
import type { EmailSender } from '../src/identity/email-sender.js';
import { GOOGLE_VERIFIER } from '../src/identity/google-id-token-verifier.js';
import type { VerifiedGoogleIdentity } from '../src/identity/google-id-token-verifier.js';
import { identityErrors } from '../src/identity/identity.errors.js';
import { IDENTITY_STORE } from '../src/identity/identity.store.js';
import { InMemoryIdentityStore } from '../src/identity/in-memory-identity.store.js';

export class ScriptedGoogleVerifier {
  readonly tokens = new Map<string, VerifiedGoogleIdentity>();

  async verify(idToken: string): Promise<VerifiedGoogleIdentity> {
    const found = this.tokens.get(idToken);
    if (!found) {
      throw identityErrors.invalidGoogleToken();
    }
    return found;
  }
}

export async function createIdentityAppWithEmail(
  email: EmailSender,
): Promise<{
  app: INestApplication<App>;
  store: InMemoryIdentityStore;
}> {
  const store = new InMemoryIdentityStore();
  const moduleFixture = await Test.createTestingModule({
    imports: [AppModule],
  })
    .overrideProvider(IDENTITY_STORE)
    .useValue(store)
    .overrideProvider(EMAIL_SENDER)
    .useValue(email)
    .compile();

  const app = moduleFixture.createNestApplication();
  configureApp(app, ['http://localhost:3000']);
  await app.init();
  return { app, store };
}

export async function createRealGoogleIdentityApp(): Promise<{
  app: INestApplication<App>;
}> {
  const store = new InMemoryIdentityStore();
  const moduleFixture = await Test.createTestingModule({
    imports: [AppModule],
  })
    .overrideProvider(IDENTITY_STORE)
    .useValue(store)
    .compile();

  const app = moduleFixture.createNestApplication();
  configureApp(app, ['http://localhost:3000']);
  await app.init();
  return { app };
}

export async function createPostgresIdentityApp(): Promise<{
  app: INestApplication<App>;
  google: ScriptedGoogleVerifier;
}> {
  const google = new ScriptedGoogleVerifier();
  const moduleFixture = await Test.createTestingModule({
    imports: [AppModule],
  })
    .overrideProvider(GOOGLE_VERIFIER)
    .useValue(google)
    .compile();

  const app = moduleFixture.createNestApplication();
  configureApp(app, ['http://localhost:3000']);
  await app.init();
  return { app, google };
}

export async function createIdentityApp(): Promise<{
  app: INestApplication<App>;
  store: InMemoryIdentityStore;
  google: ScriptedGoogleVerifier;
}> {
  const store = new InMemoryIdentityStore();
  const google = new ScriptedGoogleVerifier();
  const moduleFixture = await Test.createTestingModule({
    imports: [AppModule],
  })
    .overrideProvider(IDENTITY_STORE)
    .useValue(store)
    .overrideProvider(GOOGLE_VERIFIER)
    .useValue(google)
    .compile();

  const app = moduleFixture.createNestApplication();
  configureApp(app, ['http://localhost:3000']);
  await app.init();
  return { app, store, google };
}
