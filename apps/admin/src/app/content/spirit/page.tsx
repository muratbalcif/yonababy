'use client';

import { FormEvent, useEffect, useState } from 'react';
import { SPIRIT_TYPES, type SpiritType } from '@yonababy/shared';
import { adminRequest } from '@/features/content/content-api';

type SpiritRow = { id: string; type: string; status: string; title: string; version: number };

const actions = ['submit', 'review', 'revise', 'approve', 'publish', 'archive'] as const;

export default function SpiritAdminPage() {
  const [rows, setRows] = useState<SpiritRow[]>([]);
  const [message, setMessage] = useState('Yükleniyor…');
  const [type, setType] = useState<SpiritType>('dua');
  const [title, setTitle] = useState('');
  const [body, setBody] = useState('');
  const [arabicText, setArabicText] = useState('');
  const [mealSource, setMealSource] = useState('');
  const [surahName, setSurahName] = useState('');
  const [surahNumber, setSurahNumber] = useState('');
  const [ayahNumber, setAyahNumber] = useState('');
  const [sourceTitle, setSourceTitle] = useState('');

  useEffect(() => {
    void load(setRows, setMessage);
  }, []);

  async function onCreate(event: FormEvent) {
    event.preventDefault();
    setMessage('Kaydediliyor…');
    try {
      await adminRequest('/admin/content/spirit', {
        method: 'POST',
        body: JSON.stringify({
          type,
          title,
          body,
          arabicText,
          mealSource,
          surahName,
          surahNumber: surahNumber ? Number(surahNumber) : undefined,
          ayahNumber: ayahNumber ? Number(ayahNumber) : undefined,
          sources: sourceTitle.trim()
            ? [{ title: sourceTitle, reference: sourceTitle, sourceType: 'other', url: '' }]
            : [],
        }),
      });
      setTitle('');
      setBody('');
      await load(setRows, setMessage);
    } catch (caught: unknown) {
      setMessage(caught instanceof Error ? caught.message : 'Kayıt tamamlanamadı.');
    }
  }

  async function move(id: string, action: string) {
    const note = action === 'revise' ? window.prompt('Geri gönderme notu') ?? '' : '';
    setMessage('Durum güncelleniyor…');
    try {
      await adminRequest(`/admin/content/spirit/${id}/transition`, {
        method: 'POST',
        body: JSON.stringify({ action, note }),
      });
      await load(setRows, setMessage);
    } catch (caught: unknown) {
      setMessage(caught instanceof Error ? caught.message : 'Durum değişmedi.');
    }
  }

  return (
    <section>
      <h1>Manevi yolculuk</h1>
      <p>Yeni kayıt taslaktır. Ayet meal kaynağı olmadan yayımlanmaz. Kategori bir sonuç vaadi değildir.</p>
      <p>{message}</p>
      <form onSubmit={onCreate} style={{ display: 'grid', gap: 12, maxWidth: 520 }}>
        <label style={{ display: 'grid', gap: 4 }}>
          Tür
          <select value={type} onChange={(event) => setType(event.target.value as SpiritType)}>
            {SPIRIT_TYPES.map((item) => <option key={item} value={item}>{item}</option>)}
          </select>
        </label>
        <label style={{ display: 'grid', gap: 4 }}>
          Başlık
          <input value={title} onChange={(event) => setTitle(event.target.value)} required />
        </label>
        <label style={{ display: 'grid', gap: 4 }}>
          Metin
          <textarea value={body} onChange={(event) => setBody(event.target.value)} required />
        </label>
        <label style={{ display: 'grid', gap: 4 }}>
          Arapça
          <textarea value={arabicText} onChange={(event) => setArabicText(event.target.value)} />
        </label>
        <label style={{ display: 'grid', gap: 4 }}>
          Meal kaynağı
          <input value={mealSource} onChange={(event) => setMealSource(event.target.value)} />
        </label>
        <label style={{ display: 'grid', gap: 4 }}>
          Sure adı
          <input value={surahName} onChange={(event) => setSurahName(event.target.value)} />
        </label>
        <label style={{ display: 'grid', gap: 4 }}>
          Sure numarası
          <input value={surahNumber} onChange={(event) => setSurahNumber(event.target.value)} inputMode="numeric" />
        </label>
        <label style={{ display: 'grid', gap: 4 }}>
          Ayet numarası
          <input value={ayahNumber} onChange={(event) => setAyahNumber(event.target.value)} inputMode="numeric" />
        </label>
        <label style={{ display: 'grid', gap: 4 }}>
          Kaynak
          <input value={sourceTitle} onChange={(event) => setSourceTitle(event.target.value)} />
        </label>
        <button type="submit">Taslak kaydet</button>
      </form>
      <ul>
        {rows.map((row) => (
          <li key={row.id}>
            {row.title} · {row.type} · {row.status} · s{row.version}
            {actions.map((action) => (
              <button key={action} type="button" onClick={() => void move(row.id, action)}>{action}</button>
            ))}
          </li>
        ))}
      </ul>
    </section>
  );
}

async function load(setRows: (rows: SpiritRow[]) => void, setMessage: (message: string) => void) {
  try {
    const payload = await adminRequest<{ items: SpiritRow[] }>('/admin/content/spirit');
    setRows(payload.items);
    setMessage(payload.items.length === 0 ? 'Taslak yok.' : `${payload.items.length} kayıt.`);
  } catch (caught: unknown) {
    setRows([]);
    setMessage(caught instanceof Error ? caught.message : 'Liste alınamadı.');
  }
}
