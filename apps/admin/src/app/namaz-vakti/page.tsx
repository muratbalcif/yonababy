'use client';

import { useEffect, useState } from 'react';
import { adminRequest, readAdminToken } from '@/features/content/content-api';

type Tab = 'overview' | 'articles' | 'questions' | 'experts' | 'sources';
const tabs: Array<{ id: Tab; label: string }> = [
  { id: 'overview', label: 'Genel bakış' },
  { id: 'articles', label: 'Blog' },
  { id: 'questions', label: 'Soru ve cevap' },
  { id: 'experts', label: 'Uzmanlar' },
  { id: 'sources', label: 'Kaynaklar' },
];

const sections: Record<Tab, { title: string; description: string; actions: string[] }> = {
  overview: {
    title: 'Namaz Vakti içerik yönetimi',
    description: 'Namaz Vakti için bağımsız içerik ve moderasyon alanı. YonaBaby içerikleriyle karışmaz.',
    actions: ['Blog taslakları', 'İncelenecek sorular', 'Uzman onayları', 'Kaynak doğrulama'],
  },
  articles: {
    title: 'Blog ve bilgi merkezi',
    description: 'Makaleler kategori, kaynak, yazar ve yayın durumu ile yönetilecek. İçerikler editör onayı olmadan yayımlanmayacak.',
    actions: ['Taslak', 'İncelemede', 'Yayında', 'Arşiv'],
  },
  questions: {
    title: 'Uzman onaylı soru-cevap',
    description: 'Kullanıcı soruları önce moderasyona, ardından onaylı uzmana yönlendirilecek. Diğer kullanıcılar cevap yazamayacak.',
    actions: ['Yeni soru', 'Uzmana atandı', 'Cevap bekleniyor', 'Yayın onayı'],
  },
  experts: {
    title: 'Uzman hesapları',
    description: 'Uzman kimliği, unvanı ve yetkinliği doğrulanmadan cevap yayımlama izni verilmeyecek.',
    actions: ['Başvuru', 'Doğrulama', 'Onaylı', 'Askıya alınmış'],
  },
  sources: {
    title: 'Kaynak kütüphanesi',
    description: 'Makaleler ve uzman cevapları doğrulanabilir ayet, hadis, eser veya kurum referanslarına bağlanacak.',
    actions: ['Kaynak adı', 'Referans', 'Doğrulama', 'Kullanım geçmişi'],
  },
};

export default function NamazVaktiAdminPage() {
  const [authorized, setAuthorized] = useState<boolean | null>(null);
  const [tab, setTab] = useState<Tab>('overview');
  const [items, setItems] = useState<Array<Record<string, unknown>>>([]);
  const [error, setError] = useState('');
  const [title, setTitle] = useState('');
  const [slug, setSlug] = useState('');
  const [body, setBody] = useState('');
  const [busy, setBusy] = useState(false);
  const [sourceTitle, setSourceTitle] = useState('');
  const [reference, setReference] = useState('');
  const [sourceUrl, setSourceUrl] = useState('');
  const [articleSources, setArticleSources] = useState<Record<string, { title: string; reference: string; url: string }>>({});
  const [message, setMessage] = useState('');

  async function request(path: string, init?: RequestInit) {
    const response = await fetch('/api/namaz-vakti/' + path, {
      ...init, headers: { Authorization: 'Bearer ' + readAdminToken(), 'Content-Type': 'application/json' },
    });
    const data = await response.json();
    if (!response.ok) throw new Error(data.message ?? 'İşlem başarısız');
    return data;
  }
  async function load(next: Tab) {
    setTab(next); setError(''); setMessage(''); setItems([]);
    if (next === 'overview') return;
    try { const data = await request(next); setItems(data.items ?? []); }
    catch (e) { setError(e instanceof Error ? e.message : 'Bağlantı hatası'); }
  }
  async function createArticle(event: React.FormEvent) {
    event.preventDefault(); setBusy(true); setError('');
    try {
      await request('articles', { method: 'POST', body: JSON.stringify({ title, slug, content: body, summary: '' }) });
      setTitle(''); setSlug(''); setBody(''); await load('articles');
    } catch (e) { setError(e instanceof Error ? e.message : 'Kaydedilemedi'); }
    finally { setBusy(false); }
  }

  async function perform(path: string, method: 'POST' | 'PATCH', payload: Record<string, unknown>, refresh: Tab) {
    setBusy(true); setError(''); setMessage('');
    try {
      await request(path, { method, body: JSON.stringify(payload) });
      await load(refresh);
      setMessage('İşlem başarıyla kaydedildi.');
    } catch (e) { setError(e instanceof Error ? e.message : 'İşlem başarısız'); }
    finally { setBusy(false); }
  }
  async function addArticleSource(articleId: string) {
    const source = articleSources[articleId];
    if (!source?.title?.trim() || !source?.reference?.trim()) {
      setError('Kaynak adı ve referans zorunludur.');
      return;
    }
    setBusy(true); setError(''); setMessage('');
    try {
      const created = await request('sources', {
        method: 'POST',
        body: JSON.stringify({ title: source.title, reference: source.reference, url: source.url || null }),
      });
      const sourceId = created.item?.id;
      if (!sourceId) throw new Error('Kaynak oluşturuldu ancak kimliği alınamadı.');
      await request('articles/' + articleId + '/sources', {
        method: 'POST', body: JSON.stringify({ sourceId }),
      });
      setArticleSources(prev => ({ ...prev, [articleId]: { title: '', reference: '', url: '' } }));
      await load('articles');
      setMessage('Kaynak makaleye bağlandı. Yayın için Kaynaklar sekmesinden doğrulamalısın.');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Kaynak eklenemedi');
    } finally { setBusy(false); }
  }
  async function createSource(event: React.FormEvent) {
    event.preventDefault();
    await perform('sources', 'POST', { title: sourceTitle, reference, url: sourceUrl || null }, 'sources');
    setSourceTitle(''); setReference(''); setSourceUrl('');
  }

  useEffect(() => {
    let active = true;
    void adminRequest<{ superAdmin: boolean }>('/admin/access/session')
      .then((session) => { if (active) setAuthorized(session.superAdmin === true); })
      .catch(() => { if (active) setAuthorized(false); });
    return () => { active = false; };
  }, []);

  if (authorized === null) return <p>Yetkiler kontrol ediliyor…</p>;
  if (!authorized) return <p className="status status-error">Namaz Vakti yönetimi için süper yönetici yetkisi gerekiyor.</p>;

  const selected = sections[tab];
  return (
    <section>
      <h1>Namaz Vakti</h1>
      <p className="lede">Blog, kaynak yönetimi ve yalnızca onaylı uzmanların cevaplayabildiği soru-cevap sistemi.</p>
      <div className="tabs" role="tablist" aria-label="Namaz Vakti yönetim bölümleri">
        {tabs.map((item) => (
          <button
            key={item.id}
            type="button"
            role="tab"
            aria-selected={tab === item.id}
            onClick={() => void load(item.id)}
          >
            {item.label}
          </button>
        ))}
      </div>
      {error ? <p className="status status-error">{error}</p> : null}
      {message ? <p className="status">{message}</p> : null}
      {tab === 'articles' ? (
        <form className="stack" onSubmit={(event) => void createArticle(event)}>
          <h2>Yeni blog taslağı</h2>
          <input required minLength={5} value={title} onChange={(event) => setTitle(event.target.value)} placeholder="Başlık" aria-label="Başlık" />
          <input required pattern="[a-z0-9-]{3,250}" value={slug} onChange={(event) => setSlug(event.target.value)} placeholder="URL kısa adı" aria-label="URL kısa adı" />
          <textarea required minLength={30} value={body} onChange={(event) => setBody(event.target.value)} placeholder="Makale içeriği" aria-label="Makale içeriği" />
          <button type="submit" disabled={busy}>{busy ? 'Kaydediliyor…' : 'Taslak kaydet'}</button>
        </form>
      ) : null}
      {tab === 'sources' ? <form className="stack" onSubmit={(event) => void createSource(event)}>
        <h2>Yeni kaynak</h2>
        <input required minLength={3} placeholder="Kaynak adı" aria-label="Kaynak adı" value={sourceTitle} onChange={e => setSourceTitle(e.target.value)} />
        <input required minLength={3} placeholder="Referans / eser / ayet" aria-label="Referans" value={reference} onChange={e => setReference(e.target.value)} />
        <input type="url" placeholder="https://..." aria-label="Kaynak URL" value={sourceUrl} onChange={e => setSourceUrl(e.target.value)} />
        <button disabled={busy} type="submit">Kaynak ekle</button>
      </form> : null}
      {tab !== 'overview' ? <ul className="records">{items.map((item) => {
        const id = String(item.id);
        return <li key={id}>
          <strong>{String(item.title ?? item.display_name ?? item.reference ?? id)}</strong> {item.status ? ' · ' + String(item.status) : ''}
          {tab === 'sources' ? <div>
            <span>{String(item.reference ?? '')} · {item.verified_at ? 'Doğrulanmış' : 'Doğrulanmamış'}</span>{' '}
            <button type="button" disabled={busy} onClick={() => void perform('sources/' + id + '/verify', 'PATCH', { verified: !item.verified_at }, 'sources')}>
              {item.verified_at ? 'Doğrulamayı kaldır' : 'Kaynağı doğrula'}
            </button>
          </div> : null}
          {tab === 'articles' ? <div className="stack">
            <label>Kaynak adı
              <input aria-label="Makale kaynak adı" placeholder="Örn. Diyanet İşleri Başkanlığı" value={articleSources[id]?.title ?? ''} onChange={e => setArticleSources(prev => ({ ...prev, [id]: { title: e.target.value, reference: prev[id]?.reference ?? '', url: prev[id]?.url ?? '' } }))} />
            </label>
            <label>Referans
              <input aria-label="Makale kaynak referansı" placeholder="Örn. Bakara 2:43 veya eser ve sayfa" value={articleSources[id]?.reference ?? ''} onChange={e => setArticleSources(prev => ({ ...prev, [id]: { title: prev[id]?.title ?? '', reference: e.target.value, url: prev[id]?.url ?? '' } }))} />
            </label>
            <label>Kaynak bağlantısı (isteğe bağlı)
              <input aria-label="Makale kaynak bağlantısı" type="url" placeholder="https://..." value={articleSources[id]?.url ?? ''} onChange={e => setArticleSources(prev => ({ ...prev, [id]: { title: prev[id]?.title ?? '', reference: prev[id]?.reference ?? '', url: e.target.value } }))} />
            </label>
            <button type="button" disabled={busy || !articleSources[id]?.title?.trim() || !articleSources[id]?.reference?.trim()} onClick={() => void addArticleSource(id)}>Kaynağı ekle ve makaleye bağla</button>
            <label>Yayın durumu
              <select value={String(item.status ?? 'DRAFT')} onChange={e => void perform('articles/' + id + '/status', 'PATCH', { status: e.target.value }, 'articles')} disabled={busy}>
                {['DRAFT', 'REVIEW', 'PUBLISHED', 'ARCHIVED'].map(status => <option key={status} value={status}>{status}</option>)}
              </select>
            </label>
          </div> : null}
        </li>;
      })}</ul> : null}
      <article>
        <h2>{selected.title}</h2>
        <p>{selected.description}</p>
        <ul className="records">
          {selected.actions.map((item) => <li key={item}>{item}</li>)}
        </ul>
        <p className="status">
          Listeleme ve blog taslağı oluşturma sunucu üzerinden yapılır. Uzman doğrulama, kaynak ilişkilendirme ve yayın onayı iş akışları henüz tamamlanmadı.
        </p>
      </article>
    </section>
  );
}
