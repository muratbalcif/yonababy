import type {
  AccountDeletionRequest,
  AuthResponse,
  AuthTokens,
  ContentPreferences,
  PregnancyDateKind,
  PregnancyProfile,
  UpdateProfileRequest,
  UserProfile,
} from '@yonababy/shared';
import { getApiBaseUrl } from '@/config/env';
import { singleFlight } from './refresh-singleflight';

export type AuthUser = UserProfile;
export type { AuthTokens, AuthResponse, UpdateProfileRequest };
export type DeletionRequest = AccountDeletionRequest;

export type MeResult = UserProfile & {
  deletionRequest: DeletionRequest | null;
};

export class AuthRequestError extends Error {
  readonly status: number | null;

  constructor(message: string, status: number | null) {
    super(message);
    this.name = 'AuthRequestError';
    this.status = status;
  }
}

async function postJson<T>(
  path: string,
  body: unknown,
  accessToken?: string,
): Promise<T> {
  const response = await request(path, {
    method: 'POST',
    headers: headers(accessToken),
    body: JSON.stringify(body),
  });
  if (!response.ok) {
    throw new AuthRequestError(await errorMessage(response), response.status);
  }
  return (await response.json()) as T;
}

async function request(path: string, init: RequestInit): Promise<Response> {
  try {
    return await fetch(`${getApiBaseUrl()}${path}`, init);
  } catch {
    throw new AuthRequestError('Bağlantı kurulamadı.', null);
  }
}

function headers(accessToken?: string): Record<string, string> {
  const result: Record<string, string> = { 'content-type': 'application/json' };
  if (accessToken) {
    result.authorization = `Bearer ${accessToken}`;
  }
  return result;
}

async function errorMessage(response: Response): Promise<string> {
  try {
    const body = (await response.json()) as { message?: unknown };
    if (typeof body.message === 'string' && body.message.length > 0) {
      return body.message;
    }
  } catch {
    return 'İşlem tamamlanamadı.';
  }
  return 'İşlem tamamlanamadı.';
}

export function register(email: string, password: string): Promise<AuthResponse> {
  return postJson('/api/v1/auth/register', { email, password });
}

export function login(email: string, password: string): Promise<AuthResponse> {
  return postJson('/api/v1/auth/login', { email, password });
}

export function signInWithGoogle(idToken: string): Promise<AuthResponse> {
  return postJson('/api/v1/auth/google', { idToken });
}

export function createGuest(): Promise<AuthResponse> {
  return postJson('/api/v1/auth/guest', {});
}

export function upgradeGuest(
  accessToken: string,
  body:
    | { method: 'password'; email: string; password: string }
    | { method: 'google'; idToken: string },
): Promise<AuthResponse> {
  return postJson('/api/v1/auth/upgrade-guest', body, accessToken);
}

export function linkGoogleAccount(
  accessToken: string,
  idToken: string,
): Promise<AuthResponse> {
  return postJson(
    '/api/v1/auth/link-account',
    { method: 'google', idToken },
    accessToken,
  );
}

const refreshSlot: { current: Promise<AuthResponse> | null } = { current: null };

export function refreshSession(refreshToken: string): Promise<AuthResponse> {
  return singleFlight(refreshSlot, () =>
    postJson<AuthResponse>('/api/v1/auth/refresh', { refreshToken }),
  );
}

export async function logout(refreshToken: string): Promise<void> {
  const response = await request('/api/v1/auth/logout', {
    method: 'POST',
    headers: { 'content-type': 'application/json' },
    body: JSON.stringify({ refreshToken }),
  });
  if (!response.ok) {
    throw new AuthRequestError(await errorMessage(response), response.status);
  }
}

export async function fetchMe(accessToken: string): Promise<MeResult> {
  const response = await request('/api/v1/me', {
    headers: { authorization: `Bearer ${accessToken}` },
  });
  if (!response.ok) {
    throw new AuthRequestError(await errorMessage(response), response.status);
  }
  return (await response.json()) as MeResult;
}

export async function updateProfile(
  accessToken: string,
  body: UpdateProfileRequest,
): Promise<UserProfile> {
  const response = await request('/api/v1/users/me', {
    method: 'PATCH',
    headers: headers(accessToken),
    body: JSON.stringify(body),
  });
  if (!response.ok) {
    throw new AuthRequestError(await errorMessage(response), response.status);
  }
  return (await response.json()) as UserProfile;
}

export async function requestDeletion(
  accessToken: string,
): Promise<DeletionRequest> {
  const response = await request('/api/v1/me', {
    method: 'DELETE',
    headers: { authorization: `Bearer ${accessToken}` },
  });
  if (!response.ok) {
    throw new AuthRequestError(await errorMessage(response), response.status);
  }
  return (await response.json()) as DeletionRequest;
}

export async function requestPasswordReset(
  email: string,
): Promise<{ status: number; message: string }> {
  const response = await request('/api/v1/auth/password-reset/request', {
    method: 'POST',
    headers: headers(),
    body: JSON.stringify({ email }),
  });
  let message = 'İşlem tamamlanamadı.';
  try {
    const body = (await response.json()) as { message?: unknown };
    if (typeof body.message === 'string' && body.message.length > 0) {
      message = body.message;
    }
  } catch {
    message = 'İşlem tamamlanamadı.';
  }
  return { status: response.status, message };
}

export function cancelDeletion(accessToken: string): Promise<DeletionRequest> {
  return postJson(
    '/api/v1/account-deletion-requests/me/cancel',
    {},
    accessToken,
  );
}

export async function fetchPregnancy(accessToken: string): Promise<PregnancyProfile | null> {
  const response = await request('/api/v1/pregnancy', {
    headers: { authorization: `Bearer ${accessToken}` },
  });
  if (response.status === 204) {
    return null;
  }
  if (!response.ok) {
    throw new AuthRequestError(await errorMessage(response), response.status);
  }
  return (await response.json()) as PregnancyProfile;
}

export function closePregnancy(accessToken: string): Promise<{ status: 'closed' }> {
  return postJson('/api/v1/pregnancy/close', {}, accessToken);
}

export function savePregnancy(
  accessToken: string,
  body: { kind: PregnancyDateKind; date: string },
): Promise<PregnancyProfile> {
  return postJson('/api/v1/pregnancy', body, accessToken);
}

export async function fetchPreferences(accessToken: string): Promise<ContentPreferences> {
  const response = await request('/api/v1/preferences', {
    headers: { authorization: `Bearer ${accessToken}` },
  });
  if (!response.ok) {
    throw new AuthRequestError(await errorMessage(response), response.status);
  }
  return (await response.json()) as ContentPreferences;
}

export function saveContentPreferences(
  accessToken: string,
  body: ContentPreferences,
): Promise<ContentPreferences> {
  return patchJson('/api/v1/preferences', body, accessToken);
}

async function patchJson<T>(path: string, body: unknown, accessToken?: string): Promise<T> {
  const response = await request(path, {
    method: 'PATCH',
    headers: headers(accessToken),
    body: JSON.stringify(body),
  });
  if (!response.ok) {
    throw new AuthRequestError(await errorMessage(response), response.status);
  }
  return (await response.json()) as T;
}
