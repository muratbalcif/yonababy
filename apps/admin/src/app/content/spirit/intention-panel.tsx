'use client';

import { FormEvent, useEffect, useState } from 'react';
import { EDITORIAL_STATUS_LABELS, type EditorialStatus } from '@yonababy/shared';
import { Modal } from '@/components/ui/modal';
import { adminRequest, describeAdminError, fetchAccess } from '@/features/content/content-api';

type IntentionRow = {
  id: string;
  title: string;
  status: string;
  purpose?: string;
  publishDate?: string | null;
};

type IntentionDetail = IntentionRow & {
  summary?: string | null;
  body?: string;
  priority?: number;
  weekStart?: number | null;
  weekEnd?: number | null;
  sources?: Array<{ title?: string | null; reference?: string | null }>;
};

const actions = [
  ['submit', 'İncelemeye gönder'],
  ['review', 'İncelemeye al'],
  ['revise', 'Geri gönder'],
  ['approve', 'Onayla'],
  ['publish', 'Yayınla'],
  ['archive', 'Arşivle'],
] as const;

export function IntentionPanel({ rows, onReload }: { rows: IntentionRow[]; onReload: () => Promise<void> }) {
  const items = rows.filter((row) => row.purpose === 'intention');
  const [canEdit, setCanEdit] = useState(false);
  const [open, setOpen] = useState(false);
  const [message, setMessage] = useState('');
  const [title, setTitle] = useState('');
  const [summary, setSummary] = useState('');
  const [body, setBody] = useState('');
  const [sourceTitle, setSourceTitle] = useState('');
  const [priority, setPriority] = useState('');
  const [weekStart, setWeekStart] = useState('');
  const [weekEnd, setWeekEnd] = useState('');
  const [publishDate, setPublishDate] = useState('');
  const [editing, setEditing] = useState<string | null>(null);

  useEffect(() => {
    void fetchAccess()
      .then((access) => setCanEdit(access.permissions.includes('content.edit')))
      .catch(() => setCanEdit(false));
  }, []);

  async function onCreate(event: FormEvent) {
    event.preventDefault();
    const weeks = weekBounds(weekStart, weekEnd);
    if (!weeks.ok) {
      setMessage(weeks.message);
      return;
    }
    if (priority.trim() !== '' && (!Number.isInteger(Number(priority)) || Number(priority) < 0 || Number(priority) > 100)) {
      setMessage('Öncelik 0 ile 100 arasında olmalı.');
      return;
    }
    setMessage('Kaydediliyor…');
    const payload = {
      type: 'editorial',
      purpose: 'intention',
      title: title.trim(),
      summary: summary.trim(),
      body: body.trim(),
      priority: priority ? Number(priority) : undefined,
      weekStart: weeks.start,
      weekEnd: weeks.end,
      publishDate: publishDate || null,
      sources: [{ title: sourceTitle.trim(), reference: sourceTitle.trim(), sourceType: 'other', url: '' }],
    };
    try {
      await adminRequest(editing ? `/admin/content/spirit/${editing}` : '/admin/content/spirit', {
        method: editing ? 'PATCH' : 'POST',
        body: JSON.stringify(payload),
      });
      setTitle('');
      setSummary('');
      setBody('');
      setSourceTitle('');
      setPriority('');
      setWeekStart('');
      setWeekEnd('');
      setPublishDate('');
      setEditing(null);
      setOpen(false);
      setMessage('Niyet taslağı kaydedildi.');
      await onReload();
    } catch (caught: unknown) {
      setMessage(describeAdminError(caught));
    }
  }

  function startCreate() {
    setEditing(null);
    setTitle('');
    setSummary('');
    setBody('');
    setSourceTitle('');
    setPriority('');
    setWeekStart('');
    setWeekEnd('');
    setPublishDate('');
    setMessage('');
    setOpen(true);
  }

  async function openEdit(id: string) {
    setMessage('Yükleniyor…');
    try {
      const row = await adminRequest<IntentionDetail>(`/admin/content/spirit/${id}`);
      setEditing(id);
      setTitle(row.title);
      setSummary(row.summary ?? '');
      setBody(row.body ?? '');
      setSourceTitle(row.sources?.[0]?.title || row.sources?.[0]?.reference || '');
      setPriority(row.priority ? String(row.priority) : '');
      setWeekStart(row.weekStart == null ? '' : String(row.weekStart));
      setWeekEnd(row.weekEnd == null ? '' : String(row.weekEnd));
      setPublishDate(row.publishDate ?? '');
      setMessage('');
      setOpen(true);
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
      setMessage('Durum güncellendi.');
      await onReload();
    } catch (caught: unknown) {
      setMessage(describeAdminError(caught));
    }
  }

  return (
    <section>
      <header className="page-head">
        <div>
          <h2>Bugünün niyeti</h2>
          <p className="lede">Yayımlanmış ve kaynaklı niyet mobil kartta görünür. Yayın günü doluysa yalnız o İstanbul gününde seçilir. Gün boşsa her güne adaydır. Yeni kayıt taslaktır.</p>
        </div>
        {canEdit ? <button type="button" className="primary" onClick={startCreate}>Yeni niyet</button> : null}
      </header>
      {message ? <p className="status">{message}</p> : null}
      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Başlık</th>
              <th>Gün</th>
              <th>Durum</th>
              <th>İşlem</th>
            </tr>
          </thead>
          <tbody>
            {items.length === 0 ? (
              <tr>
                <td colSpan={4}>Niyet kaydı yok.</td>
              </tr>
            ) : null}
            {items.map((row) => (
              <tr key={row.id}>
                <td>{row.title}</td>
                <td>{row.publishDate || 'Gün bağımsız'}</td>
                <td>{EDITORIAL_STATUS_LABELS[row.status as EditorialStatus] ?? row.status}</td>
                <td>
                  <div className="row-actions">
                    {canEdit ? <button type="button" onClick={() => void openEdit(row.id)}>Düzenle</button> : null}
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
      <Modal open={open} title={editing ? 'Niyeti düzenle' : 'Yeni niyet'} onClose={() => setOpen(false)}>
        <form className="stack" onSubmit={(event) => void onCreate(event)}>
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
            Kaynak
            <input value={sourceTitle} onChange={(event) => setSourceTitle(event.target.value)} required />
          </label>
          <label>
            Yayın günü
            <input type="date" value={publishDate} onChange={(event) => setPublishDate(event.target.value)} />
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
          <button type="submit">Taslak kaydet</button>
        </form>
      </Modal>
    </section>
  );
}

function weekBounds(start: string, end: string): { ok: true; start?: number; end?: number } | { ok: false; message: string } {
  if (start.trim() === '' && end.trim() === '') {
    return { ok: true };
  }
  if (start.trim() === '' || end.trim() === '') {
    return { ok: false, message: 'Hafta aralığı birlikte ve 0 ile 41 arasında yazılmalı.' };
  }
  const from = Number(start);
  const to = Number(end);
  if (!Number.isInteger(from) || !Number.isInteger(to) || from < 0 || to > 41 || from > to) {
    return { ok: false, message: 'Hafta aralığı birlikte ve 0 ile 41 arasında yazılmalı.' };
  }
  return { ok: true, start: from, end: to };
}
