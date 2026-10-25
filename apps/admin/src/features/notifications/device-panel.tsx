'use client';

import { useEffect, useState } from 'react';
import { Drawer } from '@/components/ui/drawer';
import { EmptyState } from '@/components/ui/empty-state';
import { ErrorState } from '@/components/error-state';
import { Skeleton } from '@/components/ui/skeleton';
import { StatusBadge } from '@/components/ui/status-badge';
import { adminRequest } from '@/features/content/content-api';
import { relativeTime } from '@/features/notifications/time';

type DeviceUser = { id: string; displayName: string | null; email: string | null };
type DeviceRow = {
  id: string;
  installationId: string;
  platform: string;
  isActive: boolean;
  lastSeenAt: string;
  createdAt: string;
  updatedAt: string;
  user: DeviceUser;
};
type DeviceDetail = DeviceRow & { tokenMasked: string };
type Page<T> = { items: T[]; page: number; limit: number; total: number; hasNext: boolean };
type Delivery = {
  id: string;
  status: string;
  attemptCount: number;
  lastErrorCode: string | null;
  lastErrorMessage?: string | null;
  createdAt: string;
  notification: { title: string };
};

export function DevicePanel({
  canSend,
  picked,
  onPicked,
  onSend,
}: {
  canSend: boolean;
  picked: string[];
  onPicked: (ids: string[]) => void;
  onSend: () => void;
}) {
  const [items, setItems] = useState<DeviceRow[]>([]);
  const [page, setPage] = useState(1);
  const [hasNext, setHasNext] = useState(false);
  const [total, setTotal] = useState(0);
  const [platform, setPlatform] = useState('');
  const [active, setActive] = useState('');
  const [search, setSearch] = useState('');
  const [deviceSearch, setDeviceSearch] = useState('');
  const [seenFrom, setSeenFrom] = useState('');
  const [seenTo, setSeenTo] = useState('');
  const [filters, setFilters] = useState(false);
  const [phase, setPhase] = useState<'loading' | 'ready' | 'error'>('loading');
  const [detail, setDetail] = useState<DeviceDetail | null>(null);
  const [deliveries, setDeliveries] = useState<Delivery[]>([]);

  useEffect(() => {
    void load(1);
    // The first page is loaded once; later pages go through the pager.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  async function load(nextPage: number, override?: { platform: string; active: string; search: string; deviceSearch: string; seenFrom: string; seenTo: string }) {
    setPhase('loading');
    const filters = override ?? { platform, active, search, deviceSearch, seenFrom, seenTo };
    const params = new URLSearchParams({ page: String(nextPage), limit: '20' });
    if (filters.platform) params.set('platform', filters.platform);
    if (filters.active) params.set('isActive', filters.active);
    if (filters.search.trim()) params.set('search', filters.search.trim());
    if (filters.deviceSearch.trim()) params.set('installationId', filters.deviceSearch.trim());
    if (filters.seenFrom) params.set('lastSeenFrom', filters.seenFrom);
    if (filters.seenTo) params.set('lastSeenTo', filters.seenTo);
    try {
      const body = await adminRequest<Page<DeviceRow>>(`/admin/notifications/devices?${params.toString()}`);
      setItems(body.items);
      setPage(body.page);
      setHasNext(body.hasNext);
      setTotal(body.total);
      setPhase('ready');
    } catch {
      setPhase('error');
    }
  }

  function toggle(id: string) {
    if (picked.includes(id)) {
      onPicked(picked.filter((item) => item !== id));
      return;
    }
    if (picked.length >= 100) {
      return;
    }
    onPicked([...picked, id]);
  }

  function clearFilters() {
    const empty = { platform: '', active: '', search: '', deviceSearch: '', seenFrom: '', seenTo: '' };
    setPlatform('');
    setActive('');
    setSearch('');
    setDeviceSearch('');
    setSeenFrom('');
    setSeenTo('');
    void load(1, empty);
  }

  async function open(id: string) {
    const [row, history] = await Promise.all([
      adminRequest<DeviceDetail>(`/admin/notifications/devices/${id}`),
      adminRequest<Page<Delivery>>(`/admin/notifications/devices/${id}/deliveries?page=1&limit=20`),
    ]);
    setDetail(row);
    setDeliveries(history.items);
  }

  const activeCount = items.filter((item) => item.isActive).length;

  return (
    <section className="page">
      <header className="page-head">
        <div>
          <h1>Cihazlar</h1>
          <p className="lede">{total.toLocaleString('tr-TR')} kayıt. Bu sayfada {activeCount} aktif.</p>
        </div>
        {canSend ? <button type="button" className="primary" disabled={picked.length === 0} onClick={onSend}>Seçilenlere gönder ({picked.length})</button> : null}
      </header>
      <form className="filter-bar" onSubmit={(event) => { event.preventDefault(); void load(1); }}>
        <label className="sr-only" htmlFor="device-user">Kullanıcı ara</label>
        <input id="device-user" value={search} placeholder="Kullanıcı ara" onChange={(event) => setSearch(event.target.value)} />
        <div className="segment" role="group" aria-label="Platform">
          {[['', 'Tümü'], ['ANDROID', 'Android'], ['IOS', 'iOS']].map(([value, label]) => (
            <button key={label} type="button" aria-pressed={platform === value} onClick={() => setPlatform(value)}>{label}</button>
          ))}
        </div>
        <div className="segment" role="group" aria-label="Durum">
          {[['', 'Tümü'], ['true', 'Aktif'], ['false', 'Pasif']].map(([value, label]) => (
            <button key={label} type="button" aria-pressed={active === value} onClick={() => setActive(value)}>{label}</button>
          ))}
        </div>
        <button type="button" aria-expanded={filters} onClick={() => setFilters((open) => !open)}>Süzgeç</button>
        <button type="submit" className="primary">Uygula</button>
      </form>
      {filters ? (
        <div className="filter-extra">
          <label>Cihaz kimliği <input value={deviceSearch} onChange={(event) => setDeviceSearch(event.target.value)} /></label>
          <label>Son görülme başlangıç <input type="date" value={seenFrom} onChange={(event) => setSeenFrom(event.target.value)} /></label>
          <label>Son görülme bitiş <input type="date" value={seenTo} onChange={(event) => setSeenTo(event.target.value)} /></label>
        </div>
      ) : null}
      {phase === 'loading' ? <Skeleton lines={6} /> : null}
      {phase === 'error' ? <ErrorState message="Cihazlar yüklenemedi." onRetry={() => void load(page)} /> : null}
      {phase === 'ready' && items.length === 0 ? (
        <EmptyState title="Cihaz bulunamadı" body="Bu süzgeçlere uyan kayıt yok." action={{ label: 'Süzgeçleri temizle', onClick: clearFilters }} />
      ) : null}
      {phase === 'ready' && items.length > 0 ? (
        <>
          <div className="data-table-wrap">
            <table className="data">
              <thead>
                <tr>
                  <th scope="col"><span className="sr-only">Seç</span></th>
                  <th scope="col">Kullanıcı</th>
                  <th scope="col">Platform</th>
                  <th scope="col">Durum</th>
                  <th scope="col">Son görülme</th>
                  <th scope="col">İşlem</th>
                </tr>
              </thead>
              <tbody>
                {items.map((item) => (
                  <tr key={item.id}>
                    <td><input type="checkbox" aria-label={`${nameOf(item)} seç`} checked={picked.includes(item.id)} onChange={() => toggle(item.id)} /></td>
                    <td>
                      <strong>{nameOf(item)}</strong>
                      <span className="cell-note">{item.installationId}</span>
                    </td>
                    <td>{item.platform === 'IOS' ? 'iOS' : 'Android'}</td>
                    <td><StatusBadge active={item.isActive} /></td>
                    <td>{relativeTime(item.lastSeenAt)}</td>
                    <td><button type="button" aria-label={`${nameOf(item)} ayrıntısı`} onClick={() => void open(item.id)}>•••</button></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <ul className="data-cards">
            {items.map((item) => (
              <li key={item.id}>
                <label><input type="checkbox" checked={picked.includes(item.id)} onChange={() => toggle(item.id)} /> {nameOf(item)}</label>
                <StatusBadge active={item.isActive} />
                <p>{item.platform === 'IOS' ? 'iOS' : 'Android'} · {relativeTime(item.lastSeenAt)}</p>
                <button type="button" onClick={() => void open(item.id)}>Ayrıntı</button>
              </li>
            ))}
          </ul>
          <p className="pager">
            <button type="button" disabled={page <= 1} onClick={() => void load(page - 1)}>Önceki</button>
            <button type="button" disabled={!hasNext} onClick={() => void load(page + 1)}>Sonraki</button>
          </p>
        </>
      ) : null}
      <Drawer open={detail !== null} title="Cihaz ayrıntısı" onClose={() => setDetail(null)}>
        {detail ? (
          <div className="drawer-body">
            <p className="lede">{detail.platform === 'IOS' ? 'iOS' : 'Android'}</p>
            <StatusBadge active={detail.isActive} />
            <dl className="facts">
              <div><dt>Kullanıcı</dt><dd>{nameOf(detail)}</dd></div>
              <div><dt>Cihaz</dt><dd>{detail.installationId}</dd></div>
              <div><dt>Jeton</dt><dd>{detail.tokenMasked}</dd></div>
              <div><dt>Son görülme</dt><dd>{relativeTime(detail.lastSeenAt)}</dd></div>
              <div><dt>Kayıt</dt><dd>{new Date(detail.createdAt).toLocaleString('tr-TR')}</dd></div>
            </dl>
            <h3>Son gönderimler</h3>
            {deliveries.length === 0 ? <p>Bu cihazda gönderim yok.</p> : (
              <ul className="quiet-list">
                {deliveries.map((item) => (
                  <li key={item.id}>{item.notification.title} · {deliveryLabel(item.status)}{item.lastErrorCode ? ` · ${item.lastErrorCode}` : ''} · {relativeTime(item.createdAt)}{item.lastErrorMessage ? ` · ${item.lastErrorMessage}` : ''}</li>
                ))}
              </ul>
            )}
            {canSend ? <button type="button" className="primary" onClick={() => { onPicked([detail.id]); setDetail(null); onSend(); }}>Bildirim gönder</button> : null}
          </div>
        ) : null}
      </Drawer>
    </section>
  );
}

function nameOf(item: { user: DeviceUser }): string {
  return item.user.displayName || item.user.email || 'Adsız';
}

function deliveryLabel(status: string): string {
  if (status === 'SENT') return 'FCM kabul etti';
  if (status === 'RETRYING') return 'Yeniden denenecek';
  if (status === 'FAILED') return 'Başarısız';
  return status;
}
