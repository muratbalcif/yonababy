'use client';

import { FormEvent, useEffect, useState } from 'react';
import { adminRequest, describeAdminError, fetchAccess } from '@/features/content/content-api';
import { TranslationPanel } from './translation-panel';

type HadithRow = {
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

type HadithDetail = HadithRow & {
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
  published: boolean;
  publishDate: string | null;
  provider: string | null;
  providerId: string | null;
  grade: string | null;
  verified: boolean;
  verifiedAt: string | null;
  verificationNote: string | null;
  turkishTranslator: string | null;
  translationSource: string | null;
  translationSourceLanguage?: string | null;
  translationTargetLanguage?: string | null;
  translationNote: string | null;
  turkishTranslationStatus?: string;
  turkishTranslationModel?: string | null;
  translationVersion?: number;
  turkishTranslatedAt?: string | null;
  previousTurkishText?: string | null;
  chapterNumber: string | null;
  createdAt: string | null;
  updatedAt: string | null;
  ayahLinks: Array<{ ayahKey: string; source: string | null }>;
};

type HadithFilters = {
  collection: string;
  themeId: string;
  grade: string;
  verified: string;
  published: string;
  translationStatus: string;
};

type ErrorSummary = {
  invalid_access_token: number;
  rate_limited: number;
  provider_error: number;
  parse_error: number;
  database_error: number;
};

type SyncCard = {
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

type Theme = { id: string; label: string };

export default function HadithPage() {
  const [rows, setRows] = useState<HadithRow[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [query, setQuery] = useState('');
  const [filters, setFilters] = useState<HadithFilters>({ collection: '', themeId: '', grade: '', verified: '', published: '', translationStatus: '' });
  const [card, setCard] = useState<SyncCard | null>(null);
  const [detail, setDetail] = useState<HadithDetail | null>(null);
  const [themes, setThemes] = useState<Theme[]>([]);
  const [message, setMessage] = useState('Yükleniyor…');
  const [watching, setWatching] = useState(false);
  const [showErrors, setShowErrors] = useState(false);
  const [canEdit, setCanEdit] = useState(false);
  const [canApprove, setCanApprove] = useState(false);
  const [canPublish, setCanPublish] = useState(false);

  useEffect(() => {
    void fetchAccess().then((access) => {
      setCanEdit(access.permissions.includes('content.edit'));
      setCanApprove(access.permissions.includes('content.approve'));
      setCanPublish(access.permissions.includes('content.publish'));
    }).catch(() => undefined);
    void adminRequest<{ items: Theme[] }>('/admin/content/spirit/themes')
      .then((payload) => setThemes(payload.items))
      .catch(() => undefined);
  }, []);

  useEffect(() => {
    void load(page, query, filters, setRows, setTotal, setCard, setMessage).then((status) => {
      if (status === 'QUEUED' || status === 'RUNNING') {
        setWatching(true);
        setMessage('Senkronizasyon çalışıyor');
      }
    });
  }, [page, query, filters]);

  useEffect(() => {
    if (!watching) {
      return;
    }
    const timer = window.setInterval(() => {
      void pullStatus(setCard, setMessage, setWatching, page, query, filters, setRows, setTotal);
    }, 3000);
    return () => window.clearInterval(timer);
  }, [watching, page, query, filters]);

  async function open(id: string) {
    const row = await adminRequest<HadithDetail>(`/admin/quran/hadith/${id}`);
    setDetail(row);
  }

  async function syncAll() {
    setMessage('Senkronizasyon başlatılıyor...');
    setShowErrors(false);
    try {
      await adminRequest<{ jobId: string; status: string }>('/admin/quran/hadith/sync', { method: 'POST' });
      setMessage('Senkronizasyon çalışıyor');
      setWatching(true);
    } catch (error) {
      setMessage(describeAdminError(error));
    }
  }

  async function syncOne() {
    if (!detail) {
      return;
    }
    setMessage('Kaynak okunuyor…');
    try {
      await adminRequest(`/admin/quran/hadith/${detail.id}/sync`, { method: 'POST' });
      await open(detail.id);
      setMessage('Kaynak alanları güncellendi.');
    } catch (error) {
      setMessage(error instanceof Error ? error.message : 'Kaynak güncellenemedi.');
    }
  }

  async function translation(action: 'approve' | 'reject' | 'retranslate') {
    if (!detail) {
      return;
    }
    try {
      await adminRequest(`/admin/quran/hadith/${detail.id}/translation/${action}`, {
        method: 'POST',
        body: action === 'retranslate' ? JSON.stringify({ confirm: true }) : undefined,
      });
      await open(detail.id);
      setMessage(action === 'approve' ? 'Çeviri onaylandı.' : action === 'reject' ? 'Çeviri reddedildi.' : 'Yeniden çeviri kuyruğa alındı.');
    } catch (error) {
      setMessage(describeAdminError(error));
    }
  }

  async function save(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!detail) {
      return;
    }
    const form = new FormData(event.currentTarget);
    const week = String(form.get('week') ?? '');
    const weekNumber = week === '' ? null : Number(week);
    await adminRequest(`/admin/quran/hadith/${detail.id}`, {
      method: 'PATCH',
      body: JSON.stringify({
        themeId: String(form.get('themeId') ?? '') || null,
        weekStart: weekNumber,
        weekEnd: weekNumber,
        priority: Number(form.get('priority') ?? detail.priority),
        turkishText: String(form.get('turkishText') ?? ''),
        turkishTranslator: String(form.get('turkishTranslator') ?? '') || null,
        translationSource: String(form.get('translationSource') ?? '') || null,
        translationNote: String(form.get('translationNote') ?? '') || null,
      }),
    });
    await open(detail.id);
    setMessage('Tema ve hafta kaydedildi.');
  }

  async function verify() {
    if (!detail) {
      return;
    }
    await adminRequest(`/admin/quran/hadith/${detail.id}/verify`, { method: 'POST', body: JSON.stringify({}) });
    await open(detail.id);
    setMessage('Hadis doğrulandı.');
  }

  async function publication(published: boolean) {
    if (!detail) {
      return;
    }
    await adminRequest(`/admin/quran/hadith/${detail.id}/publication`, {
      method: 'POST',
      body: JSON.stringify({ published }),
    });
    await open(detail.id);
    setMessage(published ? 'Hadis yayında.' : 'Hadis yayından kaldırıldı.');
  }

  async function move(action: string) {
    if (!detail) {
      return;
    }
    await adminRequest(`/admin/content/spirit/${detail.id}/transition`, {
      method: 'POST',
      body: JSON.stringify({ action, note: '' }),
    });
    await open(detail.id);
    setMessage('Durum güncellendi.');
  }

  return (
    <>
      <p className="lede">Hadisler Quran Foundation Hadiths by Ayah kaydından taslak olarak gelir. Yeni kayıt kendiliğinden yayımlanmaz.</p>
      <p className="status">{message}</p>
      <section className="stack">
        <h2>Kaynaklar / Senkronizasyon</h2>
        <h3>Quran Foundation — Hadiths by Ayah</h3>
        <p>Durum: {jobLabel(card)}</p>
        <p>Son başarılı sync: {stamp(card?.lastSuccessAt)}</p>
        <p>Son deneme: {stamp(card?.lastAttemptAt)}</p>
        <p>Toplam: {card?.total ?? '—'} · İşlenen: {card?.processed ?? 0}</p>
        <p>Yeni: {count(card?.inserted ?? card?.created)} · Güncellenen: {count(card?.updated)} · Değişmeyen: {count(card?.unchanged)} · Hatalı: {count(card?.failed)}</p>
        <p>Arapça: {count(card?.arabicSuccess)} · Türkçe çeviri: {count(card?.translationSuccess)} · Türkçe eksik: {count(card?.translationMissing)}</p>
        {canEdit ? <button type="button" onClick={() => void syncAll()} disabled={watching}>Şimdi Senkronize Et</button> : null}
        {(card?.failed ?? 0) > 0 ? <button type="button" onClick={() => setShowErrors((open) => !open)}>Hataları Gör</button> : null}
        {showErrors && card?.errorSummary ? <ErrorList summary={card.errorSummary} lastError={card.lastError} /> : null}
      </section>
      <TranslationPanel canEdit={canEdit} canApprove={canApprove} />
      <form className="stack" onSubmit={(event) => {
        event.preventDefault();
        const form = new FormData(event.currentTarget);
        setPage(1);
        setQuery(String(form.get('q') ?? ''));
        setFilters({
          collection: String(form.get('collection') ?? ''),
          themeId: String(form.get('themeId') ?? ''),
          grade: String(form.get('grade') ?? ''),
          verified: String(form.get('verified') ?? ''),
          published: String(form.get('published') ?? ''),
          translationStatus: String(form.get('translationStatus') ?? ''),
        });
      }}>
        <input name="q" defaultValue={query} placeholder="Metin, numara, koleksiyon veya kaynak kimliği" />
        <input name="collection" defaultValue={filters.collection} placeholder="Koleksiyon" />
        <select name="themeId" defaultValue={filters.themeId}>
          <option value="">Kategori</option>
          {themes.map((theme) => <option key={theme.id} value={theme.id}>{theme.label}</option>)}
        </select>
        <input name="grade" defaultValue={filters.grade} placeholder="Derece" />
        <select name="verified" defaultValue={filters.verified}>
          <option value="">Doğrulama</option>
          <option value="true">Doğrulandı</option>
          <option value="false">Doğrulanmadı</option>
        </select>
        <select name="published" defaultValue={filters.published}>
          <option value="">Yayın</option>
          <option value="true">Yayında</option>
          <option value="false">Yayında değil</option>
        </select>
        <select name="translationStatus" defaultValue={filters.translationStatus}>
          <option value="">Çeviri durumu</option>
          <option value="NONE">Yok</option>
          <option value="REVIEW_REQUIRED">İnceleme</option>
          <option value="APPROVED">Onaylı</option>
          <option value="REJECTED">Reddedildi</option>
          <option value="FAILED">Hatalı</option>
        </select>
        <button type="submit">Ara</button>
      </form>
      <div className="data-table-wrap">
        <table className="data">
          <thead>
            <tr>
              <th>Tür</th><th>Hadis</th><th>İngilizce</th><th>Türkçe</th><th>Çeviri kaynağı</th><th>Kaynak dil</th><th>Çeviri durumu</th><th>Kaynak</th><th>Koleksiyon</th><th>Kitap</th><th>Hadis No</th><th>Derece</th><th>İlgili Ayet</th><th>Tema</th><th>Doğrulama</th><th>Yayın Durumu</th><th>Son Sync</th>
            </tr>
          </thead>
          <tbody>
            {rows.map((row) => (
              <tr key={row.id} className="is-clickable" onClick={() => void open(row.id)}>
                <td>Hadis</td>
                <td>{row.title}</td>
                <td>{clip(row.englishText)}</td>
                <td>{clip(row.turkishText)}</td>
                <td>{sourceLabel(row.translationSource)}</td>
                <td>{blank(row.translationSourceLanguage ?? null)}</td>
                <td>{blank(row.turkishTranslationStatus ?? null)}</td>
                <td>{blank(row.source)}</td>
                <td>{blank(row.collection)}</td>
                <td>{blank(row.book)}</td>
                <td>{blank(row.hadithNumber)}</td>
                <td>{blank(row.grade)}</td>
                <td>{verse(row.surahNumber, row.ayahNumber)}</td>
                <td>{blank(row.theme)}</td>
                <td>{row.verified ? 'Doğrulandı' : 'Bekliyor'}</td>
                <td>{row.published ? 'Yayında' : row.status}</td>
                <td>{stamp(row.syncedAt)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <ul className="data-cards">
        {rows.map((row) => (
          <li key={row.id}>
            <button type="button" onClick={() => void open(row.id)}>{row.title}</button>
            <p>{blank(row.collection)} · {sourceLabel(row.translationSource)} · {blank(row.turkishTranslationStatus ?? null)} · {row.status}</p>
          </li>
        ))}
      </ul>
      <p>{total} kayıt · sayfa {page}</p>
      <button type="button" disabled={page < 2} onClick={() => setPage((current) => current - 1)}>Önceki</button>
      <button type="button" disabled={page * 20 >= total} onClick={() => setPage((current) => current + 1)}>Sonraki</button>
      {detail ? (
        <article className="stack">
          <h2>{detail.title}</h2>
          <h3>Arapça Kaynak</h3>
          <p>{blank(detail.arabicText)}</p>
          <h3>İngilizce Kaynak</h3>
          <p>{blank(detail.englishText)}</p>
          <h3>Google Türkçe Çeviri</h3>
          <p>{blank(detail.turkishText)}</p>
          <p>Çeviri kaynağı: {sourceLabel(detail.translationSource)} · Kaynak dil: {blank(detail.translationSourceLanguage ?? null)} · Hedef dil: {blank(detail.translationTargetLanguage ?? null)}</p>
          <p>Çeviri durumu: {detail.turkishTranslationStatus ?? 'NONE'}</p>
          <p>Model: {blank(detail.turkishTranslationModel ?? null)} · Sürüm: {detail.translationVersion ?? 0} · Tarih: {stamp(detail.turkishTranslatedAt ?? null)}</p>
          {detail.previousTurkishText ? <p>Önceki onaylı çeviri: {detail.previousTurkishText}</p> : null}
          {detail.textLanguage && detail.textLanguage !== 'tr' ? <p>Kaynak metni ({detail.textLanguage}): {detail.body}</p> : null}
          <p>Kaynak: {blank(detail.source)}</p>
          <p>Koleksiyon: {blank(detail.collection)}</p>
          <p>Kitap: {blank(detail.book)}</p>
          <p>Bölüm: {blank(detail.chapterTitle ?? detail.chapter)}</p>
          <p>Hadis no: {blank(detail.hadithNumber)}</p>
          <p>Derece: {blank(detail.grade)}</p>
          <p>Doğrulama: {detail.verified ? 'Doğrulandı' : 'Bekliyor'}</p>
          <p>Ayet bağlantısı: {detail.ayahLinks?.length ? detail.ayahLinks.map((link) => link.ayahKey).join(', ') : verse(detail.surahNumber, detail.ayahNumber)}</p>
          <p>İlgili sure: {blank(detail.surahName) === '—' ? detail.surahNumber ?? '—' : detail.surahName}</p>
          <p>İlgili ayet: {detail.ayahNumber ?? '—'}</p>
          <p>Yayın durumu: {detail.status}</p>
          <p>Publish date: {stamp(detail.publishDate)}</p>
          <p>Provider: {blank(detail.provider)}</p>
          <p>Provider ID: {blank(detail.providerId)}</p>
          <p>Son sync: {stamp(detail.syncedAt)}</p>
          <p>Ravi: {blank(detail.narrator)}</p>
          <p>Etiket: {blank(detail.tags)}</p>
          <p>Gebelik günü: {detail.pregnancyDay ?? '—'}</p>
          {canEdit ? (
            <form key={detail.id} className="stack" onSubmit={(event) => void save(event)}>
              <label>Tema
                <select name="themeId" defaultValue={detail.themeId ?? ''}>
                  <option value="">Seçilmedi</option>
                  {themes.map((theme) => <option key={theme.id} value={theme.id}>{theme.label}</option>)}
                </select>
              </label>
              <label>Gebelik haftası
                <input name="week" type="number" min={0} max={42} defaultValue={detail.pregnancyWeek ?? ''} />
              </label>
              <label>Türkçe metin
                <textarea name="turkishText" rows={4} defaultValue={detail.turkishText ?? ''} />
              </label>
              <label>Çevirmen
                <input name="turkishTranslator" defaultValue={detail.turkishTranslator ?? ''} />
              </label>
              <label>Çeviri kaynağı
                <input name="translationSource" defaultValue={detail.translationSource ?? ''} />
              </label>
              <label>Çeviri notu
                <input name="translationNote" defaultValue={detail.translationNote ?? ''} />
              </label>
              <label>Priority
                <input name="priority" type="number" min={0} max={100} defaultValue={detail.priority} />
              </label>
              <button type="submit">Kaydet</button>
            </form>
          ) : null}
          {canEdit ? <button type="button" onClick={() => void syncOne()}>Kaynaktan Güncelle</button> : null}
          {canApprove && (detail.turkishTranslationStatus === 'REVIEW_REQUIRED' || detail.turkishTranslationStatus === 'TRANSLATED') ? <button type="button" onClick={() => void translation('approve')}>Çeviriyi onayla</button> : null}
          {canApprove ? <button type="button" onClick={() => void translation('reject')}>Çeviriyi reddet</button> : null}
          {canEdit ? <button type="button" onClick={() => void translation('retranslate')}>Yeniden çevir</button> : null}
          {canEdit && (detail.status === 'draft' || detail.status === 'revision_requested') ? <button type="button" onClick={() => void move('submit')}>İncelemeye gönder</button> : null}
          {canApprove && !detail.verified ? <button type="button" onClick={() => void verify()}>Doğrula</button> : null}
          {canPublish && detail.verified && detail.status === 'approved' ? <button type="button" onClick={() => void publication(true)}>Yayınla</button> : null}
          {canPublish && detail.published ? <button type="button" onClick={() => void publication(false)}>Yayından kaldır</button> : null}
          <button type="button" onClick={() => setDetail(null)}>Kapat</button>
        </article>
      ) : null}
    </>
  );
}

async function load(
  page: number,
  query: string,
  filters: HadithFilters,
  setRows: (rows: HadithRow[]) => void,
  setTotal: (total: number) => void,
  setCard: (card: SyncCard) => void,
  setMessage: (message: string) => void,
): Promise<string> {
  try {
    const params = new URLSearchParams({ page: String(page), limit: '20' });
    if (query) {
      params.set('q', query);
    }
    if (filters.collection) {
      params.set('collection', filters.collection);
    }
    if (filters.themeId) {
      params.set('themeId', filters.themeId);
    }
    if (filters.grade) {
      params.set('grade', filters.grade);
    }
    if (filters.verified) {
      params.set('verified', filters.verified);
    }
    if (filters.published) {
      params.set('published', filters.published);
    }
    if (filters.translationStatus) {
      params.set('translationStatus', filters.translationStatus);
    }
    const [list, status] = await Promise.all([
      adminRequest<{ items: HadithRow[]; total: number }>(`/admin/quran/hadith?${params.toString()}`),
      adminRequest<SyncCard>('/admin/quran/hadith/status'),
    ]);
    setRows(list.items);
    setTotal(list.total);
    setCard(status);
    if (status.status !== 'QUEUED' && status.status !== 'RUNNING') {
      setMessage(list.items.length === 0 ? 'Hadis yok.' : '');
    }
    return status.status;
  } catch (error) {
    setMessage(error instanceof Error ? error.message : 'Liste alınamadı.');
    return 'IDLE';
  }
}

async function pullStatus(
  setCard: (card: SyncCard) => void,
  setMessage: (message: string) => void,
  setWatching: (watching: boolean) => void,
  page: number,
  query: string,
  filters: HadithFilters,
  setRows: (rows: HadithRow[]) => void,
  setTotal: (total: number) => void,
) {
  try {
    const status = await adminRequest<SyncCard>('/admin/quran/hadith/status');
    setCard(status);
    if (status.status === 'QUEUED' || status.status === 'RUNNING') {
      setMessage('Senkronizasyon çalışıyor');
      return;
    }
    setWatching(false);
    if (status.status === 'COMPLETED') {
      setMessage('Senkronizasyon tamamlandı.');
      await load(page, query, filters, setRows, setTotal, setCard, () => undefined);
      return;
    }
    setMessage(status.lastError || 'Eşitleme tamamlanamadı.');
  } catch (error) {
    setMessage(describeAdminError(error));
  }
}

function jobLabel(card: SyncCard | null): string {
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
    return 'Tamamlandı';
  }
  if (card.status === 'FAILED' || card.state === 'failed') {
    return 'Hatalı';
  }
  return 'Henüz çalışmadı';
}

function ErrorList({ summary, lastError }: { summary: ErrorSummary; lastError: string | null }) {
  const rows: Array<[string, number]> = [
    ['Geçersiz erişim belirteci', summary.invalid_access_token],
    ['Hız sınırı', summary.rate_limited],
    ['Kaynak hatası', summary.provider_error],
    ['Okuma hatası', summary.parse_error],
    ['Kayıt hatası', summary.database_error],
  ];
  return (
    <div>
      {rows.map(([label, value]) => <p key={label}>{label}: {value}</p>)}
      {lastError ? <p>{lastError}</p> : null}
    </div>
  );
}

function blank(value: string | null | undefined): string {
  return value && value.trim() ? value : '—';
}

function clip(value: string | null | undefined): string {
  const text = blank(value);
  return text.length > 80 ? `${text.slice(0, 80)}…` : text;
}

function sourceLabel(value: string | null | undefined): string {
  if (value === 'GOOGLE_TRANSLATION_FALLBACK') {
    return 'Google yedek (Arapça)';
  }
  if (value === 'GOOGLE_TRANSLATION') {
    return 'Google (İngilizce)';
  }
  return blank(value);
}

function stamp(value: string | null | undefined): string {
  return value ? new Date(value).toLocaleString('tr-TR') : '—';
}

function count(value: number | null | undefined): string {
  return value === null || value === undefined ? '—' : String(value);
}

function verse(surah: number | null, ayah: number | null): string {
  return surah && ayah ? `${surah}:${ayah}` : '—';
}
