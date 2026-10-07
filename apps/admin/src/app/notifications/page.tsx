'use client';

import { useEffect, useState, type FormEvent } from 'react';
import { adminRequest, describeAdminError } from '@/features/content/content-api';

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
};

type Summary = {
  notificationsToday: number;
  sent: number;
  retrying: number;
  failed: number;
  invalidTokens: number;
  successRate: number | null;
  failureRate: number | null;
  errors: Record<string, number>;
  configErrors: Array<{ code: string; count: number }>;
};

const typeLabels: Record<string, string> = {
  DAILY_CONTENT: 'Günlük içerik',
  WEEKLY_PREGNANCY: 'Haftalık gebelik',
  SPIRITUAL: 'Manevi yolculuk',
  CARE: 'Bakım',
  FORUM_REPLY: 'Forum cevapları',
  FORUM_MENTION: 'Bahsetmeler',
  FORUM_FOLLOWING: 'Takip edilen konular',
  FORUM_LIKE: 'Beğeniler',
  SUBSCRIPTION: 'Abonelik',
  SYSTEM: 'Sistem',
  SECURITY: 'Güvenlik',
  ACCOUNT: 'Hesap',
};

const classLabels: Record<string, string> = {
  PERMANENT_TOKEN: 'Geçersiz jeton',
  PERMANENT_REQUEST: 'Hatalı istek',
  TEMPORARY: 'Geçici',
  CONFIG_ERROR: 'Yapılandırma',
  UNKNOWN: 'Bilinmeyen',
};

export default function NotificationAdminPage() {
  const [runtime, setRuntime] = useState<Runtime | null>(null);
  const [types, setTypes] = useState<Array<{ type: string; enabled: boolean }>>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [message, setMessage] = useState('');
  const [phase, setPhase] = useState<'loading' | 'ready' | 'error'>('loading');

  useEffect(() => {
    void load();
  }, []);

  async function load() {
    setPhase('loading');
    try {
      const [config, typeBody, stats] = await Promise.all([
        adminRequest<Runtime>('/admin/notifications/config'),
        adminRequest<{ types: Array<{ type: string; enabled: boolean }> }>('/admin/notifications/types'),
        adminRequest<Summary>('/admin/notifications/summary'),
      ]);
      setRuntime(config);
      setTypes(typeBody.types);
      setSummary(stats);
      setPhase('ready');
      setMessage('');
    } catch (error) {
      setPhase('error');
      setMessage(describeAdminError(error));
    }
  }

  async function saveConfig(event: FormEvent) {
    event.preventDefault();
    if (!runtime) {
      return;
    }
    setMessage('');
    try {
      const saved = await adminRequest<Runtime>('/admin/notifications/config', {
        method: 'PATCH',
        body: JSON.stringify(runtime),
      });
      setRuntime(saved);
      setMessage('Ayar kaydedildi.');
    } catch (error) {
      setMessage(describeAdminError(error));
    }
  }

  async function saveType(type: string, enabled: boolean) {
    setMessage('');
    try {
      await adminRequest(`/admin/notifications/types/${type}`, {
        method: 'PATCH',
        body: JSON.stringify({ enabled }),
      });
      setTypes((current) => current.map((item) => (item.type === type ? { ...item, enabled } : item)));
    } catch (error) {
      setMessage(describeAdminError(error));
    }
  }

  if (phase === 'loading') {
    return <p>Yükleniyor.</p>;
  }
  if (phase === 'error' || !runtime) {
    return <p className="status-error">{message || 'Bildirim ayarları açılamadı.'}</p>;
  }

  return (
    <section>
      <h1>Bildirim sistemi</h1>
      <p className="lede">Operasyonel gönderim ve yeniden deneme buradan yönetilir. Geçersiz jetonun kapatılması ve Firebase hata sınıfı değişmez. İşletim sistemi izni bu ekranda yoktur.</p>
      {summary ? <SummaryCards summary={summary} /> : null}
      <form className="panel" onSubmit={saveConfig}>
        <h2>Genel</h2>
        <label><input type="checkbox" checked={runtime.pushEnabled} onChange={(event) => setRuntime({ ...runtime, pushEnabled: event.target.checked })} /> Push açık</label>
        <label><input type="checkbox" checked={runtime.retryEnabled} onChange={(event) => setRuntime({ ...runtime, retryEnabled: event.target.checked })} /> Yeniden deneme açık</label>
        <label>En fazla deneme
          <input type="number" min={1} max={5} value={runtime.maxAttempts} onChange={(event) => setRuntime({ ...runtime, maxAttempts: Number(event.target.value) })} />
        </label>
        <label>İlk gecikme (dakika)
          <input type="number" min={1} max={1440} value={runtime.retryDelayFirstMinutes} onChange={(event) => setRuntime({ ...runtime, retryDelayFirstMinutes: Number(event.target.value) })} />
        </label>
        <label>İkinci gecikme (dakika)
          <input type="number" min={1} max={1440} value={runtime.retryDelaySecondMinutes} onChange={(event) => setRuntime({ ...runtime, retryDelaySecondMinutes: Number(event.target.value) })} />
        </label>
        <h2>Sessiz saat</h2>
        <label><input type="checkbox" checked={runtime.quietHoursEnabled} onChange={(event) => setRuntime({ ...runtime, quietHoursEnabled: event.target.checked })} /> Sessiz saat açık</label>
        <label>Başlangıç <input value={runtime.quietHoursStart} onChange={(event) => setRuntime({ ...runtime, quietHoursStart: event.target.value })} /></label>
        <label>Bitiş <input value={runtime.quietHoursEnd} onChange={(event) => setRuntime({ ...runtime, quietHoursEnd: event.target.value })} /></label>
        <label><input type="checkbox" checked={runtime.securityBypassQuietHours} onChange={(event) => setRuntime({ ...runtime, securityBypassQuietHours: event.target.checked })} /> Güvenlik sessiz saati aşar</label>
        <label><input type="checkbox" checked={runtime.accountBypassQuietHours} onChange={(event) => setRuntime({ ...runtime, accountBypassQuietHours: event.target.checked })} /> Hesap sessiz saati aşar</label>
        <button type="submit">Kaydet</button>
      </form>
      <section className="panel">
        <h2>Türler</h2>
        <ul className="records">
          {types.map((item) => (
            <li key={item.type}>
              <label>
                <input type="checkbox" checked={item.enabled} onChange={(event) => void saveType(item.type, event.target.checked)} />
                {typeLabels[item.type] ?? item.type}
              </label>
            </li>
          ))}
        </ul>
      </section>
      {message ? <p className="status">{message}</p> : null}
    </section>
  );
}

function SummaryCards({ summary }: { summary: Summary }) {
  const cards = [
    ['Bugünkü bildirim', String(summary.notificationsToday)],
    ['Gönderildi', String(summary.sent)],
    ['Yeniden denenecek', String(summary.retrying)],
    ['Başarısız', String(summary.failed)],
    ['Geçersiz jeton', String(summary.invalidTokens)],
    ['Başarı', percent(summary.successRate)],
    ['Başarısızlık', percent(summary.failureRate)],
  ];
  return (
    <section className="panel">
      <h2>Bugün</h2>
      <ul className="records">
        {cards.map(([label, value]) => <li key={label}>{label}: {value}</li>)}
      </ul>
      <h2>Hata sınıfı</h2>
      <ul className="records">
        {Object.entries(summary.errors).map(([name, count]) => <li key={name}>{classLabels[name] ?? name}: {count}</li>)}
      </ul>
      <h2>Yapılandırma hataları</h2>
      {summary.configErrors.length === 0 ? <p>Yapılandırma hatası yok.</p> : (
        <ul className="records">
          {summary.configErrors.map((item) => <li key={item.code}>{item.code}: {item.count}</li>)}
        </ul>
      )}
    </section>
  );
}

function percent(value: number | null): string {
  if (value === null) {
    return '—';
  }
  return `${Math.round(value * 1000) / 10}%`;
}
