'use client';

import Link from 'next/link';
import { useParams } from 'next/navigation';
import { useEffect, useState } from 'react';
import {
  SOURCE_TYPE_LABELS,
  SOURCE_TYPES,
  canEditStatus,
  type EditorialContent,
  type EditorialSource,
  type SourceType,
  type StaffPermission,
} from '@yonababy/shared';
import { fetchAccess, fetchWeek, postWeek, readAdminToken, saveWeek, statusLabel, type WeekDetail } from './content-api';
import { WeekSizeEditor } from './week-size-editor';

type DraftSource = Omit<EditorialSource, 'id'> & { id?: string };

const emptySource = (): DraftSource => ({
  title: '',
  organization: '',
  url: '',
  publishedOn: '',
  accessedOn: '',
  sourceType: 'health_organization',
  note: '',
});

export function WeekEditor() {
  const params = useParams<{ week: string }>();
  const week = Number(params.week);
  const [permissions, setPermissions] = useState<StaffPermission[]>([]);
  const [detail, setDetail] = useState<WeekDetail | null>(null);
  const [title, setTitle] = useState('');
  const [summary, setSummary] = useState('');
  const [baby, setBaby] = useState('');
  const [mother, setMother] = useState('');
  const [notes, setNotes] = useState('');
  const [sources, setSources] = useState<DraftSource[]>([]);
  const [comment, setComment] = useState('');
  const [preview, setPreview] = useState(false);
  const [pending, setPending] = useState(false);
  const [message, setMessage] = useState('Yükleniyor…');
  const [error, setError] = useState(false);

  function apply(next: WeekDetail) {
    const current = next.current;
    setTitle(current?.title ?? '');
    setSummary(current?.summary ?? '');
    setBaby(current?.babyDevelopment ?? '');
    setMother(current?.motherChanges ?? '');
    setNotes(current?.notes ?? '');
    setSources(current?.sources.map((source) => ({ ...source, publishedOn: source.publishedOn ?? '' })) ?? []);
  }

  useEffect(() => {
    let cancelled = false;
    void Promise.resolve().then(() => {
      if (cancelled) {
        return;
      }
      if (!readAdminToken()) {
        setError(true);
        setMessage('Önce yönetim girişi yapın.');
        return;
      }
      void load(week, setDetail, apply, setPermissions, setMessage, setError);
    });
    return () => {
      cancelled = true;
    };
  }, [week]);

  const status = detail?.current?.status ?? null;
  const locked = status === 'review_requested' || status === 'in_review' || status === 'approved';
  const canEdit = permissions.includes('content.edit') && !locked;
  const payload = {
    title,
    summary,
    babyDevelopment: baby,
    motherChanges: mother,
    notes,
    sources: sources.map((source) => ({
      ...source,
      publishedOn: source.publishedOn || undefined,
    })),
  };

  async function run(action: () => Promise<unknown>, success: string, confirmText?: string) {
    if (confirmText && !window.confirm(confirmText)) {
      return;
    }
    setPending(true);
    setError(false);
    setMessage('');
    try {
      await action();
      setMessage(success);
      await load(week, setDetail, apply, setPermissions, () => undefined, setError);
    } catch (caught: unknown) {
      setError(true);
      setMessage(caught instanceof Error ? caught.message : 'İşlem tamamlanamadı.');
    } finally {
      setPending(false);
    }
  }

  return (
    <section className="stack">
      <p><Link href="/content">Haftalara dön</Link> · <a href="#boy-kilo">Boy ve ağırlık alanına git</a></p>
      <h1>{week}. hafta</h1>
      <p>
        Durum: {statusLabel(status, !detail?.current)}
        {detail?.published ? ' · Yayındaki sürüm ayrı durur.' : ''}
      </p>
      {status === 'published' ? (
        <p>Kaydetmek yeni bir taslak açar. Yayındaki metin o taslak yayımlanıncaya kadar değişmez.</p>
      ) : null}
      <p>Adres biçimi kontrol edilir. Adresin açılması içeriğin doğrulandığı anlamına gelmez.</p>
      <label>Hafta numarası<input value={String(week)} readOnly /></label>
      <label>Başlık<textarea value={title} onChange={(event) => setTitle(event.target.value)} disabled={!canEdit} /></label>
      <label>Kısa özet<textarea value={summary} onChange={(event) => setSummary(event.target.value)} disabled={!canEdit} /></label>
      <label>Bebek gelişimi<textarea value={baby} onChange={(event) => setBaby(event.target.value)} disabled={!canEdit} /></label>
      <label>Annedeki değişimler<textarea value={mother} onChange={(event) => setMother(event.target.value)} disabled={!canEdit} /></label>
      <label>Ek açıklamalar<textarea value={notes} onChange={(event) => setNotes(event.target.value)} disabled={!canEdit} /></label>
      <h2>Kaynaklar</h2>
      {sources.map((source, index) => (
        <fieldset key={source.id ?? index} className="stack">
          <label>Kaynak adı<input value={source.title} disabled={!canEdit} onChange={(event) => editSource(index, { title: event.target.value })} /></label>
          <label>Kurum veya yazar<input value={source.organization} disabled={!canEdit} onChange={(event) => editSource(index, { organization: event.target.value })} /></label>
          <label>Kaynak adresi<input value={source.url} disabled={!canEdit} onChange={(event) => editSource(index, { url: event.target.value })} /></label>
          <label>Yayın tarihi<input type="date" value={source.publishedOn ?? ''} disabled={!canEdit} onChange={(event) => editSource(index, { publishedOn: event.target.value })} /></label>
          <label>Erişim tarihi<input type="date" value={source.accessedOn} disabled={!canEdit} onChange={(event) => editSource(index, { accessedOn: event.target.value })} /></label>
          <label>
            Kaynak türü
            <select value={source.sourceType} disabled={!canEdit} onChange={(event) => editSource(index, { sourceType: event.target.value as SourceType })}>
              {SOURCE_TYPES.map((type) => (
                <option key={type} value={type}>{SOURCE_TYPE_LABELS[type]}</option>
              ))}
            </select>
          </label>
          <label>Açıklama<textarea value={source.note} disabled={!canEdit} onChange={(event) => editSource(index, { note: event.target.value })} /></label>
          {canEdit ? (
            <button type="button" onClick={() => removeSource(index)}>Kaynağı kaldır</button>
          ) : null}
        </fieldset>
      ))}
      {canEdit ? <button type="button" onClick={() => setSources((current) => [...current, emptySource()])}>Kaynak ekle</button> : null}
      <div className="toolbar">
        {canEdit ? <button type="button" disabled={pending} onClick={() => void run(() => saveWeek(week, payload), 'Taslak kaydedildi.')}>Taslak kaydet</button> : null}
        {canEdit && (status === 'draft' || status === 'revision_requested' || canEditStatus(status ?? 'draft')) ? (
          <button type="button" disabled={pending} onClick={() => void run(async () => { await saveWeek(week, payload); await postWeek(week, 'submit'); }, 'İncelemeye gönderildi.')}>İncelemeye gönder</button>
        ) : null}
        <button type="button" onClick={() => setPreview((current) => !current)}>Önizleme</button>
        {permissions.includes('content.review') && status === 'review_requested' ? (
          <button type="button" disabled={pending} onClick={() => void run(() => postWeek(week, 'review'), 'İnceleme başladı.')}>İncelemeye al</button>
        ) : null}
        {permissions.includes('content.review') && status === 'in_review' ? (
          <button type="button" disabled={pending} onClick={() => void run(() => postWeek(week, 'revision', { note: comment || 'Revizyon gerekli.' }), 'Revizyon istendi.')}>Revizyon iste</button>
        ) : null}
        {permissions.includes('content.approve') && status === 'in_review' ? (
          <button type="button" disabled={pending} onClick={() => void run(() => postWeek(week, 'approve'), 'Onaylandı.')}>Onayla</button>
        ) : null}
        {permissions.includes('content.publish') && status === 'approved' ? (
          <button type="button" disabled={pending} onClick={() => void run(() => postWeek(week, 'publish'), 'Yayımlandı.', 'Bu içerik mobil uygulamada görünecek. Yayımlansın mı?')}>Yayımla</button>
        ) : null}
        {permissions.includes('content.archive') && status && status !== 'archived' ? (
          <button type="button" disabled={pending} onClick={() => void run(() => postWeek(week, 'archive'), 'Arşivlendi.', 'Bu sürüm arşivlensin mi?')}>Arşivle</button>
        ) : null}
      </div>
      {permissions.includes('content.review') ? (
        <label>
          İnceleme yorumu
          <textarea value={comment} onChange={(event) => setComment(event.target.value)} />
          <button type="button" disabled={pending} onClick={() => void run(() => postWeek(week, 'comments', { note: comment }), 'Yorum kaydedildi.')}>Yorum ekle</button>
        </label>
      ) : null}
      {message ? <p className={error ? 'status status-error' : 'status'}>{message}</p> : null}
      {preview ? (
        <article className="preview">
          <h2>{title || 'Başlıksız'}</h2>
          <p>{summary}</p>
          <h3>Bebek</h3>
          <p>{baby}</p>
          <h3>Anne</h3>
          <p>{mother}</p>
          <p>{notes}</p>
        </article>
      ) : null}
      {permissions.includes('content.view') ? <WeekSizeEditor key={week} week={week} permissions={permissions} /> : null}
      {detail?.published ? <PublishedCopy content={detail.published} /> : null}
      <h2>Kayıt</h2>
      <ul>
        {(detail?.events ?? []).map((event) => (
          <li key={event.id}>{new Date(event.createdAt).toLocaleString('tr-TR')} — {event.note}</li>
        ))}
      </ul>
    </section>
  );

  function editSource(index: number, patch: Partial<DraftSource>) {
    setSources((current) => current.map((source, item) => (item === index ? { ...source, ...patch } : source)));
  }

  function removeSource(index: number) {
    if (!window.confirm('Kaynak kaldırılsın mı? Değişiklik taslak kaydedilince uygulanır.')) {
      return;
    }
    setSources((current) => current.filter((_, item) => item !== index));
  }
}

function PublishedCopy({ content }: { content: EditorialContent }) {
  return (
    <article className="preview">
      <h2>Yayındaki sürüm {content.version}</h2>
      <p>{content.summary}</p>
    </article>
  );
}

async function load(
  week: number,
  setDetail: (detail: WeekDetail) => void,
  apply: (detail: WeekDetail) => void,
  setPermissions: (permissions: StaffPermission[]) => void,
  setMessage: (message: string) => void,
  setError: (error: boolean) => void,
) {
  try {
    const access = await fetchAccess();
    setPermissions(access.permissions);
    const next = await fetchWeek(week);
    setDetail(next);
    apply(next);
    setError(false);
    setMessage('');
  } catch (caught: unknown) {
    setError(true);
    setMessage(caught instanceof Error ? caught.message : 'İçerik alınamadı.');
  }
}
