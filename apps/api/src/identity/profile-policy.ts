import { identityErrors } from './identity.errors.js';

export function signInMethods(
  identities: Array<{ provider: string; passwordHash: string | null }>,
): { hasPassword: boolean; hasGoogle: boolean } {
  return {
    hasPassword: identities.some(
      (identity) => identity.provider === 'password' && identity.passwordHash != null,
    ),
    hasGoogle: identities.some((identity) => identity.provider === 'google'),
  };
}

export function emailVerifiedStatus(
  email: string | null,
  identities: Array<{ emailVerified: boolean }>,
): boolean | null {
  if (!email || identities.length === 0) {
    return null;
  }
  return identities.some((identity) => identity.emailVerified);
}

export function parseProfileUpdate(input: {
  displayName?: string | null;
  avatarUrl?: string | null;
}): { displayName?: string | null; avatarUrl?: string | null } {
  const result: { displayName?: string | null; avatarUrl?: string | null } = {};
  if (input.displayName !== undefined) {
    result.displayName = parseDisplayName(input.displayName);
  }
  if (input.avatarUrl !== undefined) {
    result.avatarUrl = parseAvatarUrl(input.avatarUrl);
  }
  return result;
}

export function registrationDisplayName(value: string | null | undefined): string | undefined {
  if (value == null || value.trim() === '') {
    return undefined;
  }
  const name = parseDisplayName(value);
  return name ?? undefined;
}

function parseDisplayName(value: string | null): string | null {
  if (value === null || value.trim() === '') {
    return null;
  }
  const name = value.trim();
  if (name.length > 80 || hasControlCharacter(name)) {
    throw identityErrors.invalidProfile();
  }
  return name;
}

function hasControlCharacter(value: string): boolean {
  for (const character of value) {
    const code = character.codePointAt(0) ?? 0;
    if (code <= 31) {
      return true;
    }
  }
  return false;
}

function parseAvatarUrl(value: string | null): string | null {
  if (value === null || value.trim() === '') {
    return null;
  }
  if (value.length > 500) {
    throw identityErrors.invalidProfile();
  }
  let url: URL;
  try {
    url = new URL(value);
  } catch {
    throw identityErrors.invalidProfile();
  }
  if (url.protocol !== 'https:') {
    throw identityErrors.invalidProfile();
  }
  return url.toString();
}
