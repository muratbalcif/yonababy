'use client';

import { FormEvent, useEffect, useState } from 'react';
import { adminRequest, fetchAccess } from '@/features/content/content-api';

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
  syncedAt: string | null;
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
};

type SyncCard = {
  state: string;
  lastSuccessAt: string | null;
  lastAttemptAt: string | null;
  total: number;
  created: number | null;
  updated: number | null;
  unchanged: number | null;
  failed: number | null;
};

type Theme = { id: string; label: string };

const states: Record<string, string> = { idle: 'Henüz çalışmadı', ok: 'Başarılı', failed: 'Hatalı' };

export default function HadithPage() {
  const [rows, setRows] = useState<HadithRow[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [query, setQuery] = useState('');
  const [card, setCard] = useState<SyncCard | null>(null);
  const [detail, setDetail] = useState<HadithDetail | null>(null);
  const [themes, setThemes] = useState<Theme[]>([]);
  const [message, setMessage] = useState('Yükleniyor…');
  const [canEdit, setCanEdit] = useState(false);
  const [canPublish, setCanPublish] = useState(false);

  useEffect(() => {
    void fetchAccess().then((access) => {
      setCanEdit(access.permissions.includes('content.edit'));
      setCanPublish(access.permissions.includes('content.publish'));
    }).catch(() => undefined);
    void adminRequest<{ items: Theme[] }>('/admin/content/spirit/themes')
      .then((payload) => setThemes(payload.items))
      .catch(() => undefined);
  }, []);

  useEffect(() => {
    void load(page, query, setRows, setTotal, setCard, setMessage);
  }, [page, query]);

  async function open(id: string) {
    const row = await adminRequest<HadithDetail>(`/admin/quran/hadith/${id}`);
    setDetail(row);
  }

  async function syncAll() {
    setMessage('Eşitleniyor…');
    try {
      await adminRequest('/admin/quran/hadith/sync', { method: 'POST' });
      setMessage('Eşitleme bitti.');
      await load(page, query, setRows, setTotal, setCard, setMessage);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : 'Eşitleme tamamlanamadı.');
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
      }),
    });
    await open(detail.id);
    setMessage('Tema ve hafta kaydedildi.');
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
        <p>Durum: {states[card?.state ?? 'idle'] ?? card?.state}</p>
        <p>Son başarılı sync: {stamp(card?.lastSuccessAt)}</p>
        <p>Son deneme: {stamp(card?.lastAttemptAt)}</p>
        <p>Toplam hadis: {card?.total ?? '—'}</p>
        <p>Yeni: {count(card?.created)} · Güncellenen: {count(card?.updated)} · Değişmeyen: {count(card?.unchanged)} · Hatalı: {count(card?.failed)}</p>
        {canEdit ? <button type="button" onClick={() => void syncAll()}>Şimdi Senkronize Et</button> : null}
      </section>
      <form className="stack" onSubmit={(event) => { event.preventDefault(); setPage(1); setQuery(String(new FormData(event.currentTarget).get('q') ?? '')); }}>
        <input name="q" defaultValue={query} placeholder="Metin, numara, koleksiyon veya kaynak kimliği" />
        <button type="submit">Ara</button>
      </form>
      <div className="data-table-wrap">
        <table className="data">
          <thead>
            <tr>
              <th>Tür</th><th>Hadis</th><th>Kaynak</th><th>Koleksiyon</th><th>Kitap</th><th>Hadis No</th><th>İlgili Ayet</th><th>Tema</th><th>Gebelik Haftası</th><th>Yayın Durumu</th><th>Son Sync</th>
            </tr>
          </thead>
          <tbody>
            {rows.map((row) => (
              <tr key={row.id} className="is-clickable" onClick={() => void open(row.id)}>
                <td>Hadis</td>
                <td>{row.title}</td>
                <td>{blank(row.source)}</td>
                <td>{blank(row.collection)}</td>
                <td>{blank(row.book)}</td>
                <td>{blank(row.hadithNumber)}</td>
                <td>{verse(row.surahNumber, row.ayahNumber)}</td>
                <td>{blank(row.theme)}</td>
                <td>{row.pregnancyWeek ?? '—'}</td>
                <td>{row.status}</td>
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
            <p>{blank(row.collection)} · {verse(row.surahNumber, row.ayahNumber)} · {row.status}</p>
          </li>
        ))}
      </ul>
      <p>{total} kayıt · sayfa {page}</p>
      <button type="button" disabled={page < 2} onClick={() => setPage((current) => current - 1)}>Önceki</button>
      <button type="button" disabled={page * 20 >= total} onClick={() => setPage((current) => current + 1)}>Sonraki</button>
      {detail ? (
        <article className="stack">
          <h2>{detail.title}</h2>
          <p>Arapça metin</p>
          <p>{blank(detail.arabicText)}</p>
          <p>Türkçe metin</p>
          <p>{blank(detail.turkishText)}</p>
          {detail.textLanguage && detail.textLanguage !== 'tr' ? <p>Kaynak metni ({detail.textLanguage}): {detail.body}</p> : null}
          <p>Kaynak: {blank(detail.source)}</p>
          <p>Koleksiyon: {blank(detail.collection)}</p>
          <p>Kitap: {blank(detail.book)}</p>
          <p>Bölüm: {blank(detail.chapterTitle ?? detail.chapter)}</p>
          <p>Hadis no: {blank(detail.hadithNumber)}</p>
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
              <label>Priority
                <input name="priority" type="number" min={0} max={100} defaultValue={detail.priority} />
              </label>
              <button type="submit">Kaydet</button>
            </form>
          ) : null}
          {canEdit ? <button type="button" onClick={() => void syncOne()}>Kaynaktan Güncelle</button> : null}
          {canEdit && (detail.status === 'draft' || detail.status === 'revision_requested') ? <button type="button" onClick={() => void move('submit')}>İncelemeye gönder</button> : null}
          {canPublish && detail.status === 'approved' ? <button type="button" onClick={() => void move('publish')}>Yayınla</button> : null}
          <button type="button" onClick={() => setDetail(null)}>Kapat</button>
        </article>
      ) : null}
    </>
  );
}

async function load(
  page: number,
  query: string,
  setRows: (rows: HadithRow[]) => void,
  setTotal: (total: number) => void,
  setCard: (card: SyncCard) => void,
  setMessage: (message: string) => void,
) {
  try {
    const params = new URLSearchParams({ page: String(page), limit: '20' });
    if (query) {
      params.set('q', query);
    }
    const [list, status] = await Promise.all([
      adminRequest<{ items: HadithRow[]; total: number }>(`/admin/quran/hadith?${params.toString()}`),
      adminRequest<SyncCard>('/admin/quran/hadith/status'),
    ]);
    setRows(list.items);
    setTotal(list.total);
    setCard(status);
    setMessage(list.items.length === 0 ? 'Hadis yok.' : '');
  } catch (error) {
    setMessage(error instanceof Error ? error.message : 'Liste alınamadı.');
  }
}

function blank(value: string | null | undefined): string {
  return value && value.trim() ? value : '—';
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
