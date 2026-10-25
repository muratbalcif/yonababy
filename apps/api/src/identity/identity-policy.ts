import { identityErrors } from './identity.errors.js';

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export function normalizeEmail(value: string): string {
  return value.trim().toLowerCase();
}

export function assertEmail(value: string): string {
  const email = normalizeEmail(value);
  if (email.length > 254 || !EMAIL_PATTERN.test(email)) {
    throw identityErrors.invalidEmail();
  }
  return email;
}

export function assertPasswordPolicy(password: string, email: string): void {
  const longEnough = password.length >= 12 && password.length <= 128;
  const hasLetter = /\p{L}/u.test(password);
  const hasDigit = /\d/.test(password);
  const sameAsEmail = password.toLowerCase() === email.toLowerCase();
  if (!longEnough || !hasLetter || !hasDigit || sameAsEmail) {
    throw identityErrors.passwordTooWeak();
  }
}
