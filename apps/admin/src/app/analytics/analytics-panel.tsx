'use client';

import { useEffect, useState } from 'react';
import { ErrorState } from '@/components/error-state';
import { StatCard } from '@/components/ui/stat-card';
import { Skeleton } from '@/components/ui/skeleton';
import { adminRequest, describeAdminError } from '@/features/content/content-api';

type Range = 7 | 30 | 90;

type Dashboard = {
  configured: true;
  range: Range;
  delayNote: string;
  cachedUntil: string;
  summary: {
    dau: number;
    dauDate: string;
    mau: number;
    sessions: number;
    averageEngagementSeconds: number | null;
    newUsers: number;
    signUpConversion: number | null;
  };
  trend: Array<{ date: string; activeUsers: number }>;
  screens: Array<{ name: string; views: number; users: number }>;
  features: Array<{ name: string; events: number; users: number }>;
  funnel: Array<{ name: string; events: number; users: number }>;
  usage: Array<{ name: string; events: number }>;
  dailyContent: Array<{ date: string; views: number }>;
  events: Array<{ name: string; events: number; users: number }>;
  comparison: Array<{ metric: string; current: number; previous: number }>;
  absent: string[];
  notCollected: string[];
};

type Unavailable = { configured: false; missing: string[]; delayNote: string };

const labels: Record<string, string> = {
  onboarding_started: 'Kurulum başladı',
  guest_continued: 'Misafir devam etti',
  sign_up_started: 'Kayıt başladı',
  sign_up_completed: 'Kayıt tamamlandı',
  pregnancy_setup_completed: 'Gebelik kuruldu',
  onboarding_completed: 'Kurulum tamamlandı',
  community_opened: 'Forum',
  dhikr_session_started: 'Zikirmatik',
  spiritual_journey_opened: 'Manevi yolculuk',
  activeUsers: 'Aktif kullanıcı',
  sessions: 'Oturum',
  newUsers: 'Yeni kullanıcı',
};

export function AnalyticsPanel() {
  const [range, setRange] = useState<Range>(30);
  const [phase, setPhase] = useState<'loading' | 'ready' | 'empty' | 'denied' | 'error'>('loading');
  const [message, setMessage] = useState('');
  const [report, setReport] = useState<Dashboard | Unavailable | null>(null);
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    let cancelled = false;
    void load();
    async function load() {
      setPhase('loading');
      try {
        const session = await adminRequest<{ permissions: string[]; superAdmin?: boolean }>('/admin/access/session');
        if (!session.permissions.includes('analytics.view') && !session.superAdmin) {
          if (!cancelled) {
            setPhase('denied');
          }
          return;
        }
        const body = await adminRequest<Dashboard | Unavailable>(`/admin/analytics?range=${range}`);
        if (cancelled) {
          return;
        }
        setReport(body);
        setPhase(body.configured && isEmpty(body) ? 'empty' : 'ready');
      } catch (error) {
        if (!cancelled) {
          setMessage(describeAdminError(error));
          setPhase('error');
        }
      }
    }
    return () => {
      cancelled = true;
    };
  }, [range, attempt]);

  return (
    <section className="page">
      <header className="page-head">
        <div>
          <h1>Analitik</h1>
          <p className="lede">GA4 toplamları. Kişisel veri, arama metni ve gebelik tarihi yok.</p>
        </div>
        <div className="segment" role="group" aria-label="Tarih aralığı">
          {([7, 30, 90] as const).map((days) => (
            <button key={days} type="button" aria-pressed={range === days} onClick={() => setRange(days)}>
              {days} gün
            </button>
          ))}
        </div>
      </header>
      {phase === 'loading' ? <div className="stat-grid"><Skeleton lines={2} /><Skeleton lines={2} /><Skeleton lines={2} /><Skeleton lines={2} /></div> : null}
      {phase === 'denied' ? <ErrorState title="Yetki yok" message="Analitik raporunu görmek için analytics.view izni gerekir." /> : null}
      {phase === 'error' ? <ErrorState message={message} onRetry={() => setAttempt((value) => value + 1)} /> : null}
      {phase === 'empty' && report?.configured ? <Empty report={report} /> : null}
      {phase === 'ready' && report ? <Body report={report} /> : null}
    </section>
  );
}

function Body({ report }: { report: Dashboard | Unavailable }) {
  if (!report.configured) {
    return (
      <div className="empty">
        <h2>GA4 bağlı değil</h2>
        <p>{report.delayNote}</p>
        <p>Eksik yapılandırma: {report.missing.join(', ')}. Sayı üretilmedi.</p>
      </div>
    );
  }
  const maxTrend = Math.max(...report.trend.map((item) => item.activeUsers), 1);
  const maxUsage = Math.max(...report.usage.map((item) => item.events), 1);
  const maxFunnel = Math.max(...report.funnel.map((item) => item.events), 1);
  const maxDaily = Math.max(...report.dailyContent.map((item) => item.views), 1);
  return (
    <>
      <p className="lede">{report.delayNote} Önbellek {new Date(report.cachedUntil).toLocaleString('tr-TR')} kadar.</p>
      <div className="stat-grid">
        <StatCard label="Günlük aktif kullanıcı" value={count(report.summary.dau)} hint={report.summary.dauDate} />
        <StatCard label="Aylık aktif kullanıcı" value={count(report.summary.mau)} hint="Son 30 tam gün" />
        <StatCard label="Oturum" value={count(report.summary.sessions)} hint="Seçilen aralık" />
        <StatCard label="Ortalama etkileşim" value={duration(report.summary.averageEngagementSeconds)} hint="Aktif kullanıcı başına" />
        <StatCard label="Yeni kullanıcı" value={count(report.summary.newUsers)} hint="Seçilen aralık" />
        <StatCard label="Kayıt dönüşümü" value={rate(report.summary.signUpConversion)} hint="sign_up_completed / sign_up_started" />
      </div>
      <section className="panel">
        <h2>Aktif kullanıcı trendi</h2>
        <div className="chart-scroll">
          <div className="column-chart" aria-label="Aktif kullanıcı trendi">
            {report.trend.map((item) => (
              <span key={item.date} title={`${item.date}: ${item.activeUsers}`} style={{ height: `${Math.max(4, Math.round((item.activeUsers / maxTrend) * 100))}%` }} />
            ))}
          </div>
        </div>
      </section>
      <section className="panel">
        <h2>En çok ziyaret edilen ekranlar</h2>
        <Bars rows={report.screens.map((item) => ({ label: item.name, value: item.views }))} />
      </section>
      <section className="panel">
        <h2>En çok kullanılan özellikler</h2>
        <Bars rows={report.features.map((item) => ({ label: labels[item.name] ?? item.name, value: item.events }))} />
      </section>
      <section className="panel">
        <h2>Kurulum hunisi</h2>
        <Bars rows={report.funnel.map((item) => ({ label: labels[item.name] ?? item.name, value: item.events }))} max={maxFunnel} />
      </section>
      <section className="panel">
        <h2>Forum, Zikirmatik ve Manevi Yolculuk</h2>
        <Bars rows={report.usage.map((item) => ({ label: labels[item.name] ?? item.name, value: item.events }))} max={maxUsage} />
      </section>
      <section className="panel">
        <h2>Günlük içerik görüntülenme</h2>
        <div className="chart-scroll">
          <div className="column-chart" aria-label="Günlük içerik görüntülenme">
            {report.dailyContent.map((item) => (
              <span key={item.date} title={`${item.date}: ${item.views}`} style={{ height: `${Math.max(4, Math.round((item.views / maxDaily) * 100))}%` }} />
            ))}
          </div>
        </div>
        {report.dailyContent.length === 0 ? <p className="lede">Bu aralıkta daily_content_viewed yok.</p> : null}
      </section>
      <section className="panel">
        <h2>Ekranlar</h2>
        <Table headers={['Ekran', 'Görüntülenme', 'Tekil kullanıcı']} rows={report.screens.map((item) => [item.name, count(item.views), count(item.users)])} />
      </section>
      <section className="panel">
        <h2>Olaylar</h2>
        <Table headers={['Olay', 'Toplam', 'Kullanıcı']} rows={report.events.map((item) => [item.name, count(item.events), count(item.users)])} />
        {report.absent.length > 0 ? <p className="lede">Bu aralıkta görülmeyen olaylar: {report.absent.join(', ')}.</p> : null}
        <p className="lede">Uygulama göndermiyor: {report.notCollected.join(', ')}. Abonelik ekranı yok.</p>
      </section>
      <section className="panel">
        <h2>Önceki aralıkla karşılaştırma</h2>
        <Table headers={['Ölçü', 'Seçilen aralık', 'Önceki aralık']} rows={report.comparison.map((item) => [labels[item.metric] ?? item.metric, count(item.current), count(item.previous)])} />
      </section>
    </>
  );
}

function Empty({ report }: { report: Dashboard }) {
  return (
    <>
      <p className="lede">{report.delayNote}</p>
      <div className="empty">
        <h2>Bu aralıkta ölçüm yok</h2>
        <p>GA4 bağlı. Sıfırlar gerçek boş sonuç. Uygulamadaki kullanım ölçümü kapalı başlar; kullanıcı açmadan olay düşmez.</p>
      </div>
    </>
  );
}

function Bars({ rows, max }: { rows: Array<{ label: string; value: number }>; max?: number }) {
  const peak = max ?? Math.max(...rows.map((item) => item.value), 1);
  if (rows.length === 0) {
    return <p className="lede">Kayıt yok.</p>;
  }
  return (
    <div className="bars wide">
      {rows.map((item) => (
        <div className="bar-row" key={item.label}>
          <span>{item.label}</span>
          <span className="bar-track"><span className="bar bar-ok" style={{ width: `${Math.max(4, Math.round((item.value / peak) * 100))}%` }} /></span>
          <strong>{count(item.value)}</strong>
        </div>
      ))}
    </div>
  );
}

function Table({ headers, rows }: { headers: string[]; rows: string[][] }) {
  if (rows.length === 0) {
    return <p className="lede">Kayıt yok.</p>;
  }
  return (
    <div className="data-table-wrap">
      <table className="data">
        <thead><tr>{headers.map((header) => <th key={header}>{header}</th>)}</tr></thead>
        <tbody>
          {rows.map((row) => (
            <tr key={row.join('|')}>
              {row.map((cell, index) => <td key={`${headers[index]}-${index}`}>{cell}</td>)}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function isEmpty(report: Dashboard): boolean {
  return report.summary.sessions === 0 && report.summary.newUsers === 0 && report.events.length === 0 && report.screens.length === 0;
}

function count(value: number): string {
  return value.toLocaleString('tr-TR');
}

function rate(value: number | null): string {
  return value === null ? '—' : `${Math.round(value * 1000) / 10}%`;
}

function duration(seconds: number | null): string {
  if (seconds === null) {
    return '—';
  }
  const minutes = Math.floor(seconds / 60);
  const rest = seconds % 60;
  return minutes > 0 ? `${minutes} dk ${rest} sn` : `${rest} sn`;
}
