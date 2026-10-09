'use client';

import { FormEvent, useEffect, useState } from 'react';
import { DAILY_CATEGORIES, DAILY_CATEGORY_LABELS, EDITORIAL_STATUS_LABELS, type DailyCategory, type EditorialStatus } from '@yonababy/shared';
import { Modal } from '@/components/ui/modal';
import { adminRequest, fetchAccess, readAdminToken } from '@/features/content/content-api';

type DailyRow = {
  id: string;
  category: string;
  status: string;
  publishDate: string;
  title: string;
  body: string;
  priority: number;
  weekStart: number | null;
  weekEnd: number | null;
  dayStart: number | null;
  dayEnd: number | null;
  sourceCount: number;
};

export default function DailyContentPage() {
  const [rows, setRows] = useState<DailyRow[]>([]);
  const [message, setMessage] = useState('Yükleniyor…');
  const [canEdit, setCanEdit] = useState(true);
  const [open, setOpen] = useState(false);
  const [detail, setDetail] = useState<DailyRow | null>(null);
  const [title, setTitle] = useState('');
  const [body, setBody] = useState('');
  const [summary, setSummary] = useState('');
  const [category, setCategory] = useState<DailyCategory>('message');
  const [publishDate, setPublishDate] = useState('');
  const [priority, setPriority] = useState('0');
  const [sourceTitle, setSourceTitle] = useState('');

  useEffect(() => {
    void load(setRows, setMessage, setCanEdit);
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
      setSourceTitle('');
      setOpen(false);
      await load(setRows, setMessage, setCanEdit);
    } catch (caught: unknown) {
      setMessage(caught instanceof Error ? caught.message : 'Kayıt tamamlanamadı.');
    }
  }

  return (
    <section>
      <header className="page-head">
        <div>
          <h1>Günlük içerik</h1>
          <p className="lede">Yeni kayıt taslak olarak açılır. Sağlık ve manevi metin kaynaksız yayımlanmaz.</p>
        </div>
        {canEdit ? (
          <button type="button" className="primary" onClick={() => setOpen(true)}>Yeni günlük içerik</button>
        ) : null}
      </header>
      {message ? <p className="status">{message}</p> : null}
      <h2>Günlük içerik listesi</h2>
      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Yayın tarihi</th>
              <th>Kategori</th>
              <th>Başlık</th>
              <th>Durum</th>
              <th>Öncelik</th>
              <th>İşlem</th>
            </tr>
          </thead>
          <tbody>
            {rows.length === 0 ? (
              <tr>
                <td colSpan={6}>Kayıt yok.</td>
              </tr>
            ) : null}
            {rows.map((row) => (
              <tr key={row.id} className="is-clickable" onClick={() => setDetail(row)}>
                <td>{row.publishDate}</td>
                <td>{DAILY_CATEGORY_LABELS[row.category as DailyCategory] ?? row.category}</td>
                <td>{row.title}</td>
                <td>{statusLabel(row.status)}</td>
                <td>{row.priority}</td>
                <td onClick={(event) => event.stopPropagation()}>
                  <div className="row-actions">
                    <button type="button" onClick={() => void act(row.id, 'publish', setRows, setMessage, setCanEdit)}>Yayınla</button>
                    <button type="button" onClick={() => void act(row.id, 'archive', setRows, setMessage, setCanEdit)}>Pasife al</button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <Modal open={open} title="Yeni günlük içerik" onClose={() => setOpen(false)}>
        <form className="stack" onSubmit={(event) => void onCreate(event)}>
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
      </Modal>
      <Modal open={detail !== null} title={detail?.title ?? 'Günlük içerik'} onClose={() => setDetail(null)}>
        {detail ? <DailyDetail row={detail} onClose={() => setDetail(null)} /> : null}
      </Modal>
    </section>
  );
}

function DailyDetail({ row, onClose }: { row: DailyRow; onClose: () => void }) {
  const week = span(row.weekStart, row.weekEnd, 'hafta');
  const day = span(row.dayStart, row.dayEnd, 'gün');
  return (
    <div className="stack">
      <dl className="facts">
        <dt>Yayın tarihi</dt>
        <dd>{row.publishDate}</dd>
        <dt>Kategori</dt>
        <dd>{DAILY_CATEGORY_LABELS[row.category as DailyCategory] ?? row.category}</dd>
        <dt>Durum</dt>
        <dd>{statusLabel(row.status)}</dd>
        <dt>Öncelik</dt>
        <dd>{row.priority}</dd>
        {week ? (<><dt>Hafta</dt><dd>{week}</dd></>) : null}
        {day ? (<><dt>Gün</dt><dd>{day}</dd></>) : null}
        <dt>Kaynak</dt>
        <dd>{row.sourceCount > 0 ? String(row.sourceCount) : 'Yok'}</dd>
      </dl>
      <p className="modal-scroll">{row.body}</p>
      <button type="button" onClick={onClose}>Kapat</button>
    </div>
  );
}

function span(start: number | null, end: number | null, unit: string): string | null {
  if (start === null || end === null) {
    return null;
  }
  return start === end ? `${start}. ${unit}` : `${start}–${end}. ${unit}`;
}

function statusLabel(status: string): string {
  if ((Object.keys(EDITORIAL_STATUS_LABELS) as EditorialStatus[]).includes(status as EditorialStatus)) {
    return EDITORIAL_STATUS_LABELS[status as EditorialStatus];
  }
  return status;
}

async function load(
  setRows: (rows: DailyRow[]) => void,
  setMessage: (message: string) => void,
  setCanEdit: (value: boolean) => void,
) {
  if (!readAdminToken()) {
    setCanEdit(false);
    setMessage('Önce yönetim girişi yapın.');
    return;
  }
  try {
    const access = await fetchAccess();
    setCanEdit(access.permissions.includes('content.edit'));
    if (!access.permissions.includes('content.view')) {
      throw new Error('İçerik yetkisi yok. Sahte inceleyen kimliği açılmaz.');
    }
    const result = await adminRequest<{ items: DailyRow[] }>('/admin/content/daily');
    setRows(result.items);
    setMessage(result.items.length === 0 ? 'Kayıt yok.' : `${result.items.length} kayıt`);
  } catch (caught: unknown) {
    setMessage(caught instanceof Error ? caught.message : 'Liste alınamadı.');
  }
}

async function act(
  id: string,
  action: 'publish' | 'archive',
  setRows: (rows: DailyRow[]) => void,
  setMessage: (message: string) => void,
  setCanEdit: (value: boolean) => void,
) {
  try {
    await adminRequest(`/admin/content/daily/${id}/${action}`, { method: 'POST' });
    await load(setRows, setMessage, setCanEdit);
  } catch (caught: unknown) {
    setMessage(caught instanceof Error ? caught.message : 'İşlem tamamlanamadı.');
  }
}
