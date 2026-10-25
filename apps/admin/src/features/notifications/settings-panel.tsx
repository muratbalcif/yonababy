'use client';

import { useState, type FormEvent } from 'react';
import { noticeTypeLabels } from '@/features/notifications/labels';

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

export function SettingsPanel({
  runtime,
  types,
  onChange,
  onSave,
  onType,
}: {
  runtime: Runtime;
  types: Array<{ type: string; enabled: boolean }>;
  onChange: (next: Runtime) => void;
  onSave: (event: FormEvent) => Promise<void>;
  onType: (type: string, enabled: boolean) => Promise<void>;
}) {
  const [saving, setSaving] = useState(false);
  const [saved, setSaved] = useState(false);
  const [failed, setFailed] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setSaving(true);
    setSaved(false);
    setFailed(false);
    try {
      await onSave(event);
      setSaved(true);
    } catch {
      setFailed(true);
    } finally {
      setSaving(false);
    }
  }

  return (
    <form className="settings" onSubmit={(event) => void submit(event)}>
      <header className="page-head"><div><h1>Bildirim ayarları</h1><p className="lede">Deneme sınırı ve sessiz saat buradan değişir. Geçersiz jeton kuralı değişmez.</p></div></header>
      <section className="panel">
        <h2>Genel</h2>
        <Switch label="Anlık bildirim" checked={runtime.pushEnabled} onChange={(checked) => onChange({ ...runtime, pushEnabled: checked })} />
        <Switch label="Yeniden deneme" checked={runtime.retryEnabled} onChange={(checked) => onChange({ ...runtime, retryEnabled: checked })} />
        <label className="field">En fazla deneme
          <input type="number" min={1} max={5} value={runtime.maxAttempts} onChange={(event) => onChange({ ...runtime, maxAttempts: Number(event.target.value) })} />
        </label>
      </section>
      <section className="panel">
        <h2>Yeniden deneme</h2>
        <label className="field">İlk deneme
          <span className="with-suffix"><input type="number" min={1} max={1440} value={runtime.retryDelayFirstMinutes} onChange={(event) => onChange({ ...runtime, retryDelayFirstMinutes: Number(event.target.value) })} /> <span>dk</span></span>
        </label>
        <label className="field">İkinci deneme
          <span className="with-suffix"><input type="number" min={1} max={1440} value={runtime.retryDelaySecondMinutes} onChange={(event) => onChange({ ...runtime, retryDelaySecondMinutes: Number(event.target.value) })} /> <span>dk</span></span>
        </label>
      </section>
      <section className="panel">
        <h2>Sessiz saat</h2>
        <Switch label="Sessiz saat" checked={runtime.quietHoursEnabled} onChange={(checked) => onChange({ ...runtime, quietHoursEnabled: checked })} />
        <label className="field">Başlangıç <input value={runtime.quietHoursStart} onChange={(event) => onChange({ ...runtime, quietHoursStart: event.target.value })} /></label>
        <label className="field">Bitiş <input value={runtime.quietHoursEnd} onChange={(event) => onChange({ ...runtime, quietHoursEnd: event.target.value })} /></label>
        <Switch label="Güvenlik sessiz saati aşar" checked={runtime.securityBypassQuietHours} onChange={(checked) => onChange({ ...runtime, securityBypassQuietHours: checked })} />
        <Switch label="Hesap sessiz saati aşar" checked={runtime.accountBypassQuietHours} onChange={(checked) => onChange({ ...runtime, accountBypassQuietHours: checked })} />
      </section>
      <section className="panel">
        <h2>Eş hatırlatması</h2>
        <label className="field">İlk kurulumdan sonra
          <span className="with-suffix"><input type="number" min={1} max={168} value={runtime.spouseInviteDelayHours} onChange={(event) => onChange({ ...runtime, spouseInviteDelayHours: Number(event.target.value) })} /> <span>saat</span></span>
        </label>
      </section>
      <section className="panel">
        <h2>Türler</h2>
        {types.map((item) => (
          <Switch key={item.type} label={noticeTypeLabels[item.type] ?? item.type} checked={item.enabled} onChange={(checked) => { void onType(item.type, checked).catch(() => setFailed(true)); }} />
        ))}
      </section>
      <p className="save-row">
        <button type="submit" className="primary" disabled={saving}>{saving ? 'Kaydediliyor…' : 'Kaydet'}</button>
        {saved ? <span role="status">Kaydedildi</span> : null}
        {failed ? <span className="danger" role="alert">Değişiklik kaydedilemedi</span> : null}
      </p>
    </form>
  );
}

function Switch({ label, checked, onChange }: { label: string; checked: boolean; onChange: (checked: boolean) => void }) {
  return (
    <div className="switch-row">
      <span>{label}</span>
      <button type="button" className={checked ? 'switch is-on' : 'switch'} role="switch" aria-checked={checked} aria-label={label} onClick={() => onChange(!checked)}>
        <span />
      </button>
    </div>
  );
}
