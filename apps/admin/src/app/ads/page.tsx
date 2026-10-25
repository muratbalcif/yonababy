'use client';

import { FormEvent, useEffect, useState } from 'react';
import { adminRequest, describeAdminError } from '@/features/content/content-api';

type AdsSettings = {
  enabled: boolean;
  interstitialEvery: number;
  topicRewardedEvery: number;
  replyRewardedEvery: number;
  homeNativePosition: number;
  spiritualNativePosition: number;
  babyNativePosition: number;
  forumBannerEvery: number;
  sessionTimeout: number;
};

const fields: Array<{ key: keyof AdsSettings; label: string; hint: string; min: number; max: number }> = [
  { key: 'interstitialEvery', label: 'Geçiş sıklığı', hint: 'Kaç oturumda bir. 0 kapatır.', min: 0, max: 30 },
  { key: 'topicRewardedEvery', label: 'Konu ödüllü sıklığı', hint: 'Kaç konuda bir. 0 kapatır.', min: 0, max: 30 },
  { key: 'replyRewardedEvery', label: 'Cevap ödüllü sıklığı', hint: 'Kaç yanıtta bir. 0 kapatır.', min: 0, max: 30 },
  { key: 'homeNativePosition', label: 'Ana sayfa yerel sıra', hint: 'Kaçıncı içerik kartından sonra. 0 gizler.', min: 0, max: 30 },
  { key: 'spiritualNativePosition', label: 'Manevi yolculuk yerel sıra', hint: 'Kaçıncı içerik kartından sonra. 0 gizler.', min: 0, max: 30 },
  { key: 'babyNativePosition', label: 'Bebek gelişimi yerel sıra', hint: 'Kaçıncı içerik kartından sonra. 0 gizler.', min: 0, max: 30 },
  { key: 'forumBannerEvery', label: 'Forum banner sıklığı', hint: 'Kaç konuda bir. 0 kapatır.', min: 0, max: 30 },
  { key: 'sessionTimeout', label: 'Oturum zaman aşımı (saniye)', hint: '60 ile 3600 arası.', min: 60, max: 3600 },
];

export default function AdsSettingsPage() {
  const [settings, setSettings] = useState<AdsSettings | null>(null);
  const [canSave, setCanSave] = useState(false);
  const [notice, setNotice] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    void open();
  }, []);

  async function open() {
    setError('');
    try {
      const session = await adminRequest<{ superAdmin: boolean; permissions: string[] }>('/admin/access/session');
      const allowed = session.superAdmin || session.permissions.includes('content.view') || session.permissions.includes('content.publish');
      setCanSave(session.superAdmin || session.permissions.includes('content.publish'));
      if (!allowed) {
        setError('Bu sayfa için içerik yetkisi gerekir.');
        return;
      }
      setSettings(await adminRequest<AdsSettings>('/admin/ads/settings'));
    } catch (cause) {
      setError(describeAdminError(cause));
    }
  }

  function setNumber(key: keyof AdsSettings, value: string) {
    const parsed = Number(value);
    setSettings((current) => (current ? { ...current, [key]: Number.isFinite(parsed) ? parsed : current[key] } : current));
  }

  async function save(event: FormEvent) {
    event.preventDefault();
    if (!settings || !canSave) {
      return;
    }
    setNotice('');
    setError('');
    try {
      setSettings(await adminRequest<AdsSettings>('/admin/ads/settings', {
        method: 'PUT',
        body: JSON.stringify(settings),
      }));
      setNotice('Reklam ayarları kaydedildi.');
    } catch (cause) {
      setError(describeAdminError(cause));
    }
  }

  if (error && !settings) {
    return <section className="page"><p className="lede">{error}</p></section>;
  }
  if (!settings) {
    return <section className="page"><p className="lede">Reklam ayarları yükleniyor.</p></section>;
  }

  return (
    <section className="page">
      <header className="page-head">
        <div>
          <h1>Reklamlar</h1>
          <p className="lede">Android ve iOS aynı yerleşimi okur. Premium, yaş ve onay kapısı burada kapanmaz.</p>
        </div>
      </header>
      <form className="panel" onSubmit={save}>
        <label className="field">
          <span>Reklamlar aktif</span>
          <input
            type="checkbox"
            checked={settings.enabled}
            onChange={(event) => setSettings({ ...settings, enabled: event.target.checked })}
          />
        </label>
        {fields.map((field) => (
          <label className="field" key={field.key}>
            <span>{field.label}</span>
            <input
              type="number"
              min={field.min}
              max={field.max}
              step={1}
              value={settings[field.key] as number}
              onChange={(event) => setNumber(field.key, event.target.value)}
            />
            <small>{field.hint}</small>
          </label>
        ))}
        {notice ? <p className="lede">{notice}</p> : null}
        {error ? <p className="lede">{error}</p> : null}
        <button className="primary" type="submit" disabled={!canSave}>Kaydet</button>
      </form>
    </section>
  );
}
