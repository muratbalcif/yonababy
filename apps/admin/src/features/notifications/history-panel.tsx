'use client';

import { useEffect, useState } from 'react';
import { Drawer } from '@/components/ui/drawer';
import { EmptyState } from '@/components/ui/empty-state';
import { ErrorState } from '@/components/error-state';
import { Skeleton } from '@/components/ui/skeleton';
import { StatCard } from '@/components/ui/stat-card';
import { StatusBadge } from '@/components/ui/status-badge';
import { adminRequest } from '@/features/content/content-api';
import { noticeTypeLabels, noticeTypes, sourceLabels } from '@/features/notifications/labels';
import { relativeTime } from '@/features/notifications/time';

type HistoryRow = {
  id: string;
  createdAt: string;
  type: string;
  title: string;
  source: string;
  status: string;
  sent: number;
  retrying: number;
  failed: number;
  user: { displayName: string | null; email: string | null };
  createdBy: { displayName: string | null } | null;
};

type Page = { items: HistoryRow[]; page: number; total: number; hasNext: boolean };
type Summary = { notificationsToday: number; sent: number; retrying: number; failed: number };
type Filters = { query: string; type: string; source: string; status: string; from: string; to: string };

const emptyFilters: Filters = { query: '', type: '', source: '', status: '', from: '', to: '' };

const statusView: Record<string, { label: string; tone?: 'ok' | 'wait' | 'bad' }> = {
  sent: { label: 'Başarılı', tone: 'ok' },
  failed: { label: 'Başarısız', tone: 'bad' },
  pending: { label: 'Bekliyor', tone: 'wait' },
  deferred: { label: 'Ertelendi', tone: 'wait' },
  skipped: { label: 'Atlandı' },
};

export function HistoryPanel() {
  const [items, setItems] = useState<HistoryRow[]>([]);
  const [page, setPage] = useState(1);
  const [hasNext, setHasNext] = useState(false);
  const [query, setQuery] = useState('');
  const [activeQuery, setActiveQuery] = useState('');
  const [type, setType] = useState('');
  const [source, setSource] = useState('');
  const [status, setStatus] = useState('');
  const [from, setFrom] = useState('');
  const [to, setTo] = useState('');
  const [stats, setStats] = useState<Summary | null>(null);
  const [selected, setSelected] = useState<HistoryRow | null>(null);
  const [phase, setPhase] = useState<'loading' | 'ready' | 'error'>('loading');

  useEffect(() => {
    void load(1);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  async function load(nextPage: number, override?: Filters) {
    setPhase('loading');
    const filters = override ?? { query, type, source, status, from, to };
    const params = new URLSearchParams({ page: String(nextPage), limit: '20' });
    if (filters.type) params.set('type', filters.type);
    if (filters.source) params.set('source', filters.source);
    if (filters.status) params.set('status', filters.status);
    if (filters.from) params.set('from', filters.from);
    if (filters.to) params.set('to', filters.to);
    try {
      const [body, summary] = await Promise.all([
        adminRequest<Page>(`/admin/notifications/history?${params.toString()}`),
        adminRequest<Summary>('/admin/notifications/summary').catch(() => null),
      ]);
      setItems(body.items);
      setPage(body.page);
      setHasNext(body.hasNext);
      setActiveQuery(filters.query);
      if (summary) setStats(summary);
      setSelected((current) => (current ? body.items.find((item) => item.id === current.id) ?? null : null));
      setPhase('ready');
    } catch {
      setPhase('error');
    }
  }

  function clearFilters() {
    setQuery('');
    setType('');
    setSource('');
    setStatus('');
    setFrom('');
    setTo('');
    void load(1, emptyFilters);
  }

  const visible = items.filter((item) => matchesQuery(item, activeQuery));
  const filtered = Boolean(activeQuery || type || source || status || from || to);
  const showPager = phase === 'ready' && (page > 1 || hasNext);

  return (
    <section className="page">
      <header className="page-head">
        <div>
          <h1>Gelen Bildirimler</h1>
          <p className="lede">Kullanıcılara gönderilen bildirimleri görüntüleyin ve durumlarını takip edin.</p>
        </div>
        <button type="button" onClick={() => void load(page)} disabled={phase === 'loading'}>Yenile</button>
      </header>
      <div className="stat-grid">
        <StatCard label="Toplam" value={count(stats?.notificationsToday)} hint="Bugün" />
        <StatCard label="Başarılı" value={count(stats?.sent)} hint="Bugün FCM kabul" />
        <StatCard label="Bekliyor" value={count(stats?.retrying)} hint="Yeniden denenecek" />
        <StatCard label="Başarısız" value={count(stats?.failed)} hint="Bugün" />
      </div>
      <form className="filter-bar filter-scroll" onSubmit={(event) => { event.preventDefault(); void load(1); }}>
        <label>Ara
          <input value={query} placeholder="Başlık veya bildirim ID" onChange={(event) => setQuery(event.target.value)} />
        </label>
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
            <option value="sent">Başarılı</option>
            <option value="failed">Başarısız</option>
            <option value="pending">Bekliyor</option>
            <option value="deferred">Ertelendi</option>
            <option value="skipped">Atlandı</option>
          </select>
        </label>
        <label>Başlangıç <input type="date" value={from} onChange={(event) => setFrom(event.target.value)} /></label>
        <label>Bitiş <input type="date" value={to} onChange={(event) => setTo(event.target.value)} /></label>
        <button type="button" onClick={clearFilters}>Filtreleri temizle</button>
        <button type="submit" className="primary">Uygula</button>
      </form>
      {phase === 'loading' ? <Skeleton lines={6} variant="table" /> : null}
      {phase === 'error' ? <ErrorState message="Geçmiş yüklenemedi." onRetry={() => void load(page)} /> : null}
      {phase === 'ready' && visible.length === 0 ? (
        <EmptyState
          title="Henüz gönderilmiş bildirim bulunmuyor"
          body={filtered ? 'Bu süzgeçlere uyan kayıt yok.' : 'Gönderilen bildirimler burada listelenir.'}
          action={filtered ? { label: 'Filtreleri temizle', onClick: clearFilters } : undefined}
        />
      ) : null}
      {phase === 'ready' && visible.length > 0 ? (
        <>
          <div className="inbox-table-wrap">
            <table className="data inbox">
              <thead>
                <tr>
                  <th scope="col">Bildirim</th>
                  <th scope="col">Tür</th>
                  <th scope="col">Hedef</th>
                  <th scope="col">Durum</th>
                  <th scope="col">Gönderim zamanı</th>
                  <th scope="col">İşlemler</th>
                </tr>
              </thead>
              <tbody>
                {visible.map((item) => (
                  <tr key={item.id} className="is-clickable" onClick={() => setSelected(item)}>
                    <td>
                      <strong className="cell-clip" title={item.title}>{item.title}</strong>
                      <span className="cell-note cell-clip">{sourceLabels[item.source] ?? item.source}</span>
                    </td>
                    <td><StatusBadge label={noticeTypeLabels[item.type] ?? item.type} /></td>
                    <td>{targetOf(item)}</td>
                    <td><NoticeStatus status={item.status} /></td>
                    <td>{relativeTime(item.createdAt)}</td>
                    <td>
                      <button type="button" aria-label={`${item.title} ayrıntısı`} onClick={(event) => { event.stopPropagation(); setSelected(item); }}>
                        İncele
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <ul className="inbox-cards">
            {visible.map((item) => (
              <li key={item.id}>
                <strong className="cell-clip" title={item.title}>{item.title}</strong>
                <span className="cell-note">{sourceLabels[item.source] ?? item.source}</span>
                <StatusBadge label={noticeTypeLabels[item.type] ?? item.type} />
                <NoticeStatus status={item.status} />
                <p>{targetOf(item)} · {relativeTime(item.createdAt)}</p>
                <button type="button" className="row-open" onClick={() => setSelected(item)}>İncele</button>
              </li>
            ))}
          </ul>
        </>
      ) : null}
      {showPager ? (
        <p className="pager">
          <button type="button" disabled={page <= 1} onClick={() => void load(page - 1)}>Önceki</button>
          <button type="button" disabled={!hasNext} onClick={() => void load(page + 1)}>Sonraki</button>
        </p>
      ) : null}
      <Drawer open={selected !== null} title={selected?.title || 'Bildirim'} onClose={() => setSelected(null)}>
        {selected ? <HistoryDetail item={selected} /> : null}
      </Drawer>
    </section>
  );
}

function HistoryDetail({ item }: { item: HistoryRow }) {
  const view = statusView[item.status];
  const deliveries = item.sent + item.retrying + item.failed;
  return (
    <div className="drawer-body">
      <p>{sourceLabels[item.source] ?? item.source}</p>
      <NoticeStatus status={item.status} />
      <dl className="facts">
        <div><dt>Tür</dt><dd>{noticeTypeLabels[item.type] ?? item.type}</dd></div>
        <div><dt>Hedef</dt><dd>{targetOf(item)}</dd></div>
        <div><dt>Durum</dt><dd>{view?.label ?? item.status}</dd></div>
        <div><dt>Oluşturulma</dt><dd>{new Date(item.createdAt).toLocaleString('tr-TR')}</dd></div>
        <div><dt>Gönderen</dt><dd>{item.createdBy?.displayName || 'Sistem'}</dd></div>
        <div><dt>Teslim kaydı</dt><dd>{deliveries}</dd></div>
        <div><dt>Başarılı</dt><dd>{item.sent}</dd></div>
        <div><dt>Başarısız</dt><dd>{item.failed}</dd></div>
        <div><dt>Yeniden deneme</dt><dd>{item.retrying}</dd></div>
        <div><dt>Bildirim ID</dt><dd>{item.id}</dd></div>
      </dl>
      <details className="record-json">
        <summary>Kayıt ayrıntısı</summary>
        <pre>{JSON.stringify(item, null, 2)}</pre>
      </details>
    </div>
  );
}

function NoticeStatus({ status }: { status: string }) {
  const view = statusView[status] ?? { label: status };
  return <StatusBadge tone={view.tone} label={view.label} />;
}

function targetOf(item: HistoryRow): string {
  return item.user.displayName || item.user.email || 'Adsız';
}

function count(value: number | undefined): string {
  return value === undefined ? '—' : value.toLocaleString('tr-TR');
}

function matchesQuery(item: HistoryRow, query: string): boolean {
  const needle = query.trim().toLocaleLowerCase('tr-TR');
  if (!needle) {
    return true;
  }
  return item.title.toLocaleLowerCase('tr-TR').includes(needle) || item.id.toLocaleLowerCase('tr-TR').includes(needle);
}
