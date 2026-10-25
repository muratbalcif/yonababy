import { afterEach, describe, expect, it, vi } from 'vitest';
import { FirebaseAdminTokenVerifier } from './firebase-id-token-verifier.js';

const { verifyIdToken } = vi.hoisted(() => ({ verifyIdToken: vi.fn() }));

vi.mock('firebase-admin/app', () => ({
  cert: vi.fn(),
  getApps: () => [{ name: 'yonababy' }],
  initializeApp: vi.fn(),
}));

vi.mock('firebase-admin/auth', () => ({
  getAuth: () => ({ verifyIdToken }),
}));

const credential = {
  projectId: 'test-project',
  clientEmail: 'test@example.com',
  privateKey: 'test-only-key',
};

const decoded = {
  uid: 'firebase-test-uid',
  email: '  ADA@EXAMPLE.COM  ',
  email_verified: true,
  firebase: { sign_in_provider: 'google.com' },
};

describe('FirebaseAdminTokenVerifier', () => {
  afterEach(() => {
    vi.resetAllMocks();
  });

  it('requests revocation checks before accepting and normalizing the identity', async () => {
    verifyIdToken.mockResolvedValue(decoded);

    await expect(new FirebaseAdminTokenVerifier(credential).verify('test-id-token')).resolves.toEqual({
      uid: 'firebase-test-uid',
      email: 'ada@example.com',
      emailVerified: true,
      signInProvider: 'google.com',
    });
    expect(verifyIdToken).toHaveBeenCalledWith('test-id-token', true);
  });

  it.each(['auth/id-token-revoked', 'auth/user-disabled'])(
    'rejects %s instead of accepting its still-unexpired token',
    async (code) => {
      // The SDK only checks these account states when checkRevoked is true.
      verifyIdToken.mockImplementation(async (_token: string, checkRevoked = false) => {
        if (checkRevoked) {
          throw Object.assign(new Error('Firebase account unavailable'), { code });
        }
        return decoded;
      });

      await expect(new FirebaseAdminTokenVerifier(credential).verify('test-id-token')).rejects.toMatchObject({
        status: 401,
        response: { code: 'invalid_firebase_token' },
      });
    },
  );

  it.each(['auth/id-token-expired', 'auth/invalid-id-token', 'auth/internal-error'])(
    'maps %s to the public invalid-token response',
    async (code) => {
      verifyIdToken.mockRejectedValue(Object.assign(new Error('private SDK detail'), { code }));

      await expect(new FirebaseAdminTokenVerifier(credential).verify('test-id-token')).rejects.toMatchObject({
        status: 401,
        response: { code: 'invalid_firebase_token', message: 'Kimlik doğrulanamadı.' },
      });
    },
  );

  it('rejects a decoded token without a uid', async () => {
    verifyIdToken.mockResolvedValue({ ...decoded, uid: '' });

    await expect(new FirebaseAdminTokenVerifier(credential).verify('test-id-token')).rejects.toMatchObject({
      status: 401,
      response: { code: 'invalid_firebase_token' },
    });
  });

  it('rejects missing credentials before contacting Firebase', async () => {
    await expect(new FirebaseAdminTokenVerifier({ ...credential, projectId: '' }).verify('test-id-token'))
      .rejects.toMatchObject({ status: 503, response: { code: 'identity_not_configured' } });
    expect(verifyIdToken).not.toHaveBeenCalled();
  });
});
