'use client';

import { FormEvent, useEffect, useMemo, useState } from 'react';
import { EDITORIAL_STATUSES, EDITORIAL_STATUS_LABELS, SPIRIT_PURPOSES, SPIRIT_TYPES, type EditorialStatus, type SpiritPurpose, type SpiritType } from '@yonababy/shared';
import { adminRequest, describeAdminError, fetchAccess, readAdminToken } from '@/features/content/content-api';
import { IntentionPanel } from './intention-panel';
import { QuranVerseField, type QuranVerseChoice } from './quran-verse-field';

type SpiritVerse = {
  verseKey: string;
  chapterName: string | null;
  arabicText: string;
  translationText: string;
};

type SpiritRow = {
  id: string;
  type: string;
  status: string;
  title: string;
  version: number;
  purpose?: string;
  theme?: string;
  body?: string;
  summary?: string | null;
  arabicText?: string;
  surahName?: string;
  surahNumber?: number | null;
  ayahNumber?: number | null;
  quranVerse?: SpiritVerse | null;
};

type ThemeRow = { id: string; label: string; slug: string };

const typeLabels: Record<string, string> = {
  ayet: 'Ayet',
  hadis: 'Hadis',
  dua: 'Dua',
  editorial: 'Yazı',
  zikir: 'Zikir',
};

const purposeLabels: Record<string, string> = {
  intention: 'Niyet',
  prayer: 'Dua',
  verse: 'Ayet',
  reflection: 'Tefekkür',
  dhikr: 'Zikir',
  baby_note_prompt: 'Bebeğe not',
};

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
  const [query, setQuery] = useState('');
  const [typeFilter, setTypeFilter] = useState('all');
  const [statusFilter, setStatusFilter] = useState('all');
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
  const [quranVerse, setQuranVerse] = useState<QuranVerseChoice | null>(null);

  useEffect(() => {
    void load(setRows, setMessage);
    void adminRequest<{ items: ThemeRow[] }>('/admin/content/spirit/themes')
      .then((payload) => setThemes(payload.items))
      .catch(() => setThemes([]));
  }, []);

  const visible = useMemo(() => rows.filter((row) => {
    const haystack = `${row.title} ${row.theme ?? ''}`.toLocaleLowerCase('tr');
    const matchesQuery = query.trim() === '' || haystack.includes(query.trim().toLocaleLowerCase('tr'));
    const matchesType = typeFilter === 'all' || row.type === typeFilter;
    const matchesStatus = statusFilter === 'all' || row.status === statusFilter;
    return matchesQuery && matchesType && matchesStatus;
  }), [rows, query, typeFilter, statusFilter]);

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
          arabicText: quranVerse ? undefined : arabicText,
          mealSource: quranVerse ? undefined : mealSource,
          surahName: quranVerse ? undefined : surahName,
          surahNumber: quranVerse ? undefined : surahNumber ? Number(surahNumber) : undefined,
          ayahNumber: quranVerse ? undefined : ayahNumber ? Number(ayahNumber) : undefined,
          quranVerseId: quranVerse?.id,
          sources: sourceTitle.trim()
            ? [{ title: sourceTitle, reference: sourceTitle, sourceType: 'other', url: '' }]
            : [],
        }),
      });
      setTitle('');
      setBody('');
      await load(setRows, setMessage);
    } catch (caught: unknown) {
      setMessage(describeAdminError(caught));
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
      setMessage(describeAdminError(caught));
    }
  }

  return (
    <section>
      <h1>Manevi içerikler</h1>
      <p className="lede">Yayımlanmış, taslak ve arşiv kayıtları. Yeni kayıt taslaktır. Ayet meal kaynağı olmadan yayımlanmaz.</p>
      <IntentionPanel rows={rows} onReload={() => load(setRows, setMessage)} />
      <button type="button" onClick={() => void syncQuran(setMessage)}>Kur’an metnini güncelle</button>
      <div className="toolbar">
        <input aria-label="Ara" placeholder="Başlık" value={query} onChange={(event) => setQuery(event.target.value)} />
        <select aria-label="Tür" value={typeFilter} onChange={(event) => setTypeFilter(event.target.value)}>
          <option value="all">Tüm türler</option>
          {SPIRIT_TYPES.map((item) => <option key={item} value={item}>{typeLabels[item] ?? item}</option>)}
        </select>
        <select aria-label="Durum" value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)}>
          <option value="all">Tüm durumlar</option>
          {EDITORIAL_STATUSES.map((item) => <option key={item} value={item}>{EDITORIAL_STATUS_LABELS[item]}</option>)}
        </select>
      </div>
      <p className="status">{message}</p>
      {rows.length > 0 ? <p className="lede">{countOf(rows, 'dua')} dua · {countOf(rows, 'ayet')} ayet</p> : null}
      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Başlık</th>
              <th>Tür</th>
              <th>Rol</th>
              <th>Durum</th>
              <th>İşlem</th>
            </tr>
          </thead>
          <tbody>
            {visible.length === 0 && message !== 'Yükleniyor…' ? (
              <tr>
                <td colSpan={5}>{rows.length === 0 ? 'Kayıt yok.' : 'Bu süzgeçte kayıt yok.'}</td>
              </tr>
            ) : null}
            {visible.map((row) => (
              <tr key={row.id}>
                <td>
                  {row.title}
                  {row.theme ? <div className="cell-note">{row.theme}</div> : null}
                  {listPreview(row) ? <div className="cell-note">{listPreview(row)}</div> : null}
                  {row.type === 'ayet' && verseArabic(row) ? <div className="cell-arabic" dir="rtl" lang="ar">{verseArabic(row)}</div> : null}
                </td>
                <td>{typeLabels[row.type] ?? row.type}</td>
                <td>{row.purpose ? purposeLabels[row.purpose] ?? row.purpose : '—'}</td>
                <td>{EDITORIAL_STATUS_LABELS[row.status as EditorialStatus] ?? row.status} · s{row.version}</td>
                <td>
                  <div className="row-actions">
                    {actions.map(([action, label]) => (
                      <button key={action} type="button" onClick={() => void move(row.id, action)}>{label}</button>
                    ))}
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <details>
        <summary>Yeni taslak</summary>
        <form className="stack" onSubmit={onCreate}>
          <label>
            Tür
            <select value={type} onChange={(event) => setType(event.target.value as SpiritType)}>
              {SPIRIT_TYPES.map((item) => <option key={item} value={item}>{typeLabels[item] ?? item}</option>)}
            </select>
          </label>
          <label>
            Günlük rol
            <select value={purpose} onChange={(event) => setPurpose(event.target.value as '' | SpiritPurpose)}>
              <option value="">Türden türet</option>
              {SPIRIT_PURPOSES.map((item) => <option key={item} value={item}>{purposeLabels[item] ?? item}</option>)}
            </select>
          </label>
          <label>
            Kategori
            <select value={themeId} onChange={(event) => setThemeId(event.target.value)}>
              <option value="">Seçilmedi</option>
              {themes.map((theme) => <option key={theme.id} value={theme.id}>{theme.label}</option>)}
            </select>
            <span className="cell-note">Doğum öncesi manevi hazırlık kategorisi, Doğuma Hazırlık ekranında görünür.</span>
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
          {type === 'ayet' ? (
            <QuranVerseField
              selected={quranVerse}
              onSelect={(verse) => {
                setQuranVerse(verse);
                if (verse && body.trim() === '') {
                  setBody(verse.translationText);
                }
              }}
            />
          ) : null}
          <label>
            Arapça
            <textarea value={quranVerse?.arabicText ?? arabicText} onChange={(event) => setArabicText(event.target.value)} readOnly={quranVerse !== null} />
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
      </details>
    </section>
  );
}

function countOf(rows: SpiritRow[], type: string): number {
  return rows.filter((row) => row.type === type).length;
}

function verseArabic(row: SpiritRow): string {
  return (row.quranVerse?.arabicText || row.arabicText || '').trim();
}

function listPreview(row: SpiritRow): string {
  const body = (row.body || row.summary || '').replace(/\s+/g, ' ').trim();
  if (row.type !== 'ayet') {
    return clip(body, 180);
  }
  const verse = row.quranVerse;
  const ref = verse?.verseKey
    ? `${verse.chapterName ? `${verse.chapterName} ` : ''}${verse.verseKey}`
    : [row.surahName, row.surahNumber && row.ayahNumber ? `${row.surahNumber}/${row.ayahNumber}` : ''].filter(Boolean).join(' ');
  const text = (verse?.translationText || body).replace(/\s+/g, ' ').trim();
  return [ref, clip(text, 160)].filter(Boolean).join(' · ');
}

function clip(value: string, limit: number): string {
  if (value.length <= limit) {
    return value;
  }
  const window = value.slice(0, limit + 1);
  const space = window.lastIndexOf(' ');
  return `${(space > limit / 2 ? window.slice(0, space) : value.slice(0, limit)).trimEnd()}…`;
}

async function syncQuran(setMessage: (message: string) => void) {
  setMessage('Kur’an metni eşitleniyor…');
  try {
    const stats = await adminRequest<{ chaptersProcessed: number; versesProcessed: number; created: number; updated: number; failed: number }>('/admin/quran/sync', { method: 'POST' });
    setMessage(`Eşitlendi. Sure ${stats.chaptersProcessed}, ayet ${stats.versesProcessed}, yeni ${stats.created}, güncellenen ${stats.updated}, hatalı ${stats.failed}.`);
  } catch (caught: unknown) {
    setMessage(describeAdminError(caught));
  }
}

async function load(setRows: (rows: SpiritRow[]) => void, setMessage: (message: string) => void) {
  if (!readAdminToken()) {
    setRows([]);
    setMessage('Önce yönetim girişi yapın.');
    return;
  }
  try {
    const access = await fetchAccess();
    if (!access.permissions.includes('content.view')) {
      throw new Error('İçerik yetkisi yok.');
    }
    const payload = await adminRequest<{ items?: SpiritRow[] }>('/admin/content/spirit');
    const items = payload.items ?? [];
    setRows(items);
    setMessage(items.length === 0 ? 'Kayıt yok.' : `${items.length} kayıt.`);
  } catch (caught: unknown) {
    setRows([]);
    setMessage(describeAdminError(caught));
  }
}
