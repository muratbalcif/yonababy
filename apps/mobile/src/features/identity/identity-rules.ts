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

export const offlineSessionCopy = {
  held: 'Bağlantı kurulamadı. Kayıtlı oturum silinmedi.',
  blocked: 'Kayıtlı oturum duruyor. Önce tekrar dene.',
  retry: 'Tekrar dene',
  release: 'Kayıtlı oturumu bırak',
} as const;

export function canStartNewSession(heldOffline: boolean): boolean {
  return !heldOffline;
}

export const introDestination = {
  skip: '/guest',
  finish: '/guest',
  account: '/register',
} as const;

export const offlineSessionReleaseCopy = {
  title: 'Kayıtlı oturum bırakılsın mı?',
  body: 'Yalnızca bu cihazdaki oturum silinir. Sunucudaki hesap silinmez.',
  confirm: 'Oturumu bırak',
  cancel: 'Vazgeç',
} as const;

export function canReleaseStoredSession(input: { confirmed: boolean; pending: boolean }): boolean {
  return input.confirmed && !input.pending;
}

export function canStartAuthRequest(busy: boolean): boolean {
  return !busy;
}

export function accountAction(role: string | null, hasSession: boolean): 'upgrade' | 'create' {
  return role === 'guest' && hasSession ? 'upgrade' : 'create';
}

export function shouldRefreshSession(input: {
  reason: 'missing-token' | 'unauthorized' | 'other';
  alreadyRefreshed: boolean;
}): boolean {
  if (input.alreadyRefreshed) {
    return false;
  }
  return input.reason === 'missing-token' || input.reason === 'unauthorized';
}

export function authFailureMessage(status: number | null, serverMessage: string): string {
  if (status === null) {
    return 'Bağlantı kurulamadı. Yeniden dene.';
  }
  if (status >= 500) {
    return 'İşlem tamamlanamadı. Biraz sonra yeniden dene.';
  }
  const message = serverMessage.trim();
  if (status === 401 || status === 403) {
    return message || 'Kimlik doğrulanamadı.';
  }
  return message || 'İşlem tamamlanamadı.';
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
