'use client';

import { FormEvent, useEffect, useState } from 'react';
import { EDITORIAL_STATUSES, EDITORIAL_STATUS_LABELS, type EditorialStatus } from '@yonababy/shared';
import { Modal } from '@/components/ui/modal';
import { adminRequest, fetchAccess, readAdminToken } from '@/features/content/content-api';

type IntentionRow = {
  id: string;
  title: string;
  text: string;
  publishDate: string | null;
  status: string;
  priority: number;
  source: string | null;
};

const emptyForm = {
  title: '',
  text: '',
  publishDate: '',
  priority: '0',
  source: '',
};

export default function IntentionsPage() {
  const [rows, setRows] = useState<IntentionRow[]>([]);
  const [message, setMessage] = useState('Yükleniyor…');
  const [query, setQuery] = useState('');
  const [status, setStatus] = useState('');
  const [date, setDate] = useState('');
  const [undated, setUndated] = useState(false);
  const [canEdit, setCanEdit] = useState(false);
  const [canPublish, setCanPublish] = useState(false);
  const [canArchive, setCanArchive] = useState(false);
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState<string | null>(null);
  const [form, setForm] = useState(emptyForm);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    void load(setRows, setMessage, setCanEdit, setCanPublish, setCanArchive, '', '', false);
  }, []);

  async function search(event: FormEvent) {
    event.preventDefault();
    await load(setRows, setMessage, setCanEdit, setCanPublish, setCanArchive, status, date, undated, query);
  }

  function beginCreate() {
    setEditing(null);
    setForm(emptyForm);
    setOpen(true);
  }

  function beginEdit(row: IntentionRow) {
    setEditing(row.id);
    setForm({
      title: row.title,
      text: row.text,
      publishDate: row.publishDate ?? '',
      priority: String(row.priority),
      source: row.source ?? '',
    });
    setOpen(true);
  }

  async function syncCatalog() {
    if (!window.confirm('Eksik hazır niyetler yayımlanmış olarak eklenecek. Var olan metinler değişmeyecek.')) {
      return;
    }
    setBusy(true);
    setMessage('Aktarılıyor…');
    try {
      const report = await adminRequest<{ added: number; skipped: number; total: number }>('/admin/content/intentions/sync', { method: 'POST' });
      const note = `${report.added} niyet eklendi, ${report.skipped} kayıt atlandı.`;
      await load(setRows, setMessage, setCanEdit, setCanPublish, setCanArchive, status, date, undated, query, note);
    } catch (caught: unknown) {
      setMessage(caught instanceof Error ? caught.message : 'Aktarım tamamlanamadı.');
    } finally {
      setBusy(false);
    }
  }

  async function onSave(event: { preventDefault(): void }, publish: boolean) {
    event.preventDefault();
    if (!form.title.trim() || !form.text.trim()) {
      setMessage('Başlık ve metin zorunlu.');
      return;
    }
    if (form.publishDate && !/^\d{4}-\d{2}-\d{2}$/.test(form.publishDate)) {
      setMessage('Yayın tarihi YYYY-AA-GG olmalı.');
      return;
    }
    setBusy(true);
    setMessage('Kaydediliyor…');
    try {
      const body = JSON.stringify({
        title: form.title.trim(),
        text: form.text.trim(),
        publishDate: form.publishDate || null,
        priority: Number(form.priority) || 0,
        source: form.source.trim() || null,
      });
      const saved = await adminRequest<IntentionRow>(editing ? `/admin/content/intentions/${editing}` : '/admin/content/intentions', {
        method: editing ? 'PATCH' : 'POST',
        body,
      });
      if (publish) {
        await adminRequest(`/admin/content/intentions/${saved.id}/publish`, { method: 'POST' });
      }
      setOpen(false);
      setMessage(publish ? 'Niyet yayımlandı.' : 'Taslak kaydedildi.');
      await load(setRows, setMessage, setCanEdit, setCanPublish, setCanArchive, status, date, undated, query, publish ? 'Niyet yayımlandı.' : 'Taslak kaydedildi.');
    } catch (caught: unknown) {
      setMessage(caught instanceof Error ? caught.message : 'Kayıt tamamlanamadı.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <section>
      <header className="page-head">
        <div>
          <h1>Niyetler</h1>
          <p className="lede">Taslak mobil listede görünmez. Tarihi boş yayımlanmış niyet genel havuza girer. Tarihi dolu niyet yalnız o İstanbul gününde seçilir.</p>
        </div>
        <div className="toolbar">
          {canPublish ? <button type="button" disabled={busy} onClick={() => void syncCatalog()}>Hazır niyetleri aktar</button> : null}
          {canEdit ? <button type="button" className="primary" onClick={beginCreate}>Yeni niyet</button> : null}
        </div>
      </header>
      <form className="toolbar" onSubmit={(event) => void search(event)}>
        <input aria-label="Ara" placeholder="Başlık veya metin" value={query} onChange={(event) => setQuery(event.target.value)} />
        <select aria-label="Yayın durumu" value={status} onChange={(event) => setStatus(event.target.value)}>
          <option value="">Tüm durumlar</option>
          {EDITORIAL_STATUSES.map((item) => <option key={item} value={item}>{EDITORIAL_STATUS_LABELS[item]}</option>)}
        </select>
        <input aria-label="Yayın tarihi" type="date" value={date} disabled={undated} onChange={(event) => setDate(event.target.value)} />
        <label>
          <input type="checkbox" checked={undated} onChange={(event) => setUndated(event.target.checked)} /> Tarihsiz
        </label>
        <button type="submit">Süz</button>
      </form>
      <p className="status" role="status">{message}</p>
      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Yayın tarihi</th>
              <th>Başlık</th>
              <th>Durum</th>
              <th>Öncelik</th>
              <th>İşlem</th>
            </tr>
          </thead>
          <tbody>
            {rows.length === 0 ? (
              <tr>
                <td colSpan={5}>{message === 'Yükleniyor…' ? 'Yükleniyor…' : 'Kayıt yok.'}</td>
              </tr>
            ) : null}
            {rows.map((row) => (
              <tr key={row.id}>
                <td>{row.publishDate ?? 'Tarihsiz havuz'}</td>
                <td>
                  {row.title}
                  <div className="cell-note">{row.text}</div>
                </td>
                <td>{statusLabel(row.status)}</td>
                <td>{row.priority}</td>
                <td>
                  <div className="row-actions">
                    {canEdit && row.status !== 'archived' ? <button type="button" onClick={() => beginEdit(row)}>Düzenle</button> : null}
                    {canPublish && row.status !== 'published' && row.status !== 'archived' ? (
                      <button type="button" onClick={() => void run(row.id, 'publish', setRows, setMessage, setCanEdit, setCanPublish, setCanArchive, status, date, undated, query)}>Yayınla</button>
                    ) : null}
                    {canArchive && row.status !== 'archived' ? (
                      <button type="button" onClick={() => void run(row.id, 'archive', setRows, setMessage, setCanEdit, setCanPublish, setCanArchive, status, date, undated, query)}>Yayından kaldır</button>
                    ) : null}
                    {canEdit && row.status === 'draft' ? (
                      <button type="button" onClick={() => void run(row.id, 'delete', setRows, setMessage, setCanEdit, setCanPublish, setCanArchive, status, date, undated, query)}>Sil</button>
                    ) : null}
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <Modal open={open} title={editing ? 'Niyeti düzenle' : 'Yeni niyet'} onClose={() => setOpen(false)}>
        <form className="stack" onSubmit={(event) => void onSave(event, false)}>
          <label>Başlık<input value={form.title} required onChange={(event) => setForm({ ...form, title: event.target.value })} /></label>
          <label>Metin<textarea value={form.text} required rows={5} onChange={(event) => setForm({ ...form, text: event.target.value })} /></label>
          <label>Yayın tarihi<input type="date" value={form.publishDate} onChange={(event) => setForm({ ...form, publishDate: event.target.value })} /></label>
          <p className="lede">Tarihi boş bırakırsan yayımlanmış niyet genel havuza girer.</p>
          <label>Öncelik<input type="number" min={0} max={100} value={form.priority} onChange={(event) => setForm({ ...form, priority: event.target.value })} /></label>
          <label>Kaynak<input value={form.source} onChange={(event) => setForm({ ...form, source: event.target.value })} /></label>
          <div className="row-actions">
            <button type="submit" className="primary" disabled={busy}>Taslak kaydet</button>
            {canPublish ? <button type="button" disabled={busy} onClick={(event) => void onSave(event, true)}>Yayımla</button> : null}
            {form.publishDate ? <button type="button" onClick={() => setForm({ ...form, publishDate: '' })}>Tarihi temizle</button> : null}
          </div>
        </form>
      </Modal>
    </section>
  );
}

function statusLabel(status: string): string {
  if ((Object.keys(EDITORIAL_STATUS_LABELS) as EditorialStatus[]).includes(status as EditorialStatus)) {
    return EDITORIAL_STATUS_LABELS[status as EditorialStatus];
  }
  return status;
}

async function load(
  setRows: (rows: IntentionRow[]) => void,
  setMessage: (message: string) => void,
  setCanEdit: (value: boolean) => void,
  setCanPublish: (value: boolean) => void,
  setCanArchive: (value: boolean) => void,
  status: string,
  date: string,
  undated: boolean,
  query = '',
  success = '',
) {
  if (!readAdminToken()) {
    setMessage('Önce yönetim girişi yapın.');
    return;
  }
  try {
    const access = await fetchAccess();
    setCanEdit(access.permissions.includes('content.edit'));
    setCanPublish(access.permissions.includes('content.publish'));
    setCanArchive(access.permissions.includes('content.archive'));
    if (!access.permissions.includes('content.view')) {
      setRows([]);
      setMessage('İçerik yetkisi yok.');
      return;
    }
    const params = new URLSearchParams();
    if (status) params.set('status', status);
    if (undated) params.set('date', 'none');
    else if (date) params.set('date', date);
    if (query.trim()) params.set('q', query.trim());
    const queryText = params.toString();
    const suffix = queryText ? `?${queryText}` : '';
    const result = await adminRequest<{ items: IntentionRow[] }>(`/admin/content/intentions${suffix}`);
    setRows(result.items);
    setMessage(success || (result.items.length === 0 ? 'Kayıt yok.' : `${result.items.length} niyet`));
  } catch (caught: unknown) {
    setRows([]);
    setMessage(caught instanceof Error ? caught.message : 'Liste alınamadı.');
  }
}

async function run(
  id: string,
  action: 'publish' | 'archive' | 'delete',
  setRows: (rows: IntentionRow[]) => void,
  setMessage: (message: string) => void,
  setCanEdit: (value: boolean) => void,
  setCanPublish: (value: boolean) => void,
  setCanArchive: (value: boolean) => void,
  status: string,
  date: string,
  undated: boolean,
  query: string,
) {
  try {
    if (action === 'delete') {
      await adminRequest(`/admin/content/intentions/${id}`, { method: 'DELETE' });
    } else {
      await adminRequest(`/admin/content/intentions/${id}/${action}`, { method: 'POST' });
    }
    const note = action === 'publish' ? 'Niyet yayımlandı.' : action === 'archive' ? 'Niyet yayından kaldırıldı.' : 'Taslak silindi.';
    await load(setRows, setMessage, setCanEdit, setCanPublish, setCanArchive, status, date, undated, query, note);
  } catch (caught: unknown) {
    setMessage(caught instanceof Error ? caught.message : 'İşlem tamamlanamadı.');
  }
}
