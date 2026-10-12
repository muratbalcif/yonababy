'use client';

import { FormEvent, useEffect, useState } from 'react';
import './pregnancy-guide.css';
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

const statusLabels: Record<string, string> = {
  draft: 'Taslak', review_requested: 'İnceleme istendi', in_review: 'İncelemede',
  revision_requested: 'Düzeltme istendi', approved: 'Onaylandı',
  published: 'Yayında', archived: 'Arşiv',
};
const nextAction: Record<string, { action: string; label: string; description: string }> = {
  draft: { action: 'submit', label: 'İncelemeye gönder', description: 'İçerik editör incelemesine gönderilecek.' },
  revision_requested: { action: 'submit', label: 'Yeniden incelemeye gönder', description: 'Düzenlenen içerik yeniden incelemeye gönderilecek.' },
  review_requested: { action: 'review', label: 'İncelemeyi başlat', description: 'İçerik inceleme aşamasına geçecek.' },
  in_review: { action: 'approve', label: 'Onayla', description: 'Kaynakları doğrulanan içerik onaylanacak.' },
  approved: { action: 'publish', label: 'Yayınla', description: 'Onaylı içerik mobil uygulamada yayımlanacak.' },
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
  const [viewArticle, setViewArticle] = useState<Article | null>(null);
  const [preview, setPreview] = useState(false);
  const [error, setError] = useState('');
  const [busyId, setBusyId] = useState<string | null>(null);
  const [notice, setNotice] = useState('');
  const [categoryFilter, setCategoryFilter] = useState('');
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

  useEffect(() => {
    if (!draft && !viewArticle) return;
    function onKeyDown(event: KeyboardEvent) {
      if (event.key === 'Escape') {
        setDraft(null);
        setViewArticle(null);
        setPreview(false);
      }
    }
    document.addEventListener('keydown', onKeyDown);
    return () => document.removeEventListener('keydown', onKeyDown);
  }, [draft, viewArticle]);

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

  async function transition(article: Article, action: string) {
    if (busyId) return;
    const label = action === 'archive' ? 'Yayından kaldır' : nextAction[article.status]?.label || 'İşlem';
    if (!window.confirm(`“${article.titleTr}” için “${label}” işlemini gerçekleştirmek istiyor musunuz?`)) return;
    setBusyId(article.id);
    setError('');
    setNotice('');
    try {
      await adminRequest(`/admin/pregnancy-guide/articles/${article.id}/transition`, {
        method: 'POST', body: JSON.stringify({ action }),
      });
      await load();
      setNotice(`“${article.titleTr}” için ${label.toLocaleLowerCase('tr')} işlemi tamamlandı.`);
    } catch (reason) {
      const message = describeAdminError(reason);
      setError(`“${article.titleTr}” için işlem tamamlanamadı: ${message}. Durum ve yetkileri kontrol edin.`);
    } finally {
      setBusyId(null);
    }
  }

  const filteredArticles = articles.filter((article) => !categoryFilter || article.categoryId === categoryFilter);
  const counts = {
    total: articles.length,
    published: articles.filter((article) => article.status === 'published').length,
    waiting: articles.filter((article) => ['review_requested', 'in_review'].includes(article.status)).length,
    draft: articles.filter((article) => article.status === 'draft').length,
  };
  return (
    <section className="pg-page">
      <header className="pg-header">
        <div>
          <p className="pg-eyebrow">İçerik yönetimi / Gebelik Rehberi</p>
          <h1>Gebelik Rehberi</h1>
          <p>Bilimsel kaynaklı makaleleri düzenleyin, inceleyin ve yayın akışını yönetin.</p>
        </div>
        <button type="button" className="pg-primary" onClick={() => {
          setPreview(false);
          setDraft({
            id: '', slug: '', categoryId: categories[0]?.id ?? '',
            titleTr: '', summaryTr: '', bodyTr: '', coverImageKey: '',
            minPregnancyDay: null, maxPregnancyDay: null, status: 'draft',
            sortOrder: articles.length + 1, sources: [emptySource()],
          });
        }}>+ Yeni makale</button>
      </header>
      {error ? <div role="alert" className="pg-alert pg-alert-error">{error}<button type="button" onClick={() => setError('')}>Kapat</button></div> : null}
      {notice ? <div role="status" className="pg-alert pg-alert-success">{notice}<button type="button" onClick={() => setNotice('')}>Kapat</button></div> : null}
      <div className="pg-stats">
        <div><span>Toplam makale</span><strong>{counts.total}</strong></div>
        <div><span>Yayında</span><strong>{counts.published}</strong></div>
        <div><span>İnceleme sürecinde</span><strong>{counts.waiting}</strong></div>
        <div><span>Taslak</span><strong>{counts.draft}</strong></div>
      </div>
      <section className="pg-panel">
        <div className="pg-panel-head"><div><h2>Makaleler</h2><p>Duruma ve kategoriye göre arayın, uygun yayın adımını uygulayın.</p></div></div>
        <form className="pg-filters" onSubmit={(event) => {
          event.preventDefault();
          load().catch((reason: unknown) => setError(describeAdminError(reason)));
        }}>
          <label>Makale ara<input placeholder="Başlık veya kısa ad..." value={query} onChange={(event) => setQuery(event.target.value)} /></label>
          <label>Durum<select value={status} onChange={(event) => setStatus(event.target.value)}>
            <option value="">Tüm durumlar</option>
            {Object.entries(statusLabels).map(([key, label]) => <option key={key} value={key}>{label}</option>)}
          </select></label>
          <label>Kategori<select value={categoryFilter} onChange={(event) => setCategoryFilter(event.target.value)}>
            <option value="">Tüm kategoriler</option>
            {categories.map((category) => <option key={category.id} value={category.id}>{category.titleTr}</option>)}
          </select></label>
          <button type="submit" className="pg-primary">Listele</button>
        </form>
        <div className="pg-table-scroll">
          <table className="pg-table">
            <thead><tr><th>Makale</th><th>Kategori</th><th>Durum</th><th>Kaynak</th><th>İşlemler</th></tr></thead>
            <tbody>
              {filteredArticles.map((article) => {
                const next = nextAction[article.status];
                return <tr key={article.id}>
                  <td className="pg-article-cell"><button type="button" className="pg-title-button" onClick={() => { setViewArticle(article); }}>{article.titleTr}</button><small>{article.slug}</small></td>
                  <td>{categories.find((category) => category.id === article.categoryId)?.titleTr || '—'}</td>
                  <td><span className={`pg-status pg-status-${article.status}`}>{statusLabels[article.status] || article.status}</span></td>
                  <td>{article.sources.length} kaynak</td>
                  <td><div className="pg-actions">
                    <button type="button" className="pg-outline" onClick={() => { setViewArticle(article); }}>Görüntüle</button>
                    {next ? <button type="button" className={next.action === 'publish' ? 'pg-primary' : 'pg-outline'} disabled={busyId !== null} title={next.description} onClick={() => void transition(article, next.action)}>{busyId === article.id ? 'İşleniyor…' : next.label}</button> : null}
                    {article.status === 'in_review' ? <button type="button" className="pg-outline" disabled={busyId !== null} onClick={() => void transition(article, 'revise')}>Düzeltme iste</button> : null}
                    {article.status !== 'archived' && article.status !== 'published' ? <button type="button" className="pg-quiet" disabled={busyId !== null} onClick={() => void transition(article, 'archive')}>Arşivle</button> : null}
                    {article.status === 'published' ? <button type="button" className="pg-quiet" disabled={busyId !== null} onClick={() => void transition(article, 'archive')}>Yayından kaldır</button> : null}
                  </div></td>
                </tr>;
              })}
              {filteredArticles.length === 0 ? <tr><td colSpan={5} className="pg-empty">Bu filtrelerle eşleşen makale bulunamadı.</td></tr> : null}
            </tbody>
          </table>
        </div>
        <p className="pg-footnote">Yayınlama yalnızca onaylanmış makalelerde mümkündür. Yetki ve farklı kişi onayı kontrolleri korunur.</p>
      </section>
      <details className="pg-panel pg-details">
        <summary>JSON taslak makaleleri içe aktar</summary>
        <p>JSON dosyasını doğrulayın. Mevcut makaleler korunur, yalnızca eksik taslaklar eklenir.</p>
        <label>JSON dosyası <input type="file" accept=".json,application/json" onChange={(event) => void previewImport(event.target.files?.[0])} /></label>
        {importPreview && <div role="status"><p>Toplam: {importPreview.total} · Yeni: {importPreview.newArticles} · Mevcut: {importPreview.existingArticles} · Yeni kategori: {importPreview.newCategories}</p><button type="button" className="pg-primary" disabled={importing || importPreview.newArticles === 0} onClick={() => void confirmImport()}>{importing ? 'Aktarılıyor…' : 'Taslakları içe aktar'}</button></div>}
        {importMessage && <p role="status">{importMessage}</p>}
      </details>
      <details className="pg-panel pg-details"><summary>Yeni kategori oluştur</summary><CategoryForm onSaved={load} onError={setError} /></details>
      {viewArticle ? (
        <div className="pg-modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) setViewArticle(null); }}>
          <article className="pg-modal pg-view" role="dialog" aria-modal="true" aria-labelledby="pg-view-title">
            <div className="pg-panel-head">
              <div><p className="pg-eyebrow">Gebelik Rehberi / Makale</p><h2 id="pg-view-title">{viewArticle.titleTr}</h2></div>
              <button type="button" className="pg-outline" onClick={() => setViewArticle(null)}>Kapat ✕</button>
            </div>
            <div className="pg-view-meta">
              <span className={`pg-status pg-status-${viewArticle.status}`}>{statusLabels[viewArticle.status] || viewArticle.status}</span>
              <span>{categories.find((category) => category.id === viewArticle.categoryId)?.titleTr || 'Kategori belirtilmedi'}</span>
              <span>{viewArticle.sources.length} kaynak</span>
            </div>
            <section className="pg-view-section"><h3>Özet</h3><p>{viewArticle.summaryTr || 'Özet bulunmuyor.'}</p></section>
            <section className="pg-view-section"><h3>Makale metni</h3><div className="pg-article-body">{viewArticle.bodyTr || 'Makale metni bulunmuyor.'}</div></section>
            <section className="pg-view-section"><h3>Kaynaklar</h3>
              {viewArticle.sources.length ? <ol>{viewArticle.sources.map((source, index) =>
                <li key={index}><strong>{source.sourceTitle}</strong> — {source.publisher}
                  {source.sourceUrl ? <span> · <a href={source.sourceUrl} target="_blank" rel="noopener noreferrer">Kaynağı aç ↗</a></span> : null}
                </li>
              )}</ol> : <p>Kaynak belirtilmemiş.</p>}
            </section>
            <div className="pg-view-footer">
              {['draft', 'revision_requested'].includes(viewArticle.status) ?
                <button type="button" className="pg-primary" onClick={() => { setDraft(viewArticle); setViewArticle(null); setPreview(false); }}>Düzenle</button> : null}
              <button type="button" className="pg-outline" onClick={() => setViewArticle(null)}>Kapat</button>
            </div>
          </article>
        </div>
      ) : null}
      {draft ? (
        <div className="pg-modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) { setDraft(null); setPreview(false); } }}>
        <form className="pg-modal pg-editor" role="dialog" aria-modal="true" aria-label={draft.id ? "Makale düzenle" : "Yeni makale"} onSubmit={save}>
          <div className="pg-panel-head"><div><h2>{draft.id ? "Makale detayları" : "Yeni makale"}</h2><p>{draft.id ? statusLabels[draft.status] || draft.status : "Taslak olarak kaydedilir"}</p></div><button type="button" className="pg-outline" onClick={() => { setDraft(null); setPreview(false); }}>Kapat</button></div>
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
          <button type="submit" className="pg-primary">Kaydet</button>
        </form>
        </div>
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

