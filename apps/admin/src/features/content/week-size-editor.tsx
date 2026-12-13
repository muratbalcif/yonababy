'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  WEEK_SIZE_MEASUREMENT_LABELS,
  WEEK_SIZE_MEASUREMENTS,
  canEditStatus,
  type EditorialStatus,
  type StaffPermission,
  type WeekSizeMeasurement,
} from '@yonababy/shared';
import { adminRequest, describeAdminError, statusLabel } from './content-api';

type Size = {
  status: EditorialStatus;
  version: number;
  comparisonName: string;
  lengthValue: number | null;
  lengthMeasurementType: WeekSizeMeasurement | null;
  weightValue: number | null;
  sourceName: string;
  sourceUrl: string;
  accessedOn: string | null;
};

type SizeDetail = {
  week: number;
  current: Size | null;
  published: Size | null;
  events: Array<{ id: string; note: string | null; createdAt: string }>;
  referenceSource: { name: string; url: string } | null;
};

/** Haftanın ortalama boy ve ağırlığı. Gelişim metninden ayrı kaydedilir ve ayrı yayımlanır. */
export function WeekSizeEditor({ week, permissions }: { week: number; permissions: StaffPermission[] }) {
  const [detail, setDetail] = useState<SizeDetail | null>(null);
  const [form, setForm] = useState({
    comparisonName: '', length: '', measurement: 'crown_rump' as WeekSizeMeasurement, weight: '', sourceName: '', sourceUrl: '', accessedOn: '',
  });
  const [note, setNote] = useState('');
  const [pending, setPending] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState(false);
  const path = `/admin/content/week-sizes/${week}`;

  const load = useCallback(async () => {
    const next = await adminRequest<SizeDetail>(path);
    const size = next.current;
    setDetail(next);
    setForm({
      comparisonName: size?.comparisonName ?? '',
      length: size?.lengthValue?.toString() ?? '',
      measurement: size?.lengthMeasurementType ?? (week < 20 ? 'crown_rump' : 'crown_heel'),
      weight: size?.weightValue?.toString() ?? '',
      sourceName: size?.sourceName || next.referenceSource?.name || '',
      sourceUrl: size?.sourceUrl || next.referenceSource?.url || '',
      accessedOn: size?.accessedOn ?? '',
    });
  }, [path, week]);

  useEffect(() => {
    let cancelled = false;
    void Promise.resolve().then(load).catch((caught: unknown) => {
      if (!cancelled) {
        setError(true);
        setMessage(describeAdminError(caught));
      }
    });
    return () => {
      cancelled = true;
    };
  }, [load]);

  const status = detail?.current?.status ?? null;
  const canEdit = detail !== null && permissions.includes('content.edit') && (status === null || status === 'published' || canEditStatus(status));

  async function run(action: () => Promise<unknown>, success: string, confirmText?: string) {
    if (confirmText && !window.confirm(confirmText)) {
      return;
    }
    setPending(true);
    setError(false);
    setMessage('');
    try {
      await action();
      await load();
      setMessage(success);
    } catch (caught: unknown) {
      setError(true);
      setMessage(describeAdminError(caught));
    } finally {
      setPending(false);
    }
  }

  function save() {
    return adminRequest(path, {
      method: 'PUT',
      body: JSON.stringify({
        comparisonName: form.comparisonName,
        lengthValue: form.length === '' ? null : Number(form.length),
        lengthMeasurementType: form.measurement,
        weightValue: form.weight === '' ? null : Number(form.weight),
        sourceName: form.sourceName,
        sourceUrl: form.sourceUrl,
        accessedOn: form.accessedOn || null,
      }),
    });
  }

  const post = (action: string, body?: unknown) =>
    adminRequest(`${path}/${action}`, { method: 'POST', body: body ? JSON.stringify(body) : undefined });
  const set = (patch: Partial<typeof form>) => setForm((current) => ({ ...current, ...patch }));
  const published = detail?.published;

  return (
    <section className="stack" id="boy-kilo">
      <h2>Boy ve ağırlık</h2>
      <p>
        Durum: {statusLabel(status, !detail?.current)}
        {published ? ` · Yayında: ${published.lengthValue} cm${published.weightValue === null ? '' : `, ${published.weightValue} g`}` : ' · Yayında ölçü yok'}
      </p>
      <p>Bu ölçüler gelişim metninden ayrı kaydedilir. Uygulamada ancak buradan yayımlanınca görünür.</p>
      <label>Boy (cm)<input type="number" min="0.01" max="100" step="0.01" value={form.length} disabled={!canEdit} onChange={(event) => set({ length: event.target.value })} /></label>
      <label>
        Boy ölçüm türü
        <select value={form.measurement} disabled={!canEdit} onChange={(event) => set({ measurement: event.target.value as WeekSizeMeasurement })}>
          {WEEK_SIZE_MEASUREMENTS.map((type) => (
            <option key={type} value={type}>{WEEK_SIZE_MEASUREMENT_LABELS[type]}</option>
          ))}
        </select>
      </label>
      <label>Ağırlık (gram, isteğe bağlı)<input type="number" min="0.01" max="10000" step="0.01" value={form.weight} disabled={!canEdit} onChange={(event) => set({ weight: event.target.value })} /></label>
      <label>Benzetme (ör. Üzüm)<input maxLength={120} value={form.comparisonName} disabled={!canEdit} onChange={(event) => set({ comparisonName: event.target.value })} /></label>
      <label>Ölçü kaynağının adı<input maxLength={200} value={form.sourceName} disabled={!canEdit} onChange={(event) => set({ sourceName: event.target.value })} /></label>
      <label>Ölçü kaynağının adresi<input type="url" maxLength={500} value={form.sourceUrl} disabled={!canEdit} onChange={(event) => set({ sourceUrl: event.target.value })} /></label>
      <label>Değerleri kaynakla karşılaştırdığın tarih<input type="date" value={form.accessedOn} disabled={!canEdit} onChange={(event) => set({ accessedOn: event.target.value })} /></label>
      <div className="toolbar">
        {canEdit ? <button type="button" disabled={pending} onClick={() => void run(save, 'Boy ve ağırlık taslağı kaydedildi.')}>Boy/ağırlık taslağını kaydet</button> : null}
        {canEdit ? <button type="button" disabled={pending} onClick={() => void run(async () => { await save(); await post('submit'); }, 'Boy ve ağırlık incelemeye gönderildi.')}>Boy/ağırlığı incelemeye gönder</button> : null}
        {permissions.includes('content.review') && status === 'review_requested' ? (
          <button type="button" disabled={pending} onClick={() => void run(() => post('review'), 'Ölçü incelemesi başladı.')}>Boy/ağırlığı incelemeye al</button>
        ) : null}
        {permissions.includes('content.approve') && status === 'in_review' ? (
          <button type="button" disabled={pending} onClick={() => void run(() => post('approve'), 'Boy ve ağırlık onaylandı.')}>Boy/ağırlığı onayla</button>
        ) : null}
        {permissions.includes('content.publish') && status === 'approved' ? (
          <button type="button" disabled={pending} onClick={() => void run(() => post('publish'), 'Boy ve ağırlık yayımlandı.', 'Bu ölçüler mobil uygulamada görünecek. Yayımlansın mı?')}>Boy/ağırlığı yayımla</button>
        ) : null}
        {permissions.includes('content.archive') && status ? (
          <button type="button" disabled={pending} onClick={() => void run(() => post('archive'), 'Ölçü arşivlendi.', status === 'published' ? 'Bu ölçü uygulamadan kalkacak. Arşivlensin mi?' : 'Bu ölçü sürümü arşivlensin mi?')}>Boy/ağırlığı arşivle</button>
        ) : null}
      </div>
      {permissions.includes('content.review') && status === 'in_review' ? (
        <label>
          Boy/ağırlık revizyon notu
          <textarea value={note} onChange={(event) => setNote(event.target.value)} />
          <button type="button" disabled={pending || !note.trim()} onClick={() => void run(async () => { await post('revision', { note }); setNote(''); }, 'Ölçü için revizyon istendi.')}>Boy/ağırlık revizyonu iste</button>
        </label>
      ) : null}
      {message ? <p role="status" className={error ? 'status status-error' : 'status'}>{message}</p> : null}
      {detail && detail.events.length > 0 ? (
        <details>
          <summary>Boy/ağırlık kayıt geçmişi</summary>
          <ul>{detail.events.map((event) => <li key={event.id}>{new Date(event.createdAt).toLocaleString('tr-TR')} — {event.note}</li>)}</ul>
        </details>
      ) : null}
    </section>
  );
}
