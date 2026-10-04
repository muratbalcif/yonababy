'use client';

import Link from 'next/link';
import { useEffect, useMemo, useState } from 'react';
import { EDITORIAL_STATUSES, filterWeekRows, type EditorialStatus, type WeekContentListItem } from '@yonababy/shared';
import { fetchAccess, fetchWeeks, readAdminToken, statusLabel } from './content-api';

export function WeekList() {
  const [weeks, setWeeks] = useState<WeekContentListItem[]>([]);
  const [message, setMessage] = useState('Yükleniyor…');
  const [error, setError] = useState(false);
  const [query, setQuery] = useState('');
  const [status, setStatus] = useState('all');

  useEffect(() => {
    let cancelled = false;
    void Promise.resolve().then(() => {
      if (cancelled) {
        return;
      }
      if (!readAdminToken()) {
        setError(true);
        setMessage('Önce yönetim girişi yapın.');
        return;
      }
      return fetchAccess()
        .then((access) => {
          if (!access.permissions.includes('content.view')) {
            throw new Error('İçerik yetkisi yok. Sahte inceleyen kimliği açılmaz.');
          }
          return fetchWeeks();
        })
        .then((result) => {
          if (!cancelled) {
            setWeeks(result.weeks);
            setMessage('');
          }
        })
        .catch((caught: unknown) => {
          if (!cancelled) {
            setError(true);
            setMessage(caught instanceof Error ? caught.message : 'Liste alınamadı.');
          }
        });
    });
    return () => {
      cancelled = true;
    };
  }, []);

  const visible = useMemo(() => filterWeekRows(weeks, query, status), [weeks, query, status]);

  return (
    <section>
      <h1>Haftalık gelişim</h1>
      <p className="lede">Hafta numarası tamamlanan gebelik haftasıdır: 0–41. Boş haftada yayımlanmış metin yoktur.</p>
      <div className="toolbar">
        <input
          aria-label="Ara"
          placeholder="Hafta veya başlık"
          value={query}
          onChange={(event) => setQuery(event.target.value)}
        />
        <select aria-label="Durum" value={status} onChange={(event) => setStatus(event.target.value)}>
          <option value="all">Tüm durumlar</option>
          <option value="empty">İçerik yok</option>
          {EDITORIAL_STATUSES.map((item) => (
            <option key={item} value={item}>
              {statusLabel(item, false)}
            </option>
          ))}
        </select>
      </div>
      {message ? <p className={error ? 'status status-error' : 'status'}>{message}</p> : null}
      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Hafta</th>
              <th>Başlık</th>
              <th>Bebek</th>
              <th>Anne</th>
              <th>Kaynak</th>
              <th>İnceleme</th>
              <th>Yayın</th>
              <th>Güncelleme</th>
              <th>İşlem</th>
            </tr>
          </thead>
          <tbody>
            {visible.map((week) => (
              <tr key={week.week}>
                <td>{week.week}</td>
                <td>{week.empty ? 'Bu hafta için içerik yok.' : week.title || 'Başlıksız'}</td>
                <td>{textState(week.empty, week.hasBabyText)}</td>
                <td>{textState(week.empty, week.hasMotherText)}</td>
                <td>{week.sourceCount}</td>
                <td>{statusLabel(week.status as EditorialStatus | null, week.empty)}</td>
                <td>{week.published ? 'Yayında' : 'Yayında değil'}</td>
                <td>{week.updatedAt ? new Date(week.updatedAt).toLocaleString('tr-TR') : '—'}</td>
                <td>
                  <Link href={`/content/${week.week}`}>{week.empty ? 'Oluştur' : 'Aç'}</Link>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  );
}

function textState(empty: boolean, ready: boolean): string {
  if (empty) {
    return 'Yok';
  }
  return ready ? 'Var' : 'Boş';
}
