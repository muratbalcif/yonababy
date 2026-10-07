'use client';

import { useEffect, useState } from 'react';
import { ErrorState } from '@/components/error-state';
import { StatCard } from '@/components/ui/stat-card';
import { Skeleton } from '@/components/ui/skeleton';
import { adminRequest } from '@/features/content/content-api';
import { fetchHealth } from '@/services/api-client';

type Summary = {
  notificationsToday: number;
  sent: number;
  retrying: number;
  failed: number;
  activeDevices?: number;
  successRate: number | null;
};

export function OverviewPanel() {
  const [phase, setPhase] = useState<'loading' | 'ready' | 'error'>('loading');
  const [health, setHealth] = useState('');
  const [summary, setSummary] = useState<Summary | null>(null);
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    let cancelled = false;
    void load();

    async function load() {
      setPhase('loading');
      try {
        const [session, status] = await Promise.all([
          adminRequest<{ permissions: string[] }>('/admin/access/session'),
          fetchHealth(),
        ]);
        if (cancelled) {
          return;
        }
        setHealth(status.status);
        const can = session.permissions.some((item) => item === 'notifications.config.view' || item === 'notifications.devices.view' || item === 'notifications.send');
        if (can) {
          setSummary(await adminRequest<Summary>('/admin/notifications/summary'));
        } else {
          setSummary(null);
        }
        if (!cancelled) {
          setPhase('ready');
        }
      } catch {
        if (!cancelled) {
          setPhase('error');
        }
      }
    }

    return () => {
      cancelled = true;
    };
  }, [attempt]);

  const hour = new Date().getHours();
  const hello = hour < 12 ? 'Günaydın' : hour < 18 ? 'İyi günler' : 'İyi akşamlar';
  const max = Math.max(summary?.sent ?? 0, summary?.retrying ?? 0, summary?.failed ?? 0, 1);

  return (
    <section className="page">
      <header className="page-head">
        <div>
          <h1>{hello}</h1>
          <p className="lede">NUR yönetim panelinin bugünkü özeti.</p>
        </div>
      </header>
      {phase === 'loading' ? <div className="stat-grid"><Skeleton lines={2} /><Skeleton lines={2} /><Skeleton lines={2} /><Skeleton lines={2} /></div> : null}
      {phase === 'error' ? <ErrorState message="Özet yüklenemedi." onRetry={() => setAttempt((value) => value + 1)} /> : null}
      {phase === 'ready' ? (
        <>
          <div className="stat-grid">
            <StatCard label="API" value={health === 'ok' ? 'Çalışıyor' : health || '—'} hint="Sağlık kontrolü" />
            <StatCard label="Aktif cihaz" value={text(summary?.activeDevices)} hint="Kayıtlı ve aktif" />
            <StatCard label="FCM kabulü" value={rate(summary?.successRate)} hint="Bugün, kesin teslim değil" />
            <StatCard label="Başarısız" value={text(summary?.failed)} hint="Bugünkü teslim" />
          </div>
          <section className="panel">
            <h2>Bugünkü bildirimler</h2>
            {summary ? (
              <div className="bars" aria-label="Bugünkü gönderim dağılımı">
                <Bar label="FCM kabul" value={summary.sent} max={max} tone="ok" />
                <Bar label="Yeniden denenecek" value={summary.retrying} max={max} tone="warn" />
                <Bar label="Başarısız" value={summary.failed} max={max} tone="bad" />
              </div>
            ) : <p className="lede">Bildirim özeti bu hesapta kapalı.</p>}
          </section>
        </>
      ) : null}
    </section>
  );
}

function Bar({ label, value, max, tone }: { label: string; value: number; max: number; tone: string }) {
  return (
    <div className="bar-row">
      <span>{label}</span>
      <span className="bar-track"><span className={`bar bar-${tone}`} style={{ width: `${Math.max(4, Math.round((value / max) * 100))}%` }} /></span>
      <strong>{value}</strong>
    </div>
  );
}

function text(value: number | undefined): string {
  return value === undefined ? '—' : value.toLocaleString('tr-TR');
}

function rate(value: number | null | undefined): string {
  if (value === null || value === undefined) {
    return '—';
  }
  return `${Math.round(value * 1000) / 10}%`;
}
