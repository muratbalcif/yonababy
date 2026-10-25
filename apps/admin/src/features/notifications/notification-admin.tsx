'use client';

import { useEffect, useState } from 'react';
import { useRouter, useSearchParams } from 'next/navigation';
import { ErrorState } from '@/components/error-state';
import { StatCard } from '@/components/ui/stat-card';
import { Skeleton } from '@/components/ui/skeleton';
import { useToast } from '@/components/ui/toast';
import { adminRequest } from '@/features/content/content-api';
import { DevicePanel } from '@/features/notifications/device-panel';
import { HistoryPanel } from '@/features/notifications/history-panel';
import { PushSendForm } from '@/features/notifications/push-send-form';
import { SchedulePanel } from '@/features/notifications/schedule-panel';
import { SendPanel } from '@/features/notifications/send-panel';
import { SettingsPanel } from '@/features/notifications/settings-panel';

type Runtime = {
  pushEnabled: boolean;
  retryEnabled: boolean;
  maxAttempts: number;
  retryDelayFirstMinutes: number;
  retryDelaySecondMinutes: number;
  quietHoursEnabled: boolean;
  quietHoursStart: string;
  quietHoursEnd: string;
  securityBypassQuietHours: boolean;
  accountBypassQuietHours: boolean;
  spouseInviteDelayHours: number;
};

type Summary = {
  notificationsToday: number;
  sent: number;
  retrying: number;
  failed: number;
  invalidTokens: number;
  activeDevices?: number;
  inactiveDevices?: number;
  androidDevices?: number;
  iosDevices?: number;
  successRate: number | null;
  failureRate: number | null;
  errors: Record<string, number>;
  configErrors: Array<{ code: string; count: number }>;
};

type Access = { publish: boolean; configure: boolean; manage: boolean; devices: boolean; send: boolean };
type Tab = 'overview' | 'devices' | 'send' | 'history' | 'settings' | 'schedules';

const classLabels: Record<string, string> = {
  PERMANENT_TOKEN: 'Geçersiz jeton',
  PERMANENT_REQUEST: 'Hatalı istek',
  TEMPORARY: 'Geçici',
  CONFIG_ERROR: 'Yapılandırma',
  UNKNOWN: 'Bilinmeyen',
};

export function NotificationAdmin() {
  const router = useRouter();
  const params = useSearchParams();
  const toast = useToast();
  const [runtime, setRuntime] = useState<Runtime | null>(null);
  const [types, setTypes] = useState<Array<{ type: string; enabled: boolean }>>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [recent, setRecent] = useState<Array<{ id: string; title: string; type: string; sent: number; retrying: number; failed: number; createdAt: string }>>([]);
  const [phase, setPhase] = useState<'loading' | 'ready' | 'error'>('loading');
  const [access, setAccess] = useState<Access | null>(null);
  const [picked, setPicked] = useState<string[]>([]);
  const requested = params.get('tab');
  const tab: Tab = requested === 'devices' || requested === 'send' || requested === 'history' || requested === 'settings' || requested === 'schedules' ? requested : 'overview';

  useEffect(() => {
    void open();
  }, []);

  async function open() {
    setPhase('loading');
    try {
      const session = await adminRequest<{ permissions: string[] }>('/admin/access/session');
      const next = {
        publish: session.permissions.includes('content.publish'),
        configure: session.permissions.includes('notifications.config.view'),
        manage: session.permissions.includes('notifications.config.manage'),
        devices: session.permissions.includes('notifications.devices.view'),
        send: session.permissions.includes('notifications.send'),
      };
      setAccess(next);
      if (!next.configure && !next.devices && !next.send && !next.publish) {
        setPhase('error');
        return;
      }
      if (next.configure || next.devices || next.send) {
        const [config, typeBody, stats] = await Promise.all([
          next.configure ? adminRequest<Runtime>('/admin/notifications/config') : Promise.resolve(null),
          next.configure ? adminRequest<{ types: Array<{ type: string; enabled: boolean }> }>('/admin/notifications/types') : Promise.resolve(null),
          adminRequest<Summary>('/admin/notifications/summary'),
        ]);
        setRuntime(config);
        setTypes(typeBody?.types ?? []);
        setSummary(stats);
        if (next.devices || next.send) {
          const history = await adminRequest<{ items: Array<{ id: string; title: string; type: string; sent: number; retrying: number; failed: number; createdAt: string }> }>('/admin/notifications/history?page=1&limit=5');
          setRecent(history.items);
        }
      }
      setPhase('ready');
    } catch {
      setPhase('error');
    }
  }

  function choose(next: Tab) {
    router.replace(next === 'overview' ? '/notifications' : `/notifications?tab=${next}`, { scroll: false });
  }

  async function saveConfig() {
    if (!runtime) {
      return;
    }
    const saved = await adminRequest<Runtime>('/admin/notifications/config', {
      method: 'PATCH',
      body: JSON.stringify(runtime),
    });
    setRuntime(saved);
    toast('success', 'Ayarlar kaydedildi');
  }

  async function saveType(type: string, enabled: boolean) {
    await adminRequest(`/admin/notifications/types/${type}`, {
      method: 'PATCH',
      body: JSON.stringify({ enabled }),
    });
    setTypes((current) => current.map((item) => (item.type === type ? { ...item, enabled } : item)));
    toast('success', 'Tür kaydedildi');
  }

  if (phase === 'loading' || !access) {
    return <section className="page"><Skeleton lines={5} /></section>;
  }
  if (phase === 'error' && !access.configure && !access.devices && !access.send && !access.publish) {
    return <ErrorState title="Bu sayfa kapalı" message="Bildirim ekranı için yetkin yok." />;
  }
  if (phase === 'error') {
    return <ErrorState message="Bildirim verisi yüklenemedi." onRetry={() => void open()} />;
  }

  return (
    <section className="page">
      {tab === 'overview' ? (
        <>
          <header className="page-head">
            <div>
              <h1>Bildirimler</h1>
              <p className="lede">Bugünkü kabul, yeniden deneme ve hata özeti. FCM kabulü kesin teslim değildir.</p>
            </div>
            {access.send ? <button type="button" className="primary" onClick={() => choose('send')}>Bildirim gönder</button> : null}
          </header>
          {summary ? (
            <div className="stat-grid">
              <StatCard label="Bugün gönderilen" value={String(summary.notificationsToday)} />
              <StatCard label="FCM kabul etti" value={String(summary.sent)} hint={percent(summary.successRate)} />
              <StatCard label="Yeniden denenecek" value={String(summary.retrying)} />
              <StatCard label="Başarısız" value={String(summary.failed)} />
              <StatCard label="Geçersiz jeton" value={String(summary.invalidTokens)} />
              <StatCard label="Aktif cihaz" value={String(summary.activeDevices ?? '—')} />
            </div>
          ) : <p className="lede">Özet bu hesapta kapalı.</p>}
          <section className="panel">
            <h2>Hata sınıfları</h2>
            <ul className="quiet-list">
              {summary ? Object.entries(summary.errors).map(([name, count]) => <li key={name}>{classLabels[name] ?? name} · {count}</li>) : null}
            </ul>
            {summary && summary.configErrors.length > 0 ? <p className="danger">Yapılandırma hatası var.</p> : null}
          </section>
          {recent.length > 0 ? (
            <section className="panel">
              <h2>Son gönderimler</h2>
              <ul className="quiet-list">
                {recent.map((item) => <li key={item.id}>{item.title} · kabul {item.sent} · deneme {item.retrying} · başarısız {item.failed}</li>)}
              </ul>
            </section>
          ) : null}
        </>
      ) : null}
      {tab === 'devices' && access.devices ? <DevicePanel canSend={access.send} picked={picked} onPicked={setPicked} onSend={() => choose('send')} /> : null}
      {tab === 'send' && access.send ? <SendPanel deviceIds={picked} activeDevices={summary?.activeDevices ?? null} /> : null}
      {tab === 'send' && !access.send && access.publish ? <PushSendForm /> : null}
      {tab === 'history' && (access.devices || access.send) ? <HistoryPanel /> : null}
      {tab === 'settings' && runtime ? (
        <SettingsPanel
          runtime={runtime}
          types={types}
          onChange={setRuntime}
          onSave={async () => { await saveConfig(); }}
          onType={saveType}
        />
      ) : null}
      {tab === 'schedules' && access.configure ? <SchedulePanel canManage={access.manage} canSend={access.send} /> : null}
    </section>
  );
}

function percent(value: number | null): string {
  if (value === null) {
    return 'oran yok';
  }
  return `${Math.round(value * 1000) / 10}%`;
}
