'use client';

import { useEffect, useState, type FormEvent } from 'react';
import { EmptyState } from '@/components/ui/empty-state';
import { Modal } from '@/components/ui/modal';
import { Skeleton } from '@/components/ui/skeleton';
import { StatusBadge } from '@/components/ui/status-badge';
import { useToast } from '@/components/ui/toast';
import { ErrorState } from '@/components/error-state';
import { adminRequest, describeAdminError } from '@/features/content/content-api';
import { noticeTypeLabels, noticeTypes } from '@/features/notifications/labels';
import { readyNotices } from '@/features/notifications/ready-notices';
import { relativeTime } from '@/features/notifications/time';

type Schedule = {
  id: string;
  time: string;
  type: string;
  title: string;
  body: string;
  enabled: boolean;
  priority: number;
  lastRunAt: string | null;
  lastRun?: { status: string; sent: number; failed: number; skipped: number; duplicate: number; skipReasons: { reason: string; message: string }[]; error: string | null } | null;
  sent: number;
  failed: number;
  skipped: number;
};

type Draft = {
  id?: string;
  time: string;
  type: string;
  title: string;
  body: string;
  priority: string;
  enabled: boolean;
};

const empty: Draft = { time: '09:00', type: 'DAILY_CONTENT', title: '', body: '', priority: '0', enabled: true };

export function SchedulePanel({ canManage, canSend }: { canManage: boolean; canSend: boolean }) {
  const toast = useToast();
  const [items, setItems] = useState<Schedule[]>([]);
  const [phase, setPhase] = useState<'loading' | 'ready' | 'error'>('loading');
  const [draft, setDraft] = useState<Draft | null>(null);
  const [pending, setPending] = useState(false);
  const [message, setMessage] = useState('');

  useEffect(() => {
    void load();
  }, []);

  async function load() {
    setPhase('loading');
    try {
      const body = await adminRequest<{ items: Schedule[] }>('/admin/notifications/schedules');
      setItems(body.items);
      setPhase('ready');
    } catch {
      setPhase('error');
    }
  }

  async function save(event: FormEvent) {
    event.preventDefault();
    if (!draft) {
      return;
    }
    setPending(true);
    setMessage('');
    const payload = {
      time: draft.time.slice(0, 5),
      type: draft.type,
      title: draft.title.trim(),
      body: draft.body.trim(),
      priority: Number(draft.priority),
      enabled: draft.enabled,
    };
    try {
      if (draft.id) {
        await adminRequest(`/admin/notifications/schedules/${draft.id}`, { method: 'PATCH', body: JSON.stringify(payload) });
      } else {
        await adminRequest('/admin/notifications/schedules', { method: 'POST', body: JSON.stringify(payload) });
      }
      setDraft(null);
      toast('success', 'Zamanlama kaydedildi');
      await load();
    } catch (error) {
      setMessage(describeAdminError(error));
    } finally {
      setPending(false);
    }
  }

  async function toggle(id: string) {
    try {
      await adminRequest(`/admin/notifications/schedules/${id}/toggle`, { method: 'PATCH' });
      await load();
    } catch (error) {
      toast('error', describeAdminError(error));
    }
  }

  async function remove(id: string) {
    try {
      await adminRequest(`/admin/notifications/schedules/${id}`, { method: 'DELETE' });
      toast('success', 'Zamanlama silindi');
      await load();
    } catch (error) {
      toast('error', describeAdminError(error));
    }
  }

  async function run(id: string) {
    try {
      const result = await adminRequest<{ sent: number; failed: number; skipped: number; duplicate: number }>(`/admin/notifications/schedules/${id}/run`, { method: 'POST' });
      toast('success', `Gönderilen ${result.sent}. Başarısız ${result.failed}. Atlanan ${result.skipped}.`);
      await load();
    } catch (error) {
      toast('error', describeAdminError(error));
    }
  }

  if (phase === 'loading') {
    return <Skeleton lines={6} />;
  }
  if (phase === 'error') {
    return <ErrorState message="Zamanlamalar yüklenemedi." onRetry={() => void load()} />;
  }

  return (
    <section className="panel">
      <header className="page-head">
        <div>
          <h1>Günlük bildirim programı</h1>
          <p className="lede">Saatler Europe/Istanbul olarak uygulanır. Aynı saat ve tür ikinci kez yazılmaz.</p>
        </div>
        {canManage ? <button type="button" className="primary" onClick={() => { setMessage(''); setDraft(empty); }}>Yeni zaman ekle</button> : null}
      </header>
      {items.length === 0 ? <EmptyState title="Zamanlama yok" body="Gün içinde bir saat ekleyin." /> : (
        <div className="data-table-wrap">
          <table className="data">
            <thead>
              <tr>
                <th scope="col">Saat</th>
                <th scope="col">Bildirim</th>
                <th scope="col">Durum</th>
                <th scope="col">Son çalışma</th>
                <th scope="col">İşlem</th>
              </tr>
            </thead>
            <tbody>
              {items.map((item) => (
                <tr key={item.id}>
                  <td>{item.time}</td>
                  <td>
                    <strong>{item.title}</strong>
                    <span className="cell-note">{noticeTypeLabels[item.type] ?? item.type}</span>
                    <span className="cell-note">Gönderilen {item.sent.toLocaleString('tr-TR')} · Başarısız {item.failed.toLocaleString('tr-TR')} · Atlanan {item.skipped.toLocaleString('tr-TR')}</span>
                  </td>
                  <td><StatusBadge active={item.enabled} activeLabel="AKTİF" inactiveLabel="PASİF" /></td>
                  <td>
                    {item.lastRunAt ? relativeTime(item.lastRunAt) : 'Henüz kayıt yok'}
                    {item.lastRun ? (
                      <>
                        <span className="cell-note">{item.lastRun.status === 'completed' ? 'Tamamlandı' : 'Hata'} · Gönderilen {item.lastRun.sent} · Başarısız {item.lastRun.failed} · Atlanan {item.lastRun.skipped} · Tekrar {item.lastRun.duplicate}</span>
                        {item.lastRun.skipReasons.length > 0 ? <details><summary>Atlanma nedenleri ({item.lastRun.skipReasons.length})</summary><ul>{item.lastRun.skipReasons.slice(0, 20).map((reason, index) => <li key={index}>{reason.reason}: {reason.message}</li>)}</ul></details> : null}
                        {item.lastRun.error ? <span className="cell-note">Çalışma hatası kaydedildi; sunucu loglarını kontrol edin.</span> : null}
                      </>
                    ) : null}
                  </td>
                  <td>
                    {canManage ? <button type="button" onClick={() => { setMessage(''); setDraft({ id: item.id, time: item.time, type: item.type, title: item.title, body: item.body, priority: String(item.priority), enabled: item.enabled }); }}>Düzenle</button> : null}
                    {canManage ? <button type="button" onClick={() => void toggle(item.id)}>{item.enabled ? 'Pasifleştir' : 'Aktifleştir'}</button> : null}
                    {canManage ? <button type="button" onClick={() => void remove(item.id)}>Sil</button> : null}
                    {canSend ? <button type="button" onClick={() => void run(item.id)}>Şimdi dene</button> : null}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      <h2>Hazır içerikler</h2>
      <p className="lede">Gönderimde kullanılan metinler. Programa eklemek formu açar; kayıt kendiliğinden gitmez. Haftalık metinde {'{week}'} hafta numarasıyla değişir.</p>
      <ul className="quiet-list">
        {readyNotices.map((item) => (
          <li key={`${item.type}:${item.title}`}>
            <strong>{item.title}</strong>
            <span className="cell-note">{noticeTypeLabels[item.type] ?? item.type} · {item.time}</span>
            <p>{item.body}</p>
            {canManage ? (
              <button
                type="button"
                onClick={() => {
                  setMessage('');
                  setDraft({ time: item.time, type: item.type, title: item.title, body: item.body, priority: item.priority, enabled: true });
                }}
              >
                Programa ekle
              </button>
            ) : null}
          </li>
        ))}
      </ul>
      <Modal open={draft !== null} title={draft?.id ? 'Zamanlamayı düzenle' : 'Yeni zaman'} onClose={() => setDraft(null)}>
        {draft ? (
          <form onSubmit={(event) => void save(event)}>
            <label className="field">Saat <input type="time" value={draft.time} required onChange={(event) => setDraft({ ...draft, time: event.target.value })} /></label>
            <label className="field">Tür
              <select value={draft.type} onChange={(event) => setDraft({ ...draft, type: event.target.value })}>
                {noticeTypes.map((type) => <option key={type} value={type}>{noticeTypeLabels[type]}</option>)}
              </select>
            </label>
            <label className="field">Başlık <input value={draft.title} maxLength={120} required onChange={(event) => setDraft({ ...draft, title: event.target.value })} /></label>
            <label className="field">Mesaj <textarea value={draft.body} maxLength={500} required onChange={(event) => setDraft({ ...draft, body: event.target.value })} /></label>
            <p className="lede">Haftalık gebelikte {'{week}'} hafta numarasıyla değişir. Saat Türkiye saatidir.</p>
            <label className="field">Öncelik <input inputMode="numeric" value={draft.priority} onChange={(event) => setDraft({ ...draft, priority: event.target.value })} /></label>
            <label className="field"><input type="checkbox" checked={draft.enabled} onChange={(event) => setDraft({ ...draft, enabled: event.target.checked })} /> Aktif</label>
            {message ? <p className="danger">{message}</p> : null}
            <p className="save-row">
              <button type="button" onClick={() => setDraft(null)}>Vazgeç</button>
              <button type="submit" className="primary" disabled={pending}>{pending ? 'Kaydediliyor…' : 'Kaydet'}</button>
            </p>
          </form>
        ) : null}
      </Modal>
    </section>
  );
}
