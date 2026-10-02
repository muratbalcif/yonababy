const emailMessage = 'Geçerli bir e-posta yaz.';
const passwordMessage =
  'Parola en az 12 karakter olmalı ve harf ile rakam içermelidir.';

export function validateCredentials(email: string, password: string): string | null {
  return emailFieldError(email) ?? passwordFieldError(password);
}

export function credentialFieldErrors(
  email: string,
  password: string,
): { email: string | null; password: string | null } {
  return {
    email: emailFieldError(email),
    password: passwordFieldError(password),
  };
}

function emailFieldError(email: string): string | null {
  const normalized = email.trim().toLowerCase();
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(normalized)) {
    return emailMessage;
  }
  return null;
}

function passwordFieldError(password: string): string | null {
  const strong =
    password.length >= 12 &&
    password.length <= 128 &&
    /\p{L}/u.test(password) &&
    /\d/.test(password);
  if (!strong) {
    return passwordMessage;
  }
  return null;
}

export type SessionDestination = 'loading' | 'welcome' | 'onboarding' | 'home';

export function sessionDestination(
  status: 'loading' | 'anonymous' | 'ready',
  session?: { role: string; onboarded: boolean | null },
): SessionDestination {
  if (status === 'loading') {
    return 'loading';
  }
  if (status !== 'ready') {
    return 'welcome';
  }
  if (session?.role === 'guest' && session.onboarded === null) {
    return 'loading';
  }
  if (session?.role === 'guest' && session.onboarded === false) {
    return 'onboarding';
  }
  return 'home';
}

export function keepStoredSessionOnRestoreFailure(
  httpStatus: number | null,
): boolean {
  return httpStatus === null;
}

export type GooglePromptOutcome = 'idle' | 'cancelled' | 'error' | 'token';

export function googlePromptOutcome(
  type: string | undefined,
  idToken: string | undefined,
): GooglePromptOutcome {
  if (!type) {
    return 'idle';
  }
  if (type === 'dismiss' || type === 'cancel' || type === 'dismissed') {
    return 'cancelled';
  }
  if (type === 'error') {
    return 'error';
  }
  if (type === 'success' && idToken && idToken.length > 0) {
    return 'token';
  }
  if (type === 'success') {
    return 'error';
  }
  return 'idle';
}
