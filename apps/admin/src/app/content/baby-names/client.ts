import { babyNameTraits, type BabyNameTraitKey } from '@yonababy/shared';
import { adminRequest, fetchAccess, readAdminToken } from '@/features/content/content-api';

export type NameRow = {
  id: string;
  name: string;
  gender: string;
  origin: string | null;
  meaning: string | null;
  isActive: boolean;
  traits: Array<{ key: string; name: string }>;
};

export const genders = [
  { key: 'female', label: 'Kız' },
  { key: 'male', label: 'Erkek' },
  { key: 'unisex', label: 'Unisex' },
  { key: 'unknown', label: 'Bilinmiyor' },
];

export type NameAccess = {
  canEdit: boolean;
  canPublish: boolean;
  canArchive: boolean;
};

export function genderLabel(key: string): string {
  return genders.find((item) => item.key === key)?.label ?? key;
}

export function isTraitKey(key: string): key is BabyNameTraitKey {
  return babyNameTraits.some((trait) => trait.key === key);
}

export async function readNameAccess(): Promise<NameAccess> {
  if (!readAdminToken()) {
    throw new Error('Önce yönetim girişi yapın.');
  }
  const session = await fetchAccess();
  if (!session.permissions.includes('content.view')) {
    throw new Error('İçerik yetkisi yok. Sahte inceleyen kimliği açılmaz.');
  }
  return {
    canEdit: session.permissions.includes('content.edit'),
    canPublish: session.permissions.includes('content.publish'),
    canArchive: session.permissions.includes('content.archive'),
  };
}

export async function loadBabyNames(search: string, cursor: string | null) {
  const rights = await readNameAccess();
  const params = new URLSearchParams();
  if (search.trim()) params.set('search', search.trim());
  if (cursor) params.set('cursor', cursor);
  const query = params.size > 0 ? `?${params.toString()}` : '';
  const result = await adminRequest<{ items: NameRow[]; nextCursor: string | null }>(`/admin/baby-names${query}`);
  return { ...rights, items: result.items, nextCursor: result.nextCursor };
}

export function loadBabyName(id: string): Promise<NameRow> {
  return adminRequest<NameRow>(`/admin/baby-names/${id}`);
}

export function saveBabyName(id: string | null, body: { name: string; gender: string; origin: string; meaning: string; traits: BabyNameTraitKey[] }) {
  if (id) {
    return adminRequest(`/admin/baby-names/${id}`, { method: 'PATCH', body: JSON.stringify(body) });
  }
  return adminRequest('/admin/baby-names', { method: 'POST', body: JSON.stringify(body) });
}

export function setBabyNameActive(id: string, action: 'publish' | 'archive') {
  return adminRequest(`/admin/baby-names/${id}/${action}`, { method: 'POST' });
}
