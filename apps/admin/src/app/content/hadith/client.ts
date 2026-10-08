import { adminRequest } from '@/features/content/content-api';
import type { HadithActionId, HadithDetail, HadithFilters, HadithRow, SyncCard } from './model';

export async function fetchHadithList(page: number, pageSize: number, query: string, filters: HadithFilters): Promise<{ items: HadithRow[]; total: number }> {
  if (pageSize === 100) {
    const start = (page - 1) * 2 + 1;
    const [left, right] = await Promise.all([
      requestPage(start, 50, query, filters),
      requestPage(start + 1, 50, query, filters),
    ]);
    return { items: [...left.items, ...right.items].slice(0, 100), total: left.total };
  }
  return requestPage(page, pageSize, query, filters);
}

export function fetchSyncCard(): Promise<SyncCard> {
  return adminRequest<SyncCard>('/admin/quran/hadith/status');
}

export function fetchHadith(id: string): Promise<HadithDetail> {
  return adminRequest<HadithDetail>(`/admin/quran/hadith/${id}`);
}

export async function performHadithAction(id: string, action: HadithActionId): Promise<void> {
  if (action === 'approve' || action === 'reject' || action === 'retranslate') {
    await adminRequest(`/admin/quran/hadith/${id}/translation/${action}`, {
      method: 'POST',
      body: action === 'retranslate' ? JSON.stringify({ confirm: true }) : undefined,
    });
    return;
  }
  if (action === 'verify') {
    await adminRequest(`/admin/quran/hadith/${id}/verify`, { method: 'POST', body: JSON.stringify({}) });
    return;
  }
  if (action === 'publish' || action === 'unpublish') {
    await adminRequest(`/admin/quran/hadith/${id}/publication`, {
      method: 'POST',
      body: JSON.stringify({ published: action === 'publish' }),
    });
    return;
  }
  if (action === 'submit') {
    await adminRequest(`/admin/content/spirit/${id}/transition`, {
      method: 'POST',
      body: JSON.stringify({ action: 'submit', note: '' }),
    });
    return;
  }
  if (action === 'sync-one') {
    await adminRequest(`/admin/quran/hadith/${id}/sync`, { method: 'POST' });
  }
}

export function doneText(action: HadithActionId): string {
  if (action === 'approve') {
    return 'Çeviri onaylandı.';
  }
  if (action === 'reject') {
    return 'Çeviri reddedildi.';
  }
  if (action === 'retranslate') {
    return 'Yeniden çeviri kuyruğa alındı.';
  }
  if (action === 'verify') {
    return 'Hadis doğrulandı.';
  }
  if (action === 'publish') {
    return 'Hadis yayında.';
  }
  if (action === 'unpublish') {
    return 'Hadis yayından kaldırıldı.';
  }
  if (action === 'submit') {
    return 'Durum güncellendi.';
  }
  if (action === 'sync-one') {
    return 'Kaynak alanları güncellendi.';
  }
  return 'Güncellendi.';
}

function requestPage(page: number, limit: number, query: string, filters: HadithFilters): Promise<{ items: HadithRow[]; total: number }> {
  const params = new URLSearchParams({ page: String(page), limit: String(limit) });
  if (query) {
    params.set('q', query);
  }
  for (const [key, value] of Object.entries(filters)) {
    if (value) {
      params.set(key, value);
    }
  }
  return adminRequest<{ items: HadithRow[]; total: number }>(`/admin/quran/hadith?${params.toString()}`);
}
