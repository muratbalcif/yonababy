import { OAuth2Client } from 'google-auth-library';
import { AttemptLimiter } from './attempt-limiter.js';
import { GoogleAuthLibraryVerifier } from './google-id-token-verifier.js';
import { identityErrors } from './identity.errors.js';
import { PasswordService } from './password.service.js';

describe('PasswordService', () => {
  const passwords = new PasswordService({
    memoryCost: 8192,
    timeCost: 1,
    parallelism: 1,
  });

  it('stores an Argon2id hash instead of the password', async () => {
    const hash = await passwords.hash('sifre12345678');

    expect(hash).not.toContain('sifre12345678');
    expect(hash.startsWith('$argon2id$')).toBe(true);
    await expect(passwords.verify(hash, 'sifre12345678')).resolves.toBe(true);
    await expect(passwords.verify(null, 'sifre12345678')).resolves.toBe(false);
  });
});

describe('AttemptLimiter', () => {
  it('blocks a key after the configured number of failures', () => {
    const limiter = new AttemptLimiter(2, 60_000);
    limiter.recordFailure('ada@yonababy.dev');
    limiter.recordFailure('ada@yonababy.dev');

    expect(() => limiter.assertAllowed('ada@yonababy.dev')).toThrow(
      identityErrors.rateLimited(),
    );
  });
});

describe('GoogleAuthLibraryVerifier', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('does not invent a successful verification when client ids are missing', async () => {
    const verify = vi.spyOn(OAuth2Client.prototype, 'verifyIdToken');
    const verifier = new GoogleAuthLibraryVerifier([]);

    await expect(verifier.verify('unused-token')).rejects.toMatchObject({
      status: 503,
    });
    expect(verify).not.toHaveBeenCalled();
  });

  it('checks issuer and verified email after the library accepts the token', async () => {
    const verify = vi.spyOn(OAuth2Client.prototype, 'verifyIdToken');
    resolveTicket(verify, {
      sub: 'google-subject',
      iss: 'https://accounts.google.com',
      email: 'ada@yonababy.dev',
      email_verified: true,
    });
    const verifier = new GoogleAuthLibraryVerifier(['web-client-id']);

    await expect(verifier.verify('signed-token')).resolves.toEqual({
      subject: 'google-subject',
      email: 'ada@yonababy.dev',
      emailVerified: true,
    });
    expect(verify).toHaveBeenCalledWith({
      idToken: 'signed-token',
      audience: ['web-client-id'],
    });

    resolveTicket(verify, {
      sub: 'google-subject',
      iss: 'accounts.google.com',
      email: 'ada@yonababy.dev',
      email_verified: false,
    });
    await expect(verifier.verify('signed-token')).resolves.toMatchObject({
      emailVerified: false,
    });

    resolveTicket(verify, {
      sub: 'google-subject',
      iss: 'https://evil.example',
      email: 'ada@yonababy.dev',
      email_verified: true,
    });
    await expect(verifier.verify('signed-token')).rejects.toMatchObject({
      status: 401,
    });
  });

  it('maps library audience, signature, and expiry failures to invalid tokens', async () => {
    vi.spyOn(OAuth2Client.prototype, 'verifyIdToken').mockImplementation((() => {
      throw new Error('Token used too late');
    }) as never);
    const verifier = new GoogleAuthLibraryVerifier(['web-client-id']);

    await expect(verifier.verify('expired-or-bad-signature')).rejects.toMatchObject({
      status: 401,
    });
  });
});

function resolveTicket(
  spy: { mockImplementation: (implementation: never) => unknown },
  payload: Record<string, unknown>,
): void {
  spy.mockImplementation((async () => ({
    getPayload: () => payload,
  })) as never);
}
