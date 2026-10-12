'use client';

import { FormEvent, useEffect, useState } from 'react';
import { adminRequest, describeAdminError } from '@/features/content/content-api';

type Definition = {
  id: string;
  code: string;
  titleTr: string;
  titleEn: string;
  descriptionTr: string | null;
  descriptionEn: string | null;
  startDay: number | null;
  endDay: number | null;
  category: string;
  testKind: string;
  recommendationType: string;
  screeningGroup: string | null;
  sourceName: string;
  sourceUrl: string;
  guidelineVersion: string;
  sortOrder: number;
  isActive: boolean;
};

const empty = {
  id: '',
  code: '',
  titleTr: '',
  titleEn: '',
  descriptionTr: '',
  descriptionEn: '',
  startDay: '',
  endDay: '',
  category: 'visit',
  testKind: 'VISIT',
  recommendationType: 'ROUTINE',
  screeningGroup: '',
  sourceName: '',
  sourceUrl: '',
  guidelineVersion: '',
  sortOrder: 10,
  isActive: true,
};

export default function PrenatalAdminPage() {
  const [items, setItems] = useState<Definition[]>([]);
  const [draft, setDraft] = useState(empty);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [syncing, setSyncing] = useState(false);

  async function load() {
    const result = await adminRequest<{ items: Definition[] }>('/admin/prenatal-tests');
    setItems(result.items);
  }

  useEffect(() => {
    load().catch((caught: unknown) => setError(describeAdminError(caught)));
  }, []);

  async function syncCatalog() {
    if (syncing || !window.confirm('Hazır gebelik testlerini eklemek istiyor musunuz? Mevcut kayıtlar değişmeyecek.')) return;
    setSyncing(true); setError(''); setNotice('');
    try {
      const result = await adminRequest<{ added: number; existing: number; total: number }>('/admin/prenatal-tests/sync-catalog', { method: 'POST' });
      await load();
      setNotice(`${result.added} test eklendi, ${result.existing} hazır test zaten kayıtlı. Toplam ${result.total} tanım var.`);
    } catch (caught) { setError(describeAdminError(caught)); }
    finally { setSyncing(false); }
  }

  function edit(item: Definition) {
    setDraft({
      id: item.id,
      code: item.code,
      titleTr: item.titleTr,
      titleEn: item.titleEn,
      descriptionTr: item.descriptionTr ?? '',
      descriptionEn: item.descriptionEn ?? '',
      startDay: item.startDay == null ? '' : String(item.startDay),
      endDay: item.endDay == null ? '' : String(item.endDay),
      category: item.category,
      testKind: item.testKind,
      recommendationType: item.recommendationType,
      screeningGroup: item.screeningGroup ?? '',
      sourceName: item.sourceName,
      sourceUrl: item.sourceUrl,
      guidelineVersion: item.guidelineVersion,
      sortOrder: item.sortOrder,
      isActive: item.isActive,
    });
  }

  async function save(event: FormEvent) {
    event.preventDefault();
    const body = {
      code: draft.code,
      titleTr: draft.titleTr,
      titleEn: draft.titleEn,
      descriptionTr: draft.descriptionTr,
      descriptionEn: draft.descriptionEn,
      startDay: draft.startDay === '' ? null : Number(draft.startDay),
      endDay: draft.endDay === '' ? null : Number(draft.endDay),
      category: draft.category,
      testKind: draft.testKind,
      recommendationType: draft.recommendationType,
      screeningGroup: draft.screeningGroup || null,
      sourceName: draft.sourceName,
      sourceUrl: draft.sourceUrl,
      guidelineVersion: draft.guidelineVersion,
      sortOrder: Number(draft.sortOrder),
      isActive: draft.isActive,
    };
    try {
      await adminRequest(draft.id ? `/admin/prenatal-tests/${draft.id}` : '/admin/prenatal-tests', {
        method: draft.id ? 'PATCH' : 'POST',
        body: JSON.stringify(body),
      });
      setDraft(empty);
      setError('');
      await load();
    } catch (caught: unknown) {
      setError(describeAdminError(caught));
    }
  }

  return (
    <main className="stack">
      <h1>Tahlil tanımları</h1>
      <p>Yalnız katalog. Kullanıcı notu, randevusu ve sonuç dosyası bu sayfada yoktur.</p>
      {error ? <p role="alert">{error}</p> : null}
      {notice ? <p role="status">{notice}</p> : null}
      <section className="stack">
        <h2>Hazır gebelik kontrolleri</h2>
        <p>İkili, üçlü, dörtlü tarama, NIPT ve diğer hazır testleri yalnızca eksikse ekler. Mevcut düzenlemeler ve kullanıcı kayıtları korunur.</p>
        <button type="button" disabled={syncing} onClick={() => void syncCatalog()}>{syncing ? 'Yükleniyor…' : 'Hazır testleri yükle'}</button>
      </section>
      <form className="stack" onSubmit={(event) => void save(event)}>
        <label>Kod <input value={draft.code} onChange={(event) => setDraft({ ...draft, code: event.target.value })} /></label>
        <label>Türkçe ad <input value={draft.titleTr} onChange={(event) => setDraft({ ...draft, titleTr: event.target.value })} /></label>
        <label>İngilizce ad <input value={draft.titleEn} onChange={(event) => setDraft({ ...draft, titleEn: event.target.value })} /></label>
        <label>Başlangıç günü <input value={draft.startDay} onChange={(event) => setDraft({ ...draft, startDay: event.target.value })} /></label>
        <label>Bitiş günü <input value={draft.endDay} onChange={(event) => setDraft({ ...draft, endDay: event.target.value })} /></label>
        <label>Kaynak <input value={draft.sourceName} onChange={(event) => setDraft({ ...draft, sourceName: event.target.value })} /></label>
        <label>Kaynak adresi <input value={draft.sourceUrl} onChange={(event) => setDraft({ ...draft, sourceUrl: event.target.value })} /></label>
        <label>Rehber sürümü <input value={draft.guidelineVersion} onChange={(event) => setDraft({ ...draft, guidelineVersion: event.target.value })} /></label>
        <label>Sıra <input type="number" value={draft.sortOrder} onChange={(event) => setDraft({ ...draft, sortOrder: Number(event.target.value) })} /></label>
        <label>Tür
          <select value={draft.testKind} onChange={(event) => setDraft({ ...draft, testKind: event.target.value })}>
            <option value="VISIT">Muayene</option>
            <option value="LABORATORY">Laboratuvar</option>
            <option value="SCREENING">Tarama</option>
            <option value="IMAGING">Görüntüleme</option>
            <option value="MONITORING">İzlem</option>
          </select>
        </label>
        <label>Öneri
          <select value={draft.recommendationType} onChange={(event) => setDraft({ ...draft, recommendationType: event.target.value })}>
            <option value="ROUTINE">Rutin</option>
            <option value="OPTIONAL_SCREENING">Tarama seçeneği</option>
            <option value="CONDITIONAL">Koşula bağlı</option>
            <option value="DOCTOR_DECISION">Hekim kararı</option>
          </select>
        </label>
        <label><input type="checkbox" checked={draft.isActive} onChange={(event) => setDraft({ ...draft, isActive: event.target.checked })} /> Aktif</label>
        <button type="submit">{draft.id ? 'Tanımı güncelle' : 'Tanım ekle'}</button>
      </form>
      <ul>
        {items.map((item) => (
          <li key={item.id}>
            <button type="button" onClick={() => edit(item)}>
              {item.sortOrder}. {item.titleTr} {item.isActive ? '' : '(pasif)'} — {item.startDay ?? '…'}–{item.endDay ?? '…'} gün, {item.guidelineVersion}
            </button>
          </li>
        ))}
      </ul>
    </main>
  );
}
