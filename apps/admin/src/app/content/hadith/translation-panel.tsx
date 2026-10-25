'use client';

import { FormEvent, useEffect, useRef, useState } from 'react';
import { adminRequest, describeAdminError } from '@/features/content/content-api';
import { formatCount, languageLabel, type TranslationSummary } from './model';

type TranslationCard = {
  enabled: boolean;
  sourceLanguage?: string;
  targetLanguage?: string;
  running: boolean;
  status: string;
  jobId: string | null;
  total: number;
  processed: number;
  translated: number;
  fallback?: number;
  skipped: number;
  failed: number;
  remaining?: number;
  pending?: number;
  lastError?: string | null;
  approved: number;
  summary?: TranslationSummary;
};

export function TranslationPanel({
  canEdit,
  canApprove,
  refreshKey,
  onSummary,
  onSettled,
}: {
  canEdit: boolean;
  canApprove: boolean;
  refreshKey: number;
  onSummary: (summary: TranslationSummary | null) => void;
  onSettled: () => void;
}) {
  const [card, setCard] = useState<TranslationCard | null>(null);
  const [message, setMessage] = useState('');
  const [tone, setTone] = useState<'ok' | 'bad' | ''>('');
  const [watching, setWatching] = useState(false);
  const [approving, setApproving] = useState(false);
  const [resetting, setResetting] = useState(false);
  const [open, setOpen] = useState(false);
  const limitRef = useRef<HTMLSelectElement>(null);
  const onSummaryRef = useRef(onSummary);
  const onSettledRef = useRef(onSettled);
  const wasRunning = useRef(false);
  useEffect(() => {
    onSummaryRef.current = onSummary;
    onSettledRef.current = onSettled;
  });

  function apply(next: TranslationCard) {
    setCard(next);
    setWatching(next.running);
    onSummaryRef.current(next.summary ?? null);
    if (next.running) {
      wasRunning.current = true;
      return;
    }
    if (wasRunning.current) {
      wasRunning.current = false;
      onSettledRef.current();
    }
  }

  useEffect(() => {
    let cancelled = false;
    void adminRequest<TranslationCard>('/admin/quran/hadith/translation/status').then((next) => {
      if (!cancelled) {
        apply(next);
      }
    }).catch((error: unknown) => {
      if (!cancelled) {
        setTone('bad');
        setMessage(describeAdminError(error));
      }
    });
    return () => {
      cancelled = true;
    };
  }, [refreshKey]);

  useEffect(() => {
    if (!watching) {
      return;
    }
    const timer = window.setInterval(() => {
      void adminRequest<TranslationCard>('/admin/quran/hadith/translation/status').then((next) => {
        apply(next);
      }).catch(() => undefined);
    }, 3000);
    return () => window.clearInterval(timer);
  }, [watching]);

  async function start(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    setTone('');
    setMessage('Çeviri başlatılıyor…');
    try {
      await adminRequest('/admin/quran/hadith/translation/sync', {
        method: 'POST',
        body: JSON.stringify({
          limit: Number(form.get('limit') ?? 5),
          batchSize: Number(form.get('batchSize') ?? 50),
          concurrency: 1,
          force: form.get('force') === 'on',
          confirm: form.get('confirm') === 'on',
        }),
      });
      setTone('ok');
      setMessage('Çeviri kuyruğa alındı.');
      setWatching(true);
      const next = await adminRequest<TranslationCard>('/admin/quran/hadith/translation/status');
      apply(next);
    } catch (error) {
      setTone('bad');
      setMessage(describeAdminError(error));
    }
  }

  async function retryFailed() {
    const failed = card?.summary?.failed ?? 0;
    if (failed < 1 || resetting || card?.running) {
      return;
    }
    setResetting(true);
    setTone('');
    setMessage('Başarısız çeviriler yeniden kuyruğa alınıyor…');
    try {
      const result = await adminRequest<{ success: boolean; reset: number }>('/admin/quran/hadith/translation/retry-failed', { method: 'POST' });
      if (limitRef.current) {
        limitRef.current.value = '1000';
      }
      setTone('ok');
      setMessage(`${result.reset} başarısız kayıt yeniden denenebilir. Adet 1000. Çeviriyi başlatın.`);
      const next = await adminRequest<TranslationCard>('/admin/quran/hadith/translation/status');
      apply(next);
    } catch (error) {
      setTone('bad');
      setMessage(describeAdminError(error));
    } finally {
      setResetting(false);
    }
  }

  async function approveAll() {
    const waiting = card?.summary?.review ?? 0;
    if (waiting < 1 || approving) {
      return;
    }
    const confirmed = window.confirm(`${waiting} inceleme bekleyen çeviri onaylanacak. Doğrulama ve yayın açılmaz.`);
    if (!confirmed) {
      return;
    }
    setApproving(true);
    setTone('');
    setMessage('Çeviriler onaylanıyor…');
    try {
      const result = await adminRequest<{ approved: number }>('/admin/quran/hadith/translation/approve', { method: 'POST' });
      setTone('ok');
      setMessage(`${result.approved} çeviri onaylandı.`);
      const next = await adminRequest<TranslationCard>('/admin/quran/hadith/translation/status');
      apply(next);
      onSettledRef.current();
    } catch (error) {
      setTone('bad');
      setMessage(describeAdminError(error));
    } finally {
      setApproving(false);
    }
  }

  async function cancel() {
    if (!card?.jobId) {
      return;
    }
    try {
      await adminRequest(`/admin/quran/hadith/translation/${card.jobId}/cancel`, { method: 'POST' });
      setTone('ok');
      setMessage('Çeviri durduruldu.');
      const next = await adminRequest<TranslationCard>('/admin/quran/hadith/translation/status');
      apply(next);
    } catch (error) {
      setTone('bad');
      setMessage(describeAdminError(error));
    }
  }

  const summary = card?.summary;
  const jobWidth = card && card.total > 0 ? Math.min(100, Math.round((card.processed / card.total) * 100)) : 0;
  const covered = Math.max(0, (summary?.total ?? 0) - (summary?.missing ?? 0));
  const coveredWidth = summary && summary.total > 0 ? Math.min(100, Math.round((covered / summary.total) * 100)) : 0;
  const running = Boolean(card?.running);
  const summaryLine = `${formatCount(summary?.total)} hadis · ${formatCount(summary?.review)} inceleme bekliyor · ${formatCount(summary?.approved)} onaylandı · ${formatCount(summary?.failed)} hatalı${running ? ' · çevriliyor' : ''}`;
  return (
    <section className={open ? 'hadith-card' : 'hadith-card is-collapsed'}>
      <div className="hadith-card-head">
        <h2>Türkçe Çeviri</h2>
        {open ? null : <p className="hadith-summary-line">{summaryLine}</p>}
        <button type="button" aria-expanded={open} aria-controls="hadith-translation-body" onClick={() => setOpen((value) => !value)}>
          {open ? 'Kapat' : 'Aç'}
        </button>
      </div>
      <div id="hadith-translation-body" className="hadith-fold" hidden={!open}>
      <p className="hadith-summary-line">{summaryLine}</p>
      <div className="hadith-progress">
        <div className="progress" aria-hidden="true"><span style={{ width: `${running ? jobWidth : coveredWidth}%` }} /></div>
        <p>{running ? `${formatCount(card?.processed ?? 0)} / ${formatCount(card?.total ?? 0)}` : `${formatCount(covered)} / ${formatCount(summary?.total)}`}</p>
      </div>
      {running ? (
        <p className="hadith-meta">İşlenen {formatCount(card?.processed ?? 0)} / {formatCount(card?.total ?? 0)} · Çevrildi {formatCount(card?.translated ?? 0)} · Hatalı {formatCount(card?.failed ?? 0)} · Kalan {formatCount(card?.remaining ?? 0)}</p>
      ) : null}
      <p className="hadith-meta">Kaynak dil: {languageLabel(card?.sourceLanguage)} · Hedef dil: {languageLabel(card?.targetLanguage)}</p>
      {card?.lastError ? <p className="status-error">{card.lastError}</p> : null}
      {card && !card.enabled ? <p>Hadis çevirisi kapalı. Google çeviri ayarı ve servis hesabı gerekli.</p> : null}
      {message ? <p className={tone === 'bad' ? 'badge badge-bad' : tone === 'ok' ? 'badge badge-ok' : 'badge'}>{message}</p> : null}
      {canEdit ? (
        <form className="hadith-toolbar" onSubmit={(event) => void start(event)}>
          <label>Adet
            <select ref={limitRef} name="limit" defaultValue="5">
              <option value="5">5</option>
              <option value="25">25</option>
              <option value="100">100</option>
              <option value="500">500</option>
              <option value="1000">1000</option>
            </select>
          </label>
          <label>Parti
            <select name="batchSize" defaultValue="50">
              <option value="10">10</option>
              <option value="25">25</option>
              <option value="50">50</option>
              <option value="100">100</option>
            </select>
          </label>
          <label className="choice"><input name="force" type="checkbox" /> Yeniden çevir</label>
          <label className="choice"><input name="confirm" type="checkbox" /> Onaylı metni değiştirmeyi onaylıyorum</label>
          <button type="submit" disabled={!card?.enabled || running}>Çeviriyi Başlat</button>
          <button type="button" onClick={() => void cancel()} disabled={!running}>Çeviriyi Durdur</button>
          <button type="button" onClick={() => void retryFailed()} disabled={resetting || running || (summary?.failed ?? 0) < 1}>Başarısızları Yeniden Dene</button>
        </form>
      ) : null}
      {canApprove ? (
        <button type="button" onClick={() => void approveAll()} disabled={approving || (summary?.review ?? 0) < 1}>Çevirilerin hepsini onayla</button>
      ) : null}
      </div>
    </section>
  );
}
