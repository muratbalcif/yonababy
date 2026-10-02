import { describe, expect, it } from 'vitest';
import { googleEmailLinkDecision } from '@yonababy/shared';
import {
  googlePromptOutcome,
  keepStoredSessionOnRestoreFailure,
  sessionDestination,
  credentialFieldErrors,
  validateCredentials,
} from './identity-rules';

describe('identity form and session rules', () => {
  it('rejects an invalid login form and accepts a strong password', () => {
    expect(validateCredentials('ada', 'short')).toBe('Geçerli bir e-posta yaz.');
    expect(validateCredentials('ada@yonababy.dev', 'short')).toContain('12 karakter');
    expect(validateCredentials('ada@yonababy.dev', 'sifre12345678')).toBeNull();
  });

  it('places the existing validation message on the matching field', () => {
    expect(credentialFieldErrors('ada', 'sifre12345678').email).toBe(
      'Geçerli bir e-posta yaz.',
    );
    expect(credentialFieldErrors('ada', 'short').password).toContain('12 karakter');
    expect(credentialFieldErrors('ada', 'sifre12345678').password).toBeNull();
    expect(credentialFieldErrors('ada@yonababy.dev', 'short').password).toContain(
      '12 karakter',
    );
    expect(credentialFieldErrors('ada@yonababy.dev', 'sifre12345678')).toEqual({
      email: null,
      password: null,
    });
  });

  it('sends an expired or anonymous session back to welcome', () => {
    expect(sessionDestination('loading')).toBe('loading');
    expect(sessionDestination('anonymous')).toBe('welcome');
    expect(sessionDestination('ready')).toBe('home');
    expect(sessionDestination('ready', { role: 'active', onboarded: false })).toBe('home');
    expect(sessionDestination('ready', { role: 'guest', onboarded: null })).toBe('loading');
    expect(sessionDestination('ready', { role: 'guest', onboarded: false })).toBe('onboarding');
    expect(sessionDestination('ready', { role: 'guest', onboarded: true })).toBe('home');
  });

  it('keeps a stored session when restore has no HTTP response', () => {
    expect(keepStoredSessionOnRestoreFailure(null)).toBe(true);
    expect(keepStoredSessionOnRestoreFailure(401)).toBe(false);
    expect(keepStoredSessionOnRestoreFailure(500)).toBe(false);
  });

  it('treats a dismissed Google prompt as cancellation', () => {
    expect(googlePromptOutcome('dismiss', undefined)).toBe('cancelled');
    expect(googlePromptOutcome('success', undefined)).toBe('error');
    expect(googlePromptOutcome('success', 'verified-token')).toBe('token');
  });

  it('does not link a Google email onto a different account', () => {
    expect(googleEmailLinkDecision('ada@yonababy.dev', 'ada@yonababy.dev', true)).toBe('ok');
    expect(googleEmailLinkDecision('ada@yonababy.dev', 'other@yonababy.dev', true)).toBe(
      'mismatch',
    );
    expect(googleEmailLinkDecision(null, 'ada@yonababy.dev', true)).toBe('mismatch');
    expect(googleEmailLinkDecision('ada@yonababy.dev', 'ada@yonababy.dev', false)).toBe(
      'unverified',
    );
  });
});
