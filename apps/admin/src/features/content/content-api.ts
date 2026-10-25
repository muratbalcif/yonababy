import {
  EDITORIAL_STATUS_LABELS,
  type EditorialContent,
  type EditorialStatus,
  type StaffPermission,
  type WeekContentListItem,
} from '@yonababy/shared';
import { getPublicApiBaseUrl } from '@/config/public-env';

const tokenKey = 'yonababy.admin.accessToken';

export type WeekDetail = {
  week: number;
  current: EditorialContent | null;
  published: EditorialContent | null;
  events: Array<{ id: string; actorId: string; action: string; note: string | null; createdAt: string }>;
};

export function readAdminToken(): string {
  if (typeof window === 'undefined') {
    return '';
  }
  return sessionStorage.getItem(tokenKey) ?? '';
}

export function storeAdminToken(token: string): void {
  sessionStorage.setItem(tokenKey, token);
}

export function clearAdminToken(): void {
  sessionStorage.removeItem(tokenKey);
}

function expireAdminSession(): void {
  if (typeof window === 'undefined') {
    return;
  }
  clearAdminToken();
  if (window.location.pathname !== '/login') {
    window.location.replace('/login');
  }
}

export function statusLabel(status: EditorialStatus | null, empty: boolean): string {
  if (empty || !status) {
    return 'İçerik yok';
  }
  return EDITORIAL_STATUS_LABELS[status];
}

export class AdminRequestError extends Error {
  readonly status: number;

  constructor(message: string, status: number) {
    super(message);
    this.name = 'AdminRequestError';
    this.status = status;
  }
}

export function describeAdminError(error: unknown): string {
  if (error instanceof AdminRequestError) {
    if (error.status === 401) {
      return error.message || 'Oturum doğrulanamadı.';
    }
    if (error.status === 403) {
      return error.message || 'Bu işlem için yetkin yok.';
    }
    if (error.status >= 500) {
      return 'Sunucu hatası. Yeniden dene.';
    }
    return error.message || 'İşlem tamamlanamadı.';
  }
  if (error instanceof TypeError) {
    return 'Bağlantı kurulamadı.';
  }
  if (error instanceof Error && error.message) {
    return error.message;
  }
  return 'İşlem tamamlanamadı.';
}

export async function adminRequest<T>(path: string, init?: RequestInit): Promise<T> {
  const baseUrl = getPublicApiBaseUrl();
  if (!baseUrl) {
    throw new Error('NEXT_PUBLIC_API_URL tanımlı değil.');
  }
  const token = readAdminToken();
  let response: Response;
  try {
    response = await fetch(`${baseUrl}/api/v1${path}`, {
      ...init,
      headers: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...init?.headers,
      },
    });
  } catch (error) {
    if (error instanceof TypeError) {
      throw error;
    }
    throw new Error('Bağlantı kurulamadı.');
  }
  if (response.status === 204) {
    return undefined as T;
  }
  const body = (await response.json().catch(() => null)) as { code?: string; message?: string } | null;
  if (!response.ok) {
    if (response.status === 401 && (body?.code === 'invalid_access_token' || body?.message === 'Oturum doğrulanamadı.')) {
      expireAdminSession();
    }
    throw new AdminRequestError(body?.message ?? 'İşlem tamamlanamadı.', response.status);
  }
  return body as T;
}

export function fetchAccess(): Promise<{ permissions: StaffPermission[] }> {
  return adminRequest('/admin/content/access');
}

export function fetchWeeks(): Promise<{ weeks: WeekContentListItem[] }> {
  return adminRequest('/admin/content/weeks');
}

export function fetchWeek(week: number): Promise<WeekDetail> {
  return adminRequest(`/admin/content/weeks/${week}`);
}

export function saveWeek(week: number, body: unknown): Promise<EditorialContent> {
  return adminRequest(`/admin/content/weeks/${week}`, { method: 'PUT', body: JSON.stringify(body) });
}

export function postWeek(week: number, action: string, body?: unknown): Promise<unknown> {
  return adminRequest(`/admin/content/weeks/${week}/${action}`, {
    method: 'POST',
    body: body ? JSON.stringify(body) : undefined,
  });
}
