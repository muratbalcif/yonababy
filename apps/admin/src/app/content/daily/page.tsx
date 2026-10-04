'use client';

import { FormEvent, useEffect, useState } from 'react';
import { DAILY_CATEGORIES, DAILY_CATEGORY_LABELS, type DailyCategory } from '@yonababy/shared';
import { adminRequest, fetchAccess, readAdminToken } from '@/features/content/content-api';

type DailyRow = {
  id: string;
  category: string;
  status: string;
  publishDate: string;
  title: string;
  priority: number;
};

export default function DailyContentPage() {
  const [rows, setRows] = useState<DailyRow[]>([]);
  const [message, setMessage] = useState('Yükleniyor…');
  const [title, setTitle] = useState('');
  const [body, setBody] = useState('');
  const [summary, setSummary] = useState('');
  const [category, setCategory] = useState<DailyCategory>('message');
  const [publishDate, setPublishDate] = useState('');
  const [priority, setPriority] = useState('0');
  const [sourceTitle, setSourceTitle] = useState('');

  useEffect(() => {
    void load(setRows, setMessage);
  }, []);

  async function onCreate(event: FormEvent) {
    event.preventDefault();
    setMessage('Kaydediliyor…');
    try {
      await adminRequest('/admin/content/daily', {
        method: 'POST',
        body: JSON.stringify({
          title,
          body,
          summary,
          category,
          publishDate,
          priority: Number(priority),
          sources: sourceTitle.trim()
            ? [{ title: sourceTitle, reference: sourceTitle, sourceType: 'other' }]
            : [],
        }),
      });
      setTitle('');
      setBody('');
      setSummary('');
      await load(setRows, setMessage);
    } catch (caught: unknown) {
      setMessage(caught instanceof Error ? caught.message : 'Kayıt tamamlanamadı.');
    }
  }

  return (
    <section>
      <h1>Günlük içerik</h1>
      <p className="status">{message}</p>
      <form className="stack" onSubmit={onCreate}>
        <label>
          Başlık
          <input value={title} onChange={(event) => setTitle(event.target.value)} required />
        </label>
        <label>
          Kısa açıklama
          <input value={summary} onChange={(event) => setSummary(event.target.value)} />
        </label>
        <label>
          Metin
          <textarea value={body} onChange={(event) => setBody(event.target.value)} required />
        </label>
        <label>
          Kategori
          <select value={category} onChange={(event) => setCategory(event.target.value as DailyCategory)}>
            {DAILY_CATEGORIES.map((item) => (
              <option key={item} value={item}>{DAILY_CATEGORY_LABELS[item]}</option>
            ))}
          </select>
        </label>
        <label>
          Yayın tarihi
          <input value={publishDate} onChange={(event) => setPublishDate(event.target.value)} placeholder="YYYY-AA-GG" required />
        </label>
        <label>
          Öncelik
          <input value={priority} onChange={(event) => setPriority(event.target.value)} inputMode="numeric" />
        </label>
        <label>
          Kaynak başlığı
          <input value={sourceTitle} onChange={(event) => setSourceTitle(event.target.value)} />
        </label>
        <button type="submit">Taslak kaydet</button>
      </form>
      <ul className="records">
        {rows.map((row) => (
          <li key={row.id}>
            {row.publishDate} · {DAILY_CATEGORY_LABELS[row.category as DailyCategory] ?? row.category} · {row.title} · {row.status} · öncelik {row.priority}
            <div className="row-actions">
              <button type="button" onClick={() => void act(row.id, 'publish', setRows, setMessage)}>Yayınla</button>
              <button type="button" onClick={() => void act(row.id, 'archive', setRows, setMessage)}>Pasife al</button>
            </div>
          </li>
        ))}
      </ul>
    </section>
  );
}

async function load(setRows: (rows: DailyRow[]) => void, setMessage: (message: string) => void) {
  if (!readAdminToken()) {
    setMessage('Önce yönetim girişi yapın.');
    return;
  }
  try {
    const access = await fetchAccess();
    if (!access.permissions.includes('content.view')) {
      throw new Error('İçerik yetkisi yok. Sahte inceleyen kimliği açılmaz.');
    }
    const result = await adminRequest<{ items: DailyRow[] }>('/admin/content/daily');
    setRows(result.items);
    setMessage(result.items.length === 0 ? 'Kayıt yok. Sağlık ve manevi metin kaynaksız yayımlanmaz.' : '');
  } catch (caught: unknown) {
    setMessage(caught instanceof Error ? caught.message : 'Liste alınamadı.');
  }
}

async function act(id: string, action: 'publish' | 'archive', setRows: (rows: DailyRow[]) => void, setMessage: (message: string) => void) {
  try {
    await adminRequest(`/admin/content/daily/${id}/${action}`, { method: 'POST' });
    await load(setRows, setMessage);
  } catch (caught: unknown) {
    setMessage(caught instanceof Error ? caught.message : 'İşlem tamamlanamadı.');
  }
}
