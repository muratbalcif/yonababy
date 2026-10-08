import { EDITORIAL_STATUS_LABELS, type EditorialStatus } from '@yonababy/shared';

export type HadithRow = {
  id: string;
  title: string;
  source: string | null;
  collection: string | null;
  book: string | null;
  hadithNumber: string | null;
  surahNumber: number | null;
  ayahNumber: number | null;
  theme: string | null;
  pregnancyWeek: number | null;
  status: string;
  published: boolean;
  grade: string | null;
  verified: boolean;
  syncedAt: string | null;
  englishText?: string | null;
  turkishText?: string | null;
  translationSource?: string | null;
  translationSourceLanguage?: string | null;
  turkishTranslationStatus?: string;
};

export type HadithDetail = HadithRow & {
  body: string;
  arabicText: string | null;
  turkishText: string | null;
  textLanguage: string | null;
  reference: string | null;
  chapter: string | null;
  chapterTitle: string | null;
  narrator: string | null;
  surahName: string | null;
  themeId: string | null;
  weekEnd: number | null;
  priority: number;
  tags: string | null;
  pregnancyDay: number | null;
  publishDate: string | null;
  provider: string | null;
  providerId: string | null;
  verifiedAt: string | null;
  verificationNote: string | null;
  turkishTranslator: string | null;
  translationNote: string | null;
  translationTargetLanguage?: string | null;
  turkishTranslationModel?: string | null;
  translationVersion?: number;
  turkishTranslatedAt?: string | null;
  previousTurkishText?: string | null;
  chapterNumber: string | null;
  createdAt: string | null;
  updatedAt: string | null;
  ayahLinks: Array<{ ayahKey: string; source: string | null }>;
};

export type HadithFilters = {
  collection: string;
  themeId: string;
  grade: string;
  verified: string;
  published: string;
  translationStatus: string;
};

export type HadithAccess = {
  edit: boolean;
  approve: boolean;
  publish: boolean;
};

export type HadithActionId =
  | 'detail'
  | 'translation'
  | 'approve'
  | 'reject'
  | 'retranslate'
  | 'verify'
  | 'publish'
  | 'unpublish'
  | 'submit'
  | 'sync-one';

export type ErrorSummary = {
  invalid_access_token: number;
  rate_limited: number;
  provider_error: number;
  parse_error: number;
  database_error: number;
};

export type SyncCard = {
  status: string;
  state: string;
  jobId: string | null;
  lastSuccessAt: string | null;
  lastAttemptAt: string | null;
  startedAt: string | null;
  updatedAt: string | null;
  total: number;
  processed: number;
  inserted: number;
  created: number | null;
  updated: number | null;
  unchanged: number | null;
  failed: number | null;
  arabicSuccess?: number;
  translationSuccess?: number;
  translationMissing?: number;
  lastError: string | null;
  errorSummary?: ErrorSummary;
};

export type TranslationSummary = {
  total: number;
  missing: number;
  translating: number;
  review: number;
  approved: number;
  failed: number;
};

export const emptyFilters = (): HadithFilters => ({
  collection: '',
  themeId: '',
  grade: '',
  verified: '',
  published: '',
  translationStatus: '',
});

const retranslatable = new Set(['NONE', 'QUEUED', 'FAILED', 'REJECTED', 'REVIEW_REQUIRED', 'TRANSLATED']);

export function hadithActions(row: Pick<HadithRow, 'status' | 'published' | 'verified' | 'turkishTranslationStatus'>, access: HadithAccess): Array<{ id: HadithActionId; label: string }> {
  const translation = row.turkishTranslationStatus ?? 'NONE';
  const items: Array<{ id: HadithActionId; label: string }> = [{ id: 'detail', label: 'Detayı Gör' }];
  if (translation === 'REVIEW_REQUIRED' || translation === 'TRANSLATED' || translation === 'APPROVED' || translation === 'REJECTED') {
    items.push({ id: 'translation', label: 'Çeviriyi Gör' });
  }
  if (access.approve && (translation === 'REVIEW_REQUIRED' || translation === 'TRANSLATED')) {
    items.push({ id: 'approve', label: 'Onayla' }, { id: 'reject', label: 'Reddet' });
  } else if (access.approve && translation === 'APPROVED') {
    items.push({ id: 'reject', label: 'Reddet' });
  }
  if (access.edit && retranslatable.has(translation)) {
    items.push({ id: 'retranslate', label: 'Yeniden Çevir' });
  }
  if (access.approve && !row.verified) {
    items.push({ id: 'verify', label: 'Doğrula' });
  }
  if (access.publish && !row.published && row.verified && row.status === 'approved' && translation === 'APPROVED') {
    items.push({ id: 'publish', label: 'Yayına Al' });
  }
  if (access.publish && row.published) {
    items.push({ id: 'unpublish', label: 'Yayından Kaldır' });
  }
  if (access.edit && (row.status === 'draft' || row.status === 'revision_requested')) {
    items.push({ id: 'submit', label: 'İncelemeye Gönder' });
  }
  if (access.edit) {
    items.push({ id: 'sync-one', label: 'Kaynaktan Güncelle' });
  }
  return items;
}

export function confirmCopy(action: 'approve' | 'reject' | 'publish' | 'retranslate'): { title: string; confirm: string } {
  if (action === 'approve') {
    return { title: 'Bu Türkçe çeviriyi onaylamak istediğinize emin misiniz?', confirm: 'Onayla' };
  }
  if (action === 'reject') {
    return { title: 'Çeviriyi reddetmek istediğinize emin misiniz?', confirm: 'Reddet' };
  }
  if (action === 'publish') {
    return { title: 'Bu hadisi yayına almak istediğinize emin misiniz?', confirm: 'Yayına Al' };
  }
  return { title: 'Bu hadisi yeniden çevirmek istediğinize emin misiniz?', confirm: 'Yeniden Çevir' };
}

export function translationBadge(status: string | undefined): { label: string; className: string } {
  if (status === 'REVIEW_REQUIRED' || status === 'TRANSLATED') {
    return { label: status === 'TRANSLATED' ? 'Çevrildi' : 'İnceleme Bekliyor', className: 'badge badge-wait' };
  }
  if (status === 'APPROVED') {
    return { label: 'Onaylandı', className: 'badge badge-ok' };
  }
  if (status === 'REJECTED') {
    return { label: 'Reddedildi', className: 'badge badge-bad' };
  }
  if (status === 'FAILED') {
    return { label: 'Hatalı', className: 'badge badge-bad' };
  }
  if (status === 'TRANSLATING') {
    return { label: 'Çevriliyor', className: 'badge badge-wait' };
  }
  if (status === 'QUEUED') {
    return { label: 'Kuyrukta', className: 'badge' };
  }
  return { label: 'Çeviri Yok', className: 'badge' };
}

export function publicationBadge(status: string, published: boolean): { label: string; className: string } {
  if (published || status === 'published') {
    return { label: 'Yayında', className: 'badge badge-ok' };
  }
  if (status === 'approved') {
    return { label: 'Onaylandı', className: 'badge badge-ok' };
  }
  if (status === 'review_requested' || status === 'in_review') {
    return { label: editorialLabel(status), className: 'badge badge-wait' };
  }
  if (status === 'revision_requested') {
    return { label: editorialLabel(status), className: 'badge badge-bad' };
  }
  return { label: editorialLabel(status), className: 'badge' };
}

export function sourceLabel(value: string | null | undefined): string {
  if (value === 'GOOGLE_TRANSLATION_FALLBACK') {
    return 'Google yedek';
  }
  if (value === 'GOOGLE_TRANSLATION') {
    return 'Google';
  }
  return blank(value);
}

export function languageLabel(value: string | null | undefined): string {
  if (value === 'en') {
    return 'English';
  }
  if (value === 'tr') {
    return 'Türkçe';
  }
  if (value === 'ar') {
    return 'Arapça';
  }
  return blank(value);
}

export function blank(value: string | null | undefined): string {
  return value && value.trim() ? value : '—';
}

export function stamp(value: string | null | undefined): string {
  if (!value) {
    return '—';
  }
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return '—';
  }
  return date.toLocaleString('tr-TR', { day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit' });
}

export function formatCount(value: number | null | undefined): string {
  if (value === null || value === undefined) {
    return '—';
  }
  return new Intl.NumberFormat('tr-TR').format(value);
}

export function verse(surah: number | null, ayah: number | null): string {
  return surah && ayah ? `${surah}:${ayah}` : '—';
}

export function pageWindow(page: number, pages: number): number[] {
  if (pages < 1) {
    return [1];
  }
  const end = Math.min(pages, Math.max(page + 2, 5));
  const start = Math.max(1, end - 4);
  return Array.from({ length: end - start + 1 }, (_, index) => start + index);
}

export function syncLabel(card: SyncCard | null): string {
  if (!card) {
    return 'Henüz çalışmadı';
  }
  if (card.status === 'QUEUED') {
    return 'Sırada';
  }
  if (card.status === 'RUNNING') {
    return 'Senkronizasyon çalışıyor';
  }
  if (card.status === 'COMPLETED' || card.state === 'ok') {
    return 'Senkronizasyon tamamlandı';
  }
  if (card.status === 'FAILED' || card.state === 'failed') {
    return 'Senkronizasyon hatalı';
  }
  return 'Henüz çalışmadı';
}

export function syncBadgeClass(card: SyncCard | null): string {
  if (!card) {
    return 'badge';
  }
  if (card.status === 'RUNNING' || card.status === 'QUEUED') {
    return 'badge badge-wait';
  }
  if (card.status === 'FAILED' || card.state === 'failed') {
    return 'badge badge-bad';
  }
  if (card.status === 'COMPLETED' || card.state === 'ok') {
    return 'badge badge-ok';
  }
  return 'badge';
}

export function isSyncRunning(card: SyncCard | null): boolean {
  return card?.status === 'QUEUED' || card?.status === 'RUNNING';
}

function editorialLabel(status: string): string {
  if ((Object.keys(EDITORIAL_STATUS_LABELS) as EditorialStatus[]).includes(status as EditorialStatus)) {
    return EDITORIAL_STATUS_LABELS[status as EditorialStatus];
  }
  return status === 'draft' ? 'Taslak' : status;
}
