'use client';

import { useEffect, useState } from 'react';
import { EmptyState } from '@/components/ui/empty-state';
import { ErrorState } from '@/components/error-state';
import { Skeleton } from '@/components/ui/skeleton';
import { adminRequest } from '@/features/content/content-api';
import { noticeTypeLabels, noticeTypes, sourceLabels } from '@/features/notifications/labels';
import { relativeTime } from '@/features/notifications/time';

type HistoryRow = {
  id: string;
  createdAt: string;
  type: string;
  title: string;
  source: string;
  sent: number;
  retrying: number;
  failed: number;
  user: { displayName: string | null; email: string | null };
  createdBy: { displayName: string | null } | null;
};

type Page = { items: HistoryRow[]; page: number; hasNext: boolean };

export function HistoryPanel() {
  const [items, setItems] = useState<HistoryRow[]>([]);
  const [page, setPage] = useState(1);
  const [hasNext, setHasNext] = useState(false);
  const [type, setType] = useState('');
  const [source, setSource] = useState('');
  const [status, setStatus] = useState('');
  const [from, setFrom] = useState('');
  const [to, setTo] = useState('');
  const [phase, setPhase] = useState<'loading' | 'ready' | 'error'>('loading');

  useEffect(() => {
    void load(1);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  async function load(nextPage: number) {
    setPhase('loading');
    const params = new URLSearchParams({ page: String(nextPage), limit: '20' });
    if (type) params.set('type', type);
    if (source) params.set('source', source);
    if (status) params.set('status', status);
    if (from) params.set('from', from);
    if (to) params.set('to', to);
    try {
      const body = await adminRequest<Page>(`/admin/notifications/history?${params.toString()}`);
      setItems(body.items);
      setPage(body.page);
      setHasNext(body.hasNext);
      setPhase('ready');
    } catch {
      setPhase('error');
    }
  }

  return (
    <section className="page">
      <header className="page-head">
        <div>
          <h1>Bildirim geçmişi</h1>
          <p className="lede">FCM kabulü kesin teslim anlamına gelmez.</p>
        </div>
      </header>
      <form className="filter-bar" onSubmit={(event) => { event.preventDefault(); void load(1); }}>
        <label>Tür
          <select value={type} onChange={(event) => setType(event.target.value)}>
            <option value="">Tümü</option>
            {noticeTypes.map((item) => <option key={item} value={item}>{noticeTypeLabels[item]}</option>)}
          </select>
        </label>
        <label>Kaynak
          <select value={source} onChange={(event) => setSource(event.target.value)}>
            <option value="">Tümü</option>
            <option value="ADMIN">Yönetici</option>
            <option value="SYSTEM">Sistem</option>
            <option value="USER_EVENT">Kullanıcı olayı</option>
          </select>
        </label>
        <label>Durum
          <select value={status} onChange={(event) => setStatus(event.target.value)}>
            <option value="">Tümü</option>
            <option value="sent">Gönderildi</option>
            <option value="failed">Başarısız</option>
            <option value="skipped">Atlandı</option>
            <option value="deferred">Ertelendi</option>
            <option value="pending">Bekliyor</option>
          </select>
        </label>
        <label>Başlangıç <input type="date" value={from} onChange={(event) => setFrom(event.target.value)} /></label>
        <label>Bitiş <input type="date" value={to} onChange={(event) => setTo(event.target.value)} /></label>
        <button type="submit" className="primary">Uygula</button>
      </form>
      {phase === 'loading' ? <Skeleton lines={5} /> : null}
      {phase === 'error' ? <ErrorState message="Geçmiş yüklenemedi." onRetry={() => void load(page)} /> : null}
      {phase === 'ready' && items.length === 0 ? <EmptyState title="Henüz bildirim yok" body="Bildirim hareketi burada görünecek." /> : null}
      {phase === 'ready' && items.length > 0 ? (
        <>
          <div className="data-table-wrap">
            <table className="data">
              <thead>
                <tr>
                  <th scope="col">Tür</th>
                  <th scope="col">Başlık</th>
                  <th scope="col">Hedef</th>
                  <th scope="col">Kabul</th>
                  <th scope="col">Deneme</th>
                  <th scope="col">Başarısız</th>
                  <th scope="col">Zaman</th>
                </tr>
              </thead>
              <tbody>
                {items.map((item) => (
                  <tr key={item.id}>
                    <td>{noticeTypeLabels[item.type] ?? item.type}</td>
                    <td><strong>{item.title}</strong><span className="cell-note">{sourceLabels[item.source] ?? item.source}</span></td>
                    <td>{item.user.displayName || item.user.email || 'Adsız'}</td>
                    <td>{item.sent}</td>
                    <td>{item.retrying}</td>
                    <td>{item.failed}</td>
                    <td>{relativeTime(item.createdAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <ul className="data-cards">
            {items.map((item) => (
              <li key={item.id}>
                <strong>{noticeTypeLabels[item.type] ?? item.type}</strong>
                <p>{item.title}</p>
                <p>{item.sent} kabul · {item.retrying} deneme · {item.failed} başarısız</p>
                <p>{relativeTime(item.createdAt)}</p>
              </li>
            ))}
          </ul>
          <p className="pager">
            <button type="button" disabled={page <= 1} onClick={() => void load(page - 1)}>Önceki</button>
            <button type="button" disabled={!hasNext} onClick={() => void load(page + 1)}>Sonraki</button>
          </p>
        </>
      ) : null}
    </section>
  );
}
