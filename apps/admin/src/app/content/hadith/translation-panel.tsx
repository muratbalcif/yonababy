'use client';

import { FormEvent, useEffect, useState } from 'react';
import { adminRequest, describeAdminError } from '@/features/content/content-api';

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
  summary?: {
    total: number;
    missing: number;
    translating: number;
    review: number;
    approved: number;
    failed: number;
  };
};

export function TranslationPanel({ canEdit }: { canEdit: boolean }) {
  const [card, setCard] = useState<TranslationCard | null>(null);
  const [message, setMessage] = useState('');
  const [watching, setWatching] = useState(false);

  async function pull() {
    const next = await adminRequest<TranslationCard>('/admin/quran/hadith/translation/status');
    setCard(next);
    setWatching(next.running);
  }

  useEffect(() => {
    void pull().catch((error) => setMessage(describeAdminError(error)));
  }, []);

  useEffect(() => {
    if (!watching) {
      return;
    }
    const timer = window.setInterval(() => {
      void pull().catch(() => undefined);
    }, 3000);
    return () => window.clearInterval(timer);
  }, [watching]);

  async function start(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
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
      setWatching(true);
      setMessage('Çeviri kuyruğa alındı.');
      await pull();
    } catch (error) {
      setMessage(describeAdminError(error));
    }
  }

  async function cancel() {
    if (!card?.jobId) {
      return;
    }
    try {
      await adminRequest(`/admin/quran/hadith/translation/${card.jobId}/cancel`, { method: 'POST' });
      setMessage('Çeviri durduruldu.');
      await pull();
    } catch (error) {
      setMessage(describeAdminError(error));
    }
  }

  const summary = card?.summary;
  const width = card && card.total > 0 ? Math.round((card.processed / card.total) * 100) : 0;
  return (
    <section className="stack">
      <h2>Türkçe çeviri</h2>
      <p>Toplam bekleyen: {card?.pending ?? summary?.missing ?? '—'} · İşlenen: {card?.processed ?? 0} · Çevrilen: {card?.translated ?? 0} · Hatalı: {card?.failed ?? 0} · Kalan: {card?.remaining ?? 0} · İş: {card?.status ?? '—'}</p>
      <p>Toplam hadis: {summary?.total ?? '—'} · Türkçesi yok: {summary?.missing ?? '—'} · Çevriliyor: {summary?.translating ?? '—'} · İnceleme bekliyor: {summary?.review ?? '—'} · Onaylanan: {summary?.approved ?? '—'} · Hatalı: {summary?.failed ?? '—'}</p>
      <p>İş: {card?.status ?? '—'} · {card?.processed ?? 0} / {card?.total ?? 0} · Çevrildi: {card?.translated ?? 0} · Yedek: {card?.fallback ?? 0} · Atlandı: {card?.skipped ?? 0} · Hata: {card?.failed ?? 0}</p>
      {card?.lastError ? <p>Son hata: {card.lastError}</p> : null}
      <div style={{ height: 8, background: '#eee' }}><div style={{ width: `${width}%`, height: 8, background: '#8C306D' }} /></div>
      <p>Kaynak dil: {card?.sourceLanguage ?? '—'} · Hedef dil: {card?.targetLanguage ?? '—'}</p>
      {card?.enabled ? null : <p>Hadis çevirisi kapalı. Google çeviri ayarı ve servis hesabı gerekli.</p>}
      {canEdit ? (
        <form className="stack" onSubmit={(event) => void start(event)}>
          <label>Adet
            <select name="limit" defaultValue="5">
              <option value="5">5</option>
              <option value="25">25</option>
              <option value="100">100</option>
              <option value="500">500</option>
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
          <label><input name="force" type="checkbox" /> Yeniden çevir</label>
          <label><input name="confirm" type="checkbox" /> Onaylı metni değiştirmeyi onaylıyorum</label>
          <button type="submit" disabled={!card?.enabled || card.running}>Çeviriyi başlat</button>
          <button type="button" onClick={() => void cancel()} disabled={!card?.running}>Çeviriyi durdur</button>
        </form>
      ) : null}
      {message ? <p>{message}</p> : null}
    </section>
  );
}
