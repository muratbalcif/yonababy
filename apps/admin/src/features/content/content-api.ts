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

export function statusLabel(status: EditorialStatus | null, empty: boolean): string {
  if (empty || !status) {
    return 'İçerik yok';
  }
  return EDITORIAL_STATUS_LABELS[status];
}

export async function adminRequest<T>(path: string, init?: RequestInit): Promise<T> {
  const baseUrl = getPublicApiBaseUrl();
  if (!baseUrl) {
    throw new Error('NEXT_PUBLIC_API_URL tanımlı değil.');
  }
  const token = readAdminToken();
  const response = await fetch(`${baseUrl}/api/v1${path}`, {
    ...init,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...init?.headers,
    },
  });
  if (response.status === 204) {
    return undefined as T;
  }
  const body = (await response.json().catch(() => null)) as { message?: string } | null;
  if (!response.ok) {
    throw new Error(body?.message ?? 'İşlem tamamlanamadı.');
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
