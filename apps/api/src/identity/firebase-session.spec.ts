import { describe, expect, it } from 'vitest';
import { firebaseAccountAction } from '@yonababy/shared';
import { ApiError } from '../common/api-error.js';
import {
  type FirebaseIdTokenVerifier,
  type VerifiedFirebaseIdentity,
} from './firebase-id-token-verifier.js';
import { FirebaseSessionService } from './firebase-session.service.js';
import { identityErrors } from './identity.errors.js';
import { InMemoryIdentityStore } from './in-memory-identity.store.js';
import { IDENTITY_PROVIDER } from './identity.constants.js';
import type { IdentityStore } from './identity.store.js';
import type { UserRecord } from './identity.types.js';
import { TokenService } from './token.service.js';

class FakeFirebase implements FirebaseIdTokenVerifier {
  constructor(private readonly identities: Map<string, VerifiedFirebaseIdentity>) {}

  async verify(idToken: string): Promise<VerifiedFirebaseIdentity> {
    const found = this.identities.get(idToken);
    if (!found) {
      throw identityErrors.invalidFirebaseToken();
    }
    return found;
  }
}

function service(store: InMemoryIdentityStore, identities: Map<string, VerifiedFirebaseIdentity>) {
  const tokens = {
    issue: async (_store: IdentityStore, user: UserRecord) => ({
      response: {
        user: {
          id: user.id,
          email: user.email,
          displayName: user.displayName,
          avatarUrl: user.avatarUrl,
          status: user.status,
        },
        tokens: { accessToken: 'access', refreshToken: 'refresh', expiresIn: 60 },
      },
    }),
  };
  return new FirebaseSessionService(store, tokens as unknown as TokenService, new FakeFirebase(identities));
}

function person(uid: string, email: string, provider = 'password', verified = true): VerifiedFirebaseIdentity {
  return { uid, email, emailVerified: verified, signInProvider: provider };
}

async function expectCode(work: Promise<unknown>, code: string) {
  try {
    await work;
    throw new Error('expected failure');
  } catch (error) {
    expect(error).toBeInstanceOf(ApiError);
    expect((error as ApiError).getResponse()).toMatchObject({ code });
  }
}

describe('firebase sessions', () => {
  it('keeps one user when the same Firebase uid returns', async () => {
    const store = new InMemoryIdentityStore();
    const identities = new Map([['firebase-token-ada-0001', person('uid-ada', 'ada@example.com')]]);
    const sessions = service(store, identities);
    const created = await sessions.signIn('firebase-token-ada-0001', 'Ada Yılmaz');
    const again = await sessions.signIn('firebase-token-ada-0001');
    expect(again.user.id).toBe(created.user.id);
    expect((await store.findUserById(created.user.id))?.displayName).toBe('Ada Yılmaz');
  });

  it('asks for a name before creating a Google user and then keeps that user', async () => {
    const store = new InMemoryIdentityStore();
    const identities = new Map([['firebase-token-google-01', person('uid-google', 'google@example.com', 'google.com')]]);
    const sessions = service(store, identities);
    await expectCode(sessions.signIn('firebase-token-google-01'), 'registration_required');
    expect(await store.findUserByEmail('google@example.com')).toBeNull();
    const created = await sessions.signIn('firebase-token-google-01', 'Google Kullanıcı');
    const identity = await store.findIdentity(IDENTITY_PROVIDER.google, 'firebase:uid-google');
    expect(identity?.userId).toBe(created.user.id);
  });

  it('does not merge a verified email into an existing password account', async () => {
    const store = new InMemoryIdentityStore();
    await store.createPasswordUser({ email: 'ada@example.com', passwordHash: 'hash' });
    const identities = new Map([['firebase-token-conflict1', person('uid-other', 'ada@example.com', 'google.com')]]);
    const sessions = service(store, identities);
    await expectCode(sessions.signIn('firebase-token-conflict1', 'Ada Yılmaz'), 'google_account_not_linked');
    expect(await store.findIdentity(IDENTITY_PROVIDER.firebase, 'uid-other')).toBeNull();
  });

  it.each(['google.com', 'apple.com'])('resumes a verified existing account via %s without changing its id', async (provider) => {
    const store = new InMemoryIdentityStore();
    const owner = await store.createPasswordUser({ email: 'ada@gmail.com', passwordHash: 'hash', displayName: 'Ada' });
    const password = await store.findPasswordIdentity(owner.id);
    await store.markIdentityVerified(password!.id);
    const sessions = service(store, new Map([
      ['firebase-token-verified01', person('uid-new', 'ada@gmail.com', provider)],
      ['firebase-token-unverified', person('uid-unverified', 'ada@gmail.com', provider, false)],
    ]));
    await expectCode(sessions.signIn('firebase-token-unverified'), 'google_account_not_linked');
    const result = await sessions.signIn('firebase-token-verified01');
    expect(result.user.id).toBe(owner.id);
    expect(result.user.displayName).toBe('Ada');
    expect((await store.findIdentity(IDENTITY_PROVIDER.firebase, 'uid-new'))?.userId).toBe(owner.id);
    expect((await sessions.signIn('firebase-token-verified01')).user.id).toBe(owner.id);
  });

  it('links a verified Firebase uid only while the password account is signed in', async () => {
    const store = new InMemoryIdentityStore();
    const owner = await store.createPasswordUser({ email: 'ada@example.com', passwordHash: 'hash' });
    const identities = new Map([
      ['firebase-token-unverified', person('uid-link', 'ada@example.com', 'password', false)],
      ['firebase-token-verified01', person('uid-link', 'ada@example.com')],
    ]);
    const sessions = service(store, identities);
    await expectCode(sessions.link(owner.id, 'firebase-token-unverified'), 'link_rejected');
    expect(await store.findIdentity(IDENTITY_PROVIDER.firebase, 'uid-link')).toBeNull();
    const linked = await sessions.link(owner.id, 'firebase-token-verified01');
    const again = await sessions.link(owner.id, 'firebase-token-verified01');
    expect(again.user.id).toBe(owner.id);
    expect((await store.listIdentities(owner.id)).filter((row) => row.provider === IDENTITY_PROVIDER.firebase)).toHaveLength(1);
    expect(linked.user.id).toBe(owner.id);
    expect((await store.findIdentity(IDENTITY_PROVIDER.firebase, 'uid-link'))?.userId).toBe(owner.id);
  });

  it('keeps the guest id when Firebase registration upgrades that guest', async () => {
    const store = new InMemoryIdentityStore();
    const guest = await store.createGuest();
    const identities = new Map([['firebase-token-guest-001', person('uid-guest', 'guest@example.com')]]);
    const sessions = service(store, identities);
    await expectCode(sessions.upgradeGuest(guest.id, 'firebase-token-guest-001'), 'registration_required');
    expect((await store.findUserById(guest.id))?.status).toBe('guest');
    expect(await store.findIdentity(IDENTITY_PROVIDER.firebase, 'uid-guest')).toBeNull();
    const upgraded = await sessions.upgradeGuest(guest.id, 'firebase-token-guest-001', 'Misafir Anne');
    expect(upgraded.user.id).toBe(guest.id);
    expect((await store.findUserById(guest.id))?.status).toBe('active');
  });

  it('rejects a guest upgrade when the email or uid belongs to someone else', async () => {
    const store = new InMemoryIdentityStore();
    const owner = await store.createPasswordUser({ email: 'ada@example.com', passwordHash: 'hash' });
    const guest = await store.createGuest();
    const identities = new Map([
      ['firebase-token-owned-0001', person('uid-owned', 'ada@example.com')],
      ['firebase-token-fresh-0001', person('uid-fresh', 'fresh@example.com')],
    ]);
    const sessions = service(store, identities);
    await expectCode(sessions.upgradeGuest(guest.id, 'firebase-token-owned-0001', 'Ada Yılmaz'), 'upgrade_rejected');
    await sessions.signIn('firebase-token-fresh-0001', 'Taze Kullanıcı');
    const otherGuest = await store.createGuest();
    await expectCode(
      sessions.upgradeGuest(otherGuest.id, 'firebase-token-fresh-0001', 'Taze Kullanıcı'),
      'upgrade_rejected',
    );
    expect(owner.id).not.toBe(guest.id);
  });

  it('rejects an invalid token and a network-style verifier failure', async () => {
    const store = new InMemoryIdentityStore();
    const sessions = service(store, new Map());
    await expectCode(sessions.signIn('firebase-token-missing01'), 'invalid_firebase_token');
    expect(await store.findUserByEmail('ada@example.com')).toBeNull();
    const failing = new FirebaseSessionService(
      store,
      { issue: async () => { throw new Error('unused'); } } as unknown as TokenService,
      { verify: async () => Promise.reject(new Error('network')) },
    );
    await expectCode(failing.signIn('firebase-token-network01'), 'invalid_firebase_token');
  });

  it('chooses conflict, registration and resume without reading email as ownership', () => {
    expect(firebaseAccountAction({
      linkedUserId: null,
      emailOwnerId: 'owner',
      sessionUserId: null,
      sessionIsGuest: false,
      displayNameReady: true,
    })).toBe('conflict');
    expect(firebaseAccountAction({
      linkedUserId: null,
      emailOwnerId: null,
      sessionUserId: null,
      sessionIsGuest: false,
      displayNameReady: false,
    })).toBe('registration');
    expect(firebaseAccountAction({
      linkedUserId: 'same',
      emailOwnerId: 'same',
      sessionUserId: null,
      sessionIsGuest: false,
      displayNameReady: false,
    })).toBe('resume');
  });
});
