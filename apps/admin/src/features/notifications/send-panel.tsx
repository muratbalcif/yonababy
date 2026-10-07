'use client';

import { useState, type FormEvent } from 'react';
import { Modal } from '@/components/ui/modal';
import { useToast } from '@/components/ui/toast';
import { adminRequest, describeAdminError } from '@/features/content/content-api';
import { noticeTypeLabels, noticeTypes } from '@/features/notifications/labels';

type Result = {
  targetDevices: number;
  accepted: number;
  retrying: number;
  failed: number;
  skipped: number;
  invalidTokens: number;
  temporaryErrors: number;
  permanentErrors: number;
  idempotent: boolean;
  errors?: { code: string; count: number }[];
};

const links = ['nur://home', 'nur://notifications', 'nur://subscription', 'nur://profile', 'nur://profile/security'];

export function SendPanel({ deviceIds, activeDevices }: { deviceIds: string[]; activeDevices: number | null }) {
  const toast = useToast();
  const [type, setType] = useState('DAILY_CONTENT');
  const [title, setTitle] = useState('');
  const [body, setBody] = useState('');
  const [deepLink, setDeepLink] = useState('nur://home');
  const [referenceId, setReferenceId] = useState('');
  const [audience, setAudience] = useState(deviceIds.length > 0 ? 'selected' : 'user');
  const [userId, setUserId] = useState('');
  const [platform, setPlatform] = useState<'ANDROID' | 'IOS'>('ANDROID');
  const [confirm, setConfirm] = useState(false);
  const [key, setKey] = useState(() => crypto.randomUUID());
  const [message, setMessage] = useState('');
  const [result, setResult] = useState<Result | null>(null);
  const [pending, setPending] = useState(false);
  const clock = new Date().toLocaleTimeString('tr-TR', { hour: '2-digit', minute: '2-digit' });

  async function submit(event?: FormEvent) {
    event?.preventDefault();
    setMessage('');
    if (!deepLink.startsWith('nur://')) {
      setMessage('Bağlantı nur:// ile başlamalıdır.');
      return;
    }
    if (audience === 'all' && !confirm) {
      setConfirm(true);
      return;
    }
    const target = buildTarget(audience, deviceIds, userId.trim(), platform);
    if (!target) {
      setMessage(audience === 'selected' ? 'Önce cihaz seçin.' : 'Kullanıcı kimliği gerekli.');
      return;
    }
    setPending(true);
    try {
      const sent = await adminRequest<Result>('/admin/notifications/send', {
        method: 'POST',
        headers: { 'Idempotency-Key': key },
        body: JSON.stringify({
          type,
          title: title.trim(),
          body: body.trim(),
          deepLink: deepLink.trim(),
          referenceId: referenceId.trim() || undefined,
          confirmAllActive: audience === 'all',
          target,
        }),
      });
      setResult(sent);
      setConfirm(false);
      setKey(crypto.randomUUID());
      toast('success', 'Bildirim gönderildi');
      if (sent.retrying > 0) {
        toast('warning', `${sent.retrying} gönderim yeniden denenecek`);
      }
    } catch (error) {
      setMessage(describeAdminError(error));
      toast('error', 'Bildirim gönderilemedi');
    } finally {
      setPending(false);
    }
  }

  return (
    <section className="composer">
      <form className="panel composer-form" onSubmit={(event) => void submit(event)}>
        <h1>Bildirim oluştur</h1>
        <label className="field">Tür
          <select value={type} onChange={(event) => setType(event.target.value)}>
            {noticeTypes.map((item) => <option key={item} value={item}>{noticeTypeLabels[item]}</option>)}
          </select>
        </label>
        <label className="field">Başlık <input value={title} maxLength={120} onChange={(event) => setTitle(event.target.value)} required /></label>
        <label className="field">Mesaj <textarea value={body} maxLength={500} onChange={(event) => setBody(event.target.value)} required /></label>
        <label className="field">Derin bağlantı
          <select value={links.includes(deepLink) ? deepLink : 'custom'} onChange={(event) => { if (event.target.value !== 'custom') setDeepLink(event.target.value); }}>
            {links.map((item) => <option key={item} value={item}>{item}</option>)}
            <option value="custom">Başka nur:// yolu</option>
          </select>
        </label>
        <label className="field">Bağlantı <input value={deepLink} onChange={(event) => setDeepLink(event.target.value)} /></label>
        <label className="field">Referans <input value={referenceId} maxLength={120} onChange={(event) => setReferenceId(event.target.value)} /></label>
        <fieldset className="target-set">
          <legend>Hedef</legend>
          {[
            ['user', 'Kullanıcı'],
            ['selected', `Seçilen cihazlar (${deviceIds.length})`],
            ['platform', 'Platform'],
            ['all', 'Tüm aktif cihazlar'],
          ].map(([value, label]) => (
            <label key={value} className="choice">
              <input type="radio" name="audience" checked={audience === value} onChange={() => setAudience(value)} />
              {label}
            </label>
          ))}
        </fieldset>
        {audience === 'user' ? <label className="field">Kullanıcı kimliği <input value={userId} onChange={(event) => setUserId(event.target.value)} /></label> : null}
        {audience === 'platform' ? (
          <label className="field">Platform
            <select value={platform} onChange={(event) => setPlatform(event.target.value as 'ANDROID' | 'IOS')}>
              <option value="ANDROID">Android</option>
              <option value="IOS">iOS</option>
            </select>
          </label>
        ) : null}
        {message ? <p className="danger" role="alert">{message}</p> : null}
        <button type="submit" className="primary" disabled={pending}>{pending ? 'Gönderiliyor…' : audience === 'all' ? 'Tüm aktif cihazlara gönder' : 'Gönder'}</button>
      </form>
      <aside className="preview-card" aria-live="polite">
        <p className="preview-kicker">Önizleme</p>
        <div className="notice-card">
          <p className="notice-brand">NUR</p>
          <h3>{title.trim() || 'Başlık'}</h3>
          <p>{body.trim() || 'Mesaj burada görünecek.'}</p>
          <time>{clock}</time>
        </div>
        <p className="lede">{noticeTypeLabels[type]} · {deepLink}</p>
      </aside>
      <Modal open={confirm} title="Tüm aktif cihazlar" onClose={() => setConfirm(false)}>
        <p>{activeDevices === null ? 'Aktif cihaz sayısı alınamadı.' : `${activeDevices.toLocaleString('tr-TR')} cihaz bu bildirimi alacak.`}</p>
        <p>Bu işlem geri alınamaz. FCM kabulü kesin teslim değildir.</p>
        <p className="save-row">
          <button type="button" onClick={() => setConfirm(false)}>Vazgeç</button>
          <button type="button" className="primary" disabled={pending || activeDevices === null} onClick={() => void submit()}>
            {activeDevices === null ? 'Gönder' : `${activeDevices.toLocaleString('tr-TR')} cihaza gönder`}
          </button>
        </p>
      </Modal>
      {result ? (
        <section className="panel result-card">
          <h2>Gönderim sonucu</h2>
          <div className="stat-grid">
            <p><span>Hedef</span><strong>{result.targetDevices}</strong></p>
            <p><span>FCM kabul etti</span><strong>{result.accepted}</strong></p>
            <p><span>Yeniden denenecek</span><strong>{result.retrying}</strong></p>
            <p><span>Başarısız</span><strong>{result.failed}</strong></p>
          </div>
          <p className="lede">Atlanan {result.skipped}. Geçersiz jeton {result.invalidTokens}. Geçici hata {result.temporaryErrors}. Kalıcı hata {result.permanentErrors}.</p>
          {result.errors && result.errors.length > 0 ? (
            <ul className="quiet-list">
              {result.errors.map((item) => <li key={item.code}>{item.code} · {item.count}</li>)}
            </ul>
          ) : null}
          {result.idempotent ? <p>Aynı istek yeniden işlendi.</p> : null}
        </section>
      ) : null}
    </section>
  );
}

function buildTarget(audience: string, deviceIds: string[], userId: string, platform: 'ANDROID' | 'IOS') {
  if (audience === 'selected') {
    if (deviceIds.length === 1) return { type: 'DEVICE', deviceId: deviceIds[0] };
    if (deviceIds.length > 1) return { type: 'SELECTED_DEVICES', deviceIds };
    return null;
  }
  if (audience === 'user') return userId ? { type: 'USER', userId } : null;
  if (audience === 'platform') return { type: 'PLATFORM', platform };
  return { type: 'ALL_ACTIVE' };
}
