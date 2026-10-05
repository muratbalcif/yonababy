'use client';

import { FormEvent, useEffect, useState } from 'react';
import { SPIRIT_PURPOSES, SPIRIT_TYPES, type SpiritPurpose, type SpiritType } from '@yonababy/shared';
import { adminRequest } from '@/features/content/content-api';

type SpiritRow = { id: string; type: string; status: string; title: string; version: number; purpose?: string };
type ThemeRow = { id: string; label: string; slug: string };

const actions = [
  ['submit', 'İncelemeye gönder'],
  ['review', 'İncelemeye al'],
  ['revise', 'Geri gönder'],
  ['approve', 'Onayla'],
  ['publish', 'Yayınla'],
  ['archive', 'Arşivle'],
] as const;

export default function SpiritAdminPage() {
  const [rows, setRows] = useState<SpiritRow[]>([]);
  const [message, setMessage] = useState('Yükleniyor…');
  const [type, setType] = useState<SpiritType>('dua');
  const [purpose, setPurpose] = useState<'' | SpiritPurpose>('');
  const [themes, setThemes] = useState<ThemeRow[]>([]);
  const [themeId, setThemeId] = useState('');
  const [title, setTitle] = useState('');
  const [summary, setSummary] = useState('');
  const [body, setBody] = useState('');
  const [priority, setPriority] = useState('');
  const [weekStart, setWeekStart] = useState('');
  const [weekEnd, setWeekEnd] = useState('');
  const [arabicText, setArabicText] = useState('');
  const [mealSource, setMealSource] = useState('');
  const [surahName, setSurahName] = useState('');
  const [surahNumber, setSurahNumber] = useState('');
  const [ayahNumber, setAyahNumber] = useState('');
  const [sourceTitle, setSourceTitle] = useState('');

  useEffect(() => {
    void load(setRows, setMessage);
    void adminRequest<{ items: ThemeRow[] }>('/admin/content/spirit/themes')
      .then((payload) => setThemes(payload.items))
      .catch(() => setThemes([]));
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
          summary,
          body,
          purpose: purpose || undefined,
          themeId: themeId || undefined,
          priority: priority ? Number(priority) : undefined,
          weekStart: weekStart ? Number(weekStart) : undefined,
          weekEnd: weekEnd ? Number(weekEnd) : undefined,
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
      <p className="lede">Yeni kayıt taslaktır. Ayet meal kaynağı olmadan yayımlanmaz. Kategori bir sonuç vaadi değildir.</p>
      <p className="status">{message}</p>
      <form className="stack" onSubmit={onCreate}>
        <label>
          Tür
          <select value={type} onChange={(event) => setType(event.target.value as SpiritType)}>
            {SPIRIT_TYPES.map((item) => <option key={item} value={item}>{item}</option>)}
          </select>
        </label>
        <label>
          Günlük rol
          <select value={purpose} onChange={(event) => setPurpose(event.target.value as '' | SpiritPurpose)}>
            <option value="">Türden türet</option>
            {SPIRIT_PURPOSES.map((item) => <option key={item} value={item}>{item}</option>)}
          </select>
        </label>
        <label>
          Kategori
          <select value={themeId} onChange={(event) => setThemeId(event.target.value)}>
            <option value="">Seçilmedi</option>
            {themes.map((theme) => <option key={theme.id} value={theme.id}>{theme.label}</option>)}
          </select>
        </label>
        <label>
          Başlık
          <input value={title} onChange={(event) => setTitle(event.target.value)} required />
        </label>
        <label>
          Özet
          <input value={summary} onChange={(event) => setSummary(event.target.value)} />
        </label>
        <label>
          Metin
          <textarea value={body} onChange={(event) => setBody(event.target.value)} required />
        </label>
        <label>
          Arapça
          <textarea value={arabicText} onChange={(event) => setArabicText(event.target.value)} />
        </label>
        <label>
          Meal kaynağı
          <input value={mealSource} onChange={(event) => setMealSource(event.target.value)} />
        </label>
        <label>
          Sure adı
          <input value={surahName} onChange={(event) => setSurahName(event.target.value)} />
        </label>
        <label>
          Sure numarası
          <input value={surahNumber} onChange={(event) => setSurahNumber(event.target.value)} inputMode="numeric" />
        </label>
        <label>
          Ayet numarası
          <input value={ayahNumber} onChange={(event) => setAyahNumber(event.target.value)} inputMode="numeric" />
        </label>
        <label>
          Öncelik
          <input value={priority} onChange={(event) => setPriority(event.target.value)} inputMode="numeric" />
        </label>
        <label>
          Hafta başlangıcı
          <input value={weekStart} onChange={(event) => setWeekStart(event.target.value)} inputMode="numeric" />
        </label>
        <label>
          Hafta bitişi
          <input value={weekEnd} onChange={(event) => setWeekEnd(event.target.value)} inputMode="numeric" />
        </label>
        <label>
          Kaynak
          <input value={sourceTitle} onChange={(event) => setSourceTitle(event.target.value)} />
        </label>
        <button type="submit">Taslak kaydet</button>
      </form>
      <ul className="records">
        {rows.map((row) => (
          <li key={row.id}>
            {row.title} · {row.type} · {row.status} · s{row.version}
            <div className="row-actions">
              {actions.map(([action, label]) => (
                <button key={action} type="button" onClick={() => void move(row.id, action)}>{label}</button>
              ))}
            </div>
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
