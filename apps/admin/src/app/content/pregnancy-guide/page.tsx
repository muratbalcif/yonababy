'use client';

import { FormEvent, useEffect, useState } from 'react';
import { adminRequest, describeAdminError } from '@/features/content/content-api';

type Source = {
  sourceTitle: string;
  publisher: string;
  sourceUrl: string;
  publicationYear: number;
  publicationNumber: string;
  sourcePageStart: number;
  sourcePageEnd: number;
  verifiedAt: string;
  citation: string;
};

type Category = {
  id: string;
  slug: string;
  titleTr: string;
  titleEn: string;
  description: string | null;
  sortOrder: number;
  isActive: boolean;
};

type Article = {
  id: string;
  slug: string;
  categoryId: string;
  titleTr: string;
  summaryTr: string;
  bodyTr: string;
  coverImageKey: string | null;
  minPregnancyDay: number | null;
  maxPregnancyDay: number | null;
  status: string;
  sortOrder: number;
  sources: Source[];
};

const emptySource = (): Source => ({
  sourceTitle: '',
  publisher: '',
  sourceUrl: '',
  publicationYear: 2026,
  publicationNumber: '',
  sourcePageStart: 1,
  sourcePageEnd: 1,
  verifiedAt: '2026-10-12',
  citation: '',
});

export default function PregnancyGuidePage() {
  const [categories, setCategories] = useState<Category[]>([]);
  const [articles, setArticles] = useState<Article[]>([]);
  const [status, setStatus] = useState('');
  const [query, setQuery] = useState('');
  const [draft, setDraft] = useState<Article | null>(null);
  const [preview, setPreview] = useState(false);
  const [error, setError] = useState('');
  const [importContent, setImportContent] = useState('');
  const [importPreview, setImportPreview] = useState<{total:number;newArticles:number;existingArticles:number;newCategories:number}|null>(null);
  const [importing, setImporting] = useState(false);
  const [importMessage, setImportMessage] = useState('');

  async function load() {
    const params = new URLSearchParams();
    if (status) params.set('status', status);
    if (query.trim()) params.set('q', query.trim());
    const suffix = params.toString() ? `?${params.toString()}` : '';
    const result = await adminRequest<{ categories: Category[]; articles: Article[] }>(`/admin/pregnancy-guide${suffix}`);
    setCategories(result.categories);
    setArticles(result.articles);
  }

  useEffect(() => {
    load().catch((reason: unknown) => setError(describeAdminError(reason)));
  }, []);

  async function previewImport(file: File | undefined) {
    if (!file) return;
    setError(''); setImportPreview(null); setImportMessage('');
    if (file.size > 2_000_000 || !file.name.toLowerCase().endsWith('.json')) { setError('En fazla 2 MB boyutunda JSON dosyası seçin.'); return; }
    try {
      const content = await file.text();
      const result = await adminRequest<{total:number;newArticles:number;existingArticles:number;newCategories:number}>('/admin/pregnancy-guide/json-import/preview', { method: 'POST', body: JSON.stringify({ content }) });
      setImportContent(content); setImportPreview(result);
    } catch (reason) { setError(describeAdminError(reason)); }
  }

  async function confirmImport() {
    if (!importPreview || importing || !window.confirm(`${importPreview.newArticles} yeni makale taslak olarak eklensin mi? Mevcut makaleler değiştirilmeyecek.`)) return;
    setImporting(true); setError('');
    try {
      const result = await adminRequest<{added:number;skipped:number;categoriesAdded:number}>('/admin/pregnancy-guide/json-import', { method: 'POST', body: JSON.stringify({ content: importContent }) });
      setImportMessage(`${result.added} taslak makale, ${result.categoriesAdded} kategori eklendi; ${result.skipped} mevcut makale korundu.`);
      setImportPreview(null); setImportContent('');
      await load();
    } catch (reason) { setError(describeAdminError(reason)); }
    finally { setImporting(false); }
  }

  async function save(event: FormEvent) {
    event.preventDefault();
    if (!draft) return;
    setError('');
    const body = {
      categoryId: draft.categoryId,
      slug: draft.slug,
      titleTr: draft.titleTr,
      summaryTr: draft.summaryTr,
      bodyTr: draft.bodyTr,
      coverImageKey: draft.coverImageKey || undefined,
      minPregnancyDay: draft.minPregnancyDay ?? undefined,
      maxPregnancyDay: draft.maxPregnancyDay ?? undefined,
      sortOrder: draft.sortOrder,
      sources: draft.sources.map(({ citation: _citation, ...source }) => source),
    };
    try {
      await adminRequest(draft.id ? `/admin/pregnancy-guide/articles/${draft.id}` : '/admin/pregnancy-guide/articles', {
        method: draft.id ? 'PATCH' : 'POST',
        body: JSON.stringify(body),
      });
      setDraft(null);
      await load();
    } catch (reason) {
      setError(describeAdminError(reason));
    }
  }

  async function transition(id: string, action: string) {
    setError('');
    try {
      await adminRequest(`/admin/pregnancy-guide/articles/${id}/transition`, { method: 'POST', body: JSON.stringify({ action }) });
      await load();
    } catch (reason) {
      setError(describeAdminError(reason));
    }
  }

  return (
    <section className="stack">
      <h1>Gebelik Rehberi</h1>
      {error ? <p role="alert">{error}</p> : null}
      <section className="stack" style={{ padding: 20, border: '1px solid #eadfe6', borderRadius: 18, background: '#fff' }}>
        <h2>JSON Taslak Makaleleri İçe Aktar</h2>
        <p>2026 gebelik rehberi JSON dosyasını seçin. Önizlemeden sonra yalnızca eksik makaleler taslak olarak eklenir; mevcut içerikler korunur.</p>
        <label>JSON dosyası <input type="file" accept=".json,application/json" onChange={(event) => void previewImport(event.target.files?.[0])} /></label>
        {importPreview && <div role="status"><p>Toplam: {importPreview.total} · Yeni: {importPreview.newArticles} · Mevcut: {importPreview.existingArticles} · Yeni kategori: {importPreview.newCategories}</p><button type="button" disabled={importing || importPreview.newArticles === 0} onClick={() => void confirmImport()}>{importing ? 'Aktarılıyor…' : 'Taslakları İçe Aktar'}</button></div>}
        {importMessage && <p role="status">{importMessage}</p>}
      </section>
      <CategoryForm
        onSaved={load}
        onError={setError}
      />
      <form
        className="filter-bar"
        onSubmit={(event) => {
          event.preventDefault();
          load().catch((reason: unknown) => setError(describeAdminError(reason)));
        }}
      >
        <label>
          Durum
          <select value={status} onChange={(event) => setStatus(event.target.value)}>
            <option value="">Tümü</option>
            <option value="draft">Taslak</option>
            <option value="review_requested">İnceleme istendi</option>
            <option value="in_review">İncelemede</option>
            <option value="approved">Onaylandı</option>
            <option value="published">Yayında</option>
            <option value="archived">Arşiv</option>
          </select>
        </label>
        <label>
          Ara
          <input value={query} onChange={(event) => setQuery(event.target.value)} />
        </label>
        <button type="submit">Listele</button>
        <button
          type="button"
          onClick={() =>
            setDraft({
              id: '',
              slug: '',
              categoryId: categories[0]?.id ?? '',
              titleTr: '',
              summaryTr: '',
              bodyTr: '',
              coverImageKey: '',
              minPregnancyDay: null,
              maxPregnancyDay: null,
              status: 'draft',
              sortOrder: articles.length + 1,
              sources: [emptySource()],
            })
          }
        >
          Yeni makale
        </button>
      </form>
      <ul>
        {articles.map((article) => (
          <li key={article.id}>
            <button type="button" onClick={() => setDraft(article)}>
              {article.titleTr}
            </button>
            <span> {article.status}</span>
            <button type="button" onClick={() => transition(article.id, 'submit')}>İncelemeye gönder</button>
            <button type="button" onClick={() => transition(article.id, 'publish')}>Yayınla</button>
            <button type="button" onClick={() => transition(article.id, 'archive')}>Yayından kaldır</button>
          </li>
        ))}
      </ul>
      {draft ? (
        <form className="stack" onSubmit={save}>
          <label>
            Kategori
            <select value={draft.categoryId} onChange={(event) => setDraft({ ...draft, categoryId: event.target.value })}>
              {categories.map((category) => (
                <option key={category.id} value={category.id}>{category.titleTr}</option>
              ))}
            </select>
          </label>
          <label>Kısa ad<input value={draft.slug} onChange={(event) => setDraft({ ...draft, slug: event.target.value })} /></label>
          <label>Başlık<input value={draft.titleTr} onChange={(event) => setDraft({ ...draft, titleTr: event.target.value })} /></label>
          <label>Özet<textarea value={draft.summaryTr} onChange={(event) => setDraft({ ...draft, summaryTr: event.target.value })} /></label>
          <label>Metin<textarea rows={16} value={draft.bodyTr} onChange={(event) => setDraft({ ...draft, bodyTr: event.target.value })} /></label>
          <label>Kapak<input value={draft.coverImageKey ?? ''} onChange={(event) => setDraft({ ...draft, coverImageKey: event.target.value })} /></label>
          <label>İlk gün<input value={draft.minPregnancyDay ?? ''} onChange={(event) => setDraft({ ...draft, minPregnancyDay: event.target.value === '' ? null : Number(event.target.value) })} /></label>
          <label>Son gün<input value={draft.maxPregnancyDay ?? ''} onChange={(event) => setDraft({ ...draft, maxPregnancyDay: event.target.value === '' ? null : Number(event.target.value) })} /></label>
          <label>Sıra<input value={draft.sortOrder} onChange={(event) => setDraft({ ...draft, sortOrder: Number(event.target.value) })} /></label>
          {draft.sources.map((source, index) => (
            <fieldset key={index}>
              <label>Kaynak adı<input value={source.sourceTitle} onChange={(event) => updateSource(index, { sourceTitle: event.target.value })} /></label>
              <label>Yayımcı<input value={source.publisher} onChange={(event) => updateSource(index, { publisher: event.target.value })} /></label>
              <label>Bağlantı<input value={source.sourceUrl} onChange={(event) => updateSource(index, { sourceUrl: event.target.value })} /></label>
              <label>Yıl<input value={source.publicationYear} onChange={(event) => updateSource(index, { publicationYear: Number(event.target.value) })} /></label>
              <label>Yayın no<input value={source.publicationNumber} onChange={(event) => updateSource(index, { publicationNumber: event.target.value })} /></label>
              <label>İlk sayfa<input value={source.sourcePageStart} onChange={(event) => updateSource(index, { sourcePageStart: Number(event.target.value) })} /></label>
              <label>Son sayfa<input value={source.sourcePageEnd} onChange={(event) => updateSource(index, { sourcePageEnd: Number(event.target.value) })} /></label>
              <label>Doğrulama<input value={source.verifiedAt} onChange={(event) => updateSource(index, { verifiedAt: event.target.value })} /></label>
            </fieldset>
          ))}
          <button type="button" onClick={() => setPreview((value) => !value)}>{preview ? 'Düzenlemeye dön' : 'Önizleme'}</button>
          {preview ? <pre>{draft.bodyTr}</pre> : null}
          <button type="submit">Kaydet</button>
        </form>
      ) : null}
    </section>
  );

  function updateSource(index: number, patch: Partial<Source>) {
    if (!draft) return;
    const sources = draft.sources.map((source, position) => (position === index ? { ...source, ...patch } : source));
    setDraft({ ...draft, sources });
  }
}

function CategoryForm({ onSaved, onError }: { onSaved: () => Promise<void>; onError: (message: string) => void }) {
  const [slug, setSlug] = useState('');
  const [titleTr, setTitleTr] = useState('');
  const [titleEn, setTitleEn] = useState('');
  const [sortOrder, setSortOrder] = useState(10);

  async function submit(event: FormEvent) {
    event.preventDefault();
    try {
      await adminRequest('/admin/pregnancy-guide/categories', {
        method: 'POST',
        body: JSON.stringify({ slug, titleTr, titleEn, sortOrder, isActive: true }),
      });
      setSlug('');
      setTitleTr('');
      setTitleEn('');
      await onSaved();
    } catch (reason) {
      onError(describeAdminError(reason));
    }
  }

  return (
    <form className="stack" onSubmit={submit}>
      <h2>Kategori</h2>
      <label>Kısa ad<input value={slug} onChange={(event) => setSlug(event.target.value)} /></label>
      <label>Başlık<input value={titleTr} onChange={(event) => setTitleTr(event.target.value)} /></label>
      <label>İngilizce başlık<input value={titleEn} onChange={(event) => setTitleEn(event.target.value)} /></label>
      <label>Sıra<input value={sortOrder} onChange={(event) => setSortOrder(Number(event.target.value))} /></label>
      <button type="submit">Kategori ekle</button>
    </form>
  );
}

