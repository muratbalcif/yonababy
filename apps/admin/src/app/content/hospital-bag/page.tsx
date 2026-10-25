'use client';

import { FormEvent, useCallback, useEffect, useMemo, useState } from 'react';
import { adminRequest, describeAdminError } from '@/features/content/content-api';
import { HospitalBagLibraryPanel } from './library-panel';
import './hospital-bag.css';

type Category = {
  id: string; code: string; nameTr: string; nameEn: string;
  descriptionTr: string | null; descriptionEn: string | null;
  sortOrder: number; isActive: boolean;
};
type Item = {
  id: string; categoryId: string; code: string; nameTr: string; nameEn: string;
  descriptionTr: string | null; descriptionEn: string | null;
  quantity: number; unit: string | null; priority: string;
  sortOrder: number; isActive: boolean;
};
type Tab = 'categories' | 'items' | 'lists' | 'guides';
type Editor = 'category' | 'item' | null;
type CategoryDraft = Omit<Category, 'id'> & { id: string };
type ItemDraft = Omit<Item, 'id'> & { id: string };

const newCategory = (): CategoryDraft => ({
  id: '', code: '', nameTr: '', nameEn: '', descriptionTr: '',
  descriptionEn: '', sortOrder: 40, isActive: true,
});
const newItem = (categoryId = ''): ItemDraft => ({
  id: '', categoryId, code: '', nameTr: '', nameEn: '',
  descriptionTr: '', descriptionEn: '', quantity: 1, unit: 'piece',
  priority: 'RECOMMENDED', sortOrder: 10, isActive: true,
});
const units: Record<string, string> = {
  piece: 'Adet', pair: 'Çift', pack: 'Paket', small_pack: 'Küçük paket',
  set: 'Set', list: 'Liste', as_needed: 'İhtiyaca göre',
};
const priorities: Record<string, string> = {
  ESSENTIAL: 'Öncelikli', RECOMMENDED: 'Önerilen', OPTIONAL: 'İsteğe bağlı',
};
const tabs: { key: Tab; label: string; icon: string }[] = [
  { key: 'categories', label: 'Kategoriler', icon: '▤' },
  { key: 'items', label: 'Ürünler', icon: '▣' },
  { key: 'lists', label: 'Hazır Listeler', icon: '☷' },
  { key: 'guides', label: 'Öneriler', icon: '✧' },
];

export default function HospitalBagAdminPage() {
  const [categories, setCategories] = useState<Category[]>([]);
  const [items, setItems] = useState<Item[]>([]);
  const [tab, setTab] = useState<Tab>('categories');
  const [editor, setEditor] = useState<Editor>(null);
  const [categoryDraft, setCategoryDraft] = useState<CategoryDraft>(newCategory);
  const [itemDraft, setItemDraft] = useState<ItemDraft>(() => newItem());
  const [search, setSearch] = useState('');
  const [categoryFilter, setCategoryFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [syncing, setSyncing] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  const load = useCallback(async () => {
    try {
      const result = await adminRequest<{ categories: Category[]; items: Item[] }>('/admin/hospital-bag');
      setCategories(result.categories);
      setItems(result.items);
      setError('');
    } catch (caught: unknown) {
      setError(describeAdminError(caught));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { void load(); }, [load]);
  useEffect(() => { setSearch(''); setCategoryFilter(''); }, [tab]);
  useEffect(() => {
    if (!editor) return;
    const onKey = (event: KeyboardEvent) => { if (event.key === 'Escape' && !saving) setEditor(null); };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [editor, saving]);

  const sortedCategories = useMemo(() =>
    [...categories].sort((a, b) => a.sortOrder - b.sortOrder || a.nameTr.localeCompare(b.nameTr, 'tr')),
  [categories]);
  const categoryById = useMemo(() => new Map(categories.map((category) => [category.id, category])), [categories]);
  const visibleCategories = sortedCategories.filter((category) =>
    [category.code, category.nameTr, category.nameEn].some((value) => value.toLocaleLowerCase('tr').includes(search.toLocaleLowerCase('tr'))));
  const visibleItems = [...items].filter((item) =>
    (!categoryFilter || item.categoryId === categoryFilter) &&
    [item.code, item.nameTr, item.nameEn, categoryById.get(item.categoryId)?.nameTr ?? '']
      .some((value) => value.toLocaleLowerCase('tr').includes(search.toLocaleLowerCase('tr'))))
    .sort((a, b) => a.sortOrder - b.sortOrder || a.nameTr.localeCompare(b.nameTr, 'tr'));

  function openCategory(category?: Category) {
    setCategoryDraft(category ? { ...category, descriptionTr: category.descriptionTr ?? '', descriptionEn: category.descriptionEn ?? '' } : newCategory());
    setError('');
    setEditor('category');
  }
  function openItem(item?: Item, categoryId = '') {
    setItemDraft(item ? { ...item, unit: item.unit ?? 'piece', descriptionTr: item.descriptionTr ?? '', descriptionEn: item.descriptionEn ?? '' } : newItem(categoryId));
    setError('');
    setEditor('item');
  }

  async function saveCategory(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (saving) return;
    setSaving(true);
    setError('');
    try {
      const { id, ...body } = categoryDraft;
      await adminRequest(id ? `/admin/hospital-bag/categories/${id}` : '/admin/hospital-bag/categories', {
        method: id ? 'PATCH' : 'POST', body: JSON.stringify(body),
      });
      await load();
      setEditor(null);
      setNotice(id ? 'Kategori güncellendi.' : 'Kategori eklendi.');
    } catch (caught: unknown) {
      setError(describeAdminError(caught));
    } finally {
      setSaving(false);
    }
  }
  async function saveItem(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (saving) return;
    setSaving(true);
    setError('');
    try {
      const { id, ...body } = itemDraft;
      await adminRequest(id ? `/admin/hospital-bag/items/${id}` : '/admin/hospital-bag/items', {
        method: id ? 'PATCH' : 'POST', body: JSON.stringify(body),
      });
      await load();
      setEditor(null);
      setNotice(id ? 'Ürün güncellendi.' : 'Ürün eklendi.');
    } catch (caught: unknown) {
      setError(describeAdminError(caught));
    } finally {
      setSaving(false);
    }
  }

  async function syncCatalog() {
    if (syncing || !window.confirm('Eksik hazır kategoriler, ürünler, listeler ve öneriler eklensin mi? Mevcut kayıtlar korunacaktır.')) return;
    setSyncing(true);
    setError('');
    try {
      const result = await adminRequest<{ added: { categories: number; items: number; lists: number; guides: number } }>('/admin/hospital-bag/sync-catalog', { method: 'POST' });
      await load();
      setNotice(`Katalog kontrol edildi: ${result.added.categories} kategori, ${result.added.items} ürün, ${result.added.lists} liste ve ${result.added.guides} öneri eklendi.`);
    } catch (caught: unknown) { setError(describeAdminError(caught)); }
    finally { setSyncing(false); }
  }

  const isCategories = tab === 'categories';
  const isItems = tab === 'items';
  return (
    <main className="hb-page">
      <header className="hb-heading">
        <div className="hb-heading-title">
          <span className="hb-heading-icon" aria-hidden="true">▣</span>
          <div><h1>Doğum Çantası</h1><p>Ürünleri, kategorileri ve hazır listeleri tek yerden yönetin.</p></div>
        </div>
        <div className="hb-summary" aria-label="Kayıt özeti">
          <button type="button" className="hb-add" disabled={syncing} onClick={() => void syncCatalog()}>{syncing ? "Yükleniyor…" : "Hazır Kataloğu Yükle"}</button>
          <span><strong>{categories.length}</strong> kategori</span>
          <span><strong>{items.length}</strong> ürün</span>
        </div>
      </header>

      {notice && <div className="hb-notice hb-success" role="status">{notice}<button type="button" onClick={() => setNotice('')} aria-label="Bildirimi kapat">×</button></div>}
      {error && !editor && <div className="hb-notice hb-error" role="alert">{error}<button type="button" onClick={() => setError('')} aria-label="Hatayı kapat">×</button></div>}

      <nav className="hb-tabs" aria-label="Doğum çantası yönetimi">
        {tabs.map((entry) => (
          <button key={entry.key} type="button" className={tab === entry.key ? 'hb-tab active' : 'hb-tab'}
            aria-current={tab === entry.key ? 'page' : undefined} onClick={() => setTab(entry.key)}>
            <span aria-hidden="true">{entry.icon}</span>{entry.label}
          </button>
        ))}
      </nav>

      {(isCategories || isItems) && (
        <section className="hb-panel">
          <div className="hb-panel-head">
            <div><h2>{isCategories ? 'Kategoriler' : 'Hazır Ürünler'}</h2>
              <p>{isCategories ? 'Ürün gruplarını ve sıralamalarını yönetin.' : 'Doğum çantasındaki ürünleri kategori bazında yönetin.'}</p></div>
            <div className="hb-tools">
              <label className="hb-search"><span className="sr-only">Ara</span>
                <input type="search" placeholder={isCategories ? 'Kategori ara...' : 'Ürün ara...'} value={search} onChange={(event) => setSearch(event.target.value)} />
              </label>
              {isItems && <label><span className="sr-only">Kategori filtresi</span>
                <select value={categoryFilter} onChange={(event) => setCategoryFilter(event.target.value)}>
                  <option value="">Tüm kategoriler</option>
                  {sortedCategories.map((category) => <option key={category.id} value={category.id}>{category.nameTr}</option>)}
                </select>
              </label>}
              <button type="button" className="hb-add" onClick={() => isCategories ? openCategory() : openItem(undefined, categoryFilter)}>{isCategories ? '+ Yeni Kategori' : '+ Yeni Ürün'}</button>
            </div>
          </div>

          {loading ? <p className="hb-empty">Kayıtlar yükleniyor…</p> : (
            <>
              <div className="hb-table-scroll">
                {isCategories ? (
                  <table className="hb-table"><thead><tr><th>Sıra</th><th>Kod</th><th>Türkçe ad</th><th>İngilizce ad</th><th>Ürün</th><th>Durum</th><th>İşlem</th></tr></thead>
                    <tbody>{visibleCategories.map((category) => <tr key={category.id}>
                      <td>{category.sortOrder}</td><td><code>{category.code}</code></td><td><strong>{category.nameTr}</strong></td><td>{category.nameEn}</td>
                      <td>{items.filter((item) => item.categoryId === category.id).length}</td>
                      <td><span className={category.isActive ? 'hb-status on' : 'hb-status'}>{category.isActive ? 'Aktif' : 'Pasif'}</span></td>
                      <td><div className="hb-row-actions"><button type="button" onClick={() => { setTab('items'); setCategoryFilter(category.id); }} aria-label={`${category.nameTr} ürünlerini gör`}>Ürünler</button><button type="button" onClick={() => openCategory(category)} aria-label={`${category.nameTr} kategorisini düzenle`}>Düzenle</button><button type="button" className="hb-row-add" onClick={() => { setTab('items'); openItem(undefined, category.id); }} aria-label={`${category.nameTr} kategorisine ürün ekle`}>+ Ürün</button></div></td>
                    </tr>)}</tbody></table>
                ) : (
                  <table className="hb-table"><thead><tr><th>Sıra</th><th>Kod</th><th>Ürün adı</th><th>Kategori</th><th>Miktar</th><th>Öncelik</th><th>Durum</th><th>İşlem</th></tr></thead>
                    <tbody>{visibleItems.map((item) => <tr key={item.id}>
                      <td>{item.sortOrder}</td><td><code>{item.code}</code></td><td><strong>{item.nameTr}</strong><small>{item.nameEn}</small></td>
                      <td>{categoryById.get(item.categoryId)?.nameTr ?? 'Kategori bulunamadı'}</td><td>{item.quantity} {units[item.unit ?? ''] ?? item.unit}</td>
                      <td><span className={`hb-priority ${item.priority.toLowerCase()}`}>{priorities[item.priority] ?? item.priority}</span></td>
                      <td><span className={item.isActive ? 'hb-status on' : 'hb-status'}>{item.isActive ? 'Aktif' : 'Pasif'}</span></td>
                      <td><button type="button" className="hb-edit" onClick={() => openItem(item)}>Düzenle</button></td>
                    </tr>)}</tbody></table>
                )}
              </div>
              {(isCategories ? visibleCategories.length : visibleItems.length) === 0 &&
                <div className="hb-empty">{search || categoryFilter ? 'Aramanıza uygun kayıt bulunamadı.' : isCategories ? 'Henüz kategori yok. Yeni kategori ekleyerek başlayın.' : 'Hazır ürün yok. Yeni ürün ekleyebilir veya seed işlemini ayrıca çalıştırabilirsiniz.'}</div>}
            </>
          )}
        </section>
      )}
      {(tab === 'lists' || tab === 'guides') && <HospitalBagLibraryPanel mode={tab} />}

      {editor && <div className="hb-drawer-root">
        <button type="button" className="hb-scrim" onClick={() => { if (!saving) setEditor(null); }} aria-label="Düzenleme panelini kapat" />
        <aside className="hb-drawer" role="dialog" aria-modal="true" aria-labelledby="hb-editor-title">
          <header className="hb-drawer-head"><div><h2 id="hb-editor-title">{editor === 'category' ? (categoryDraft.id ? 'Kategoriyi Düzenle' : 'Yeni Kategori') : (itemDraft.id ? 'Ürünü Düzenle' : 'Yeni Ürün')}</h2>
            <p>{editor === 'category' ? 'Kategori bilgilerini yönetin.' : 'Doğum çantası listesine ürün ekleyin.'}</p></div>
            <button type="button" onClick={() => setEditor(null)} disabled={saving} aria-label="Kapat">×</button>
          </header>
          {error && <p className="hb-notice hb-error" role="alert">{error}</p>}
          {editor === 'category' ? <form id="hb-editor-form" className="hb-form" onSubmit={(event) => void saveCategory(event)}>
            <label>Kod *<input required maxLength={80} value={categoryDraft.code} onChange={(event) => setCategoryDraft({ ...categoryDraft, code: event.target.value })} /></label>
            <label>Türkçe ad *<input required value={categoryDraft.nameTr} onChange={(event) => setCategoryDraft({ ...categoryDraft, nameTr: event.target.value })} /></label>
            <label>İngilizce ad *<input required value={categoryDraft.nameEn} onChange={(event) => setCategoryDraft({ ...categoryDraft, nameEn: event.target.value })} /></label>
            <label>Açıklama (TR)<textarea value={categoryDraft.descriptionTr ?? ''} onChange={(event) => setCategoryDraft({ ...categoryDraft, descriptionTr: event.target.value })} /></label>
            <label>Açıklama (EN)<textarea value={categoryDraft.descriptionEn ?? ''} onChange={(event) => setCategoryDraft({ ...categoryDraft, descriptionEn: event.target.value })} /></label>
            <label>Sıra<input type="number" required value={categoryDraft.sortOrder} onChange={(event) => setCategoryDraft({ ...categoryDraft, sortOrder: Number(event.target.value) })} /></label>
            <label className="hb-check"><input type="checkbox" checked={categoryDraft.isActive} onChange={(event) => setCategoryDraft({ ...categoryDraft, isActive: event.target.checked })} />Aktif</label>
          </form> : <form id="hb-editor-form" className="hb-form" onSubmit={(event) => void saveItem(event)}>
            <label>Kategori *<select required value={itemDraft.categoryId} onChange={(event) => setItemDraft({ ...itemDraft, categoryId: event.target.value })}>
              <option value="">Kategori seçin</option>{sortedCategories.map((category) => <option key={category.id} value={category.id}>{category.nameTr}</option>)}
            </select></label>
            <label>Kod *<input required value={itemDraft.code} onChange={(event) => setItemDraft({ ...itemDraft, code: event.target.value })} placeholder="örn. islak-mendil" /></label>
            <label>Türkçe ad *<input required value={itemDraft.nameTr} onChange={(event) => setItemDraft({ ...itemDraft, nameTr: event.target.value })} /></label>
            <label>İngilizce ad *<input required value={itemDraft.nameEn} onChange={(event) => setItemDraft({ ...itemDraft, nameEn: event.target.value })} /></label>
            <label>Açıklama (TR)<textarea value={itemDraft.descriptionTr ?? ''} onChange={(event) => setItemDraft({ ...itemDraft, descriptionTr: event.target.value })} /></label>
            <label>Açıklama (EN)<textarea value={itemDraft.descriptionEn ?? ''} onChange={(event) => setItemDraft({ ...itemDraft, descriptionEn: event.target.value })} /></label>
            <div className="hb-form-row"><label>Miktar *<input required type="number" min={0} max={99} value={itemDraft.quantity} onChange={(event) => setItemDraft({ ...itemDraft, quantity: Number(event.target.value) })} /></label>
              <label>Birim *<select value={itemDraft.unit ?? 'piece'} onChange={(event) => setItemDraft({ ...itemDraft, unit: event.target.value })}>{Object.entries(units).map(([key, label]) => <option key={key} value={key}>{label}</option>)}</select></label></div>
            <label>Öncelik *<select value={itemDraft.priority} onChange={(event) => setItemDraft({ ...itemDraft, priority: event.target.value })}>{Object.entries(priorities).map(([key, label]) => <option key={key} value={key}>{label}</option>)}</select></label>
            <label>Sıra<input required type="number" value={itemDraft.sortOrder} onChange={(event) => setItemDraft({ ...itemDraft, sortOrder: Number(event.target.value) })} /></label>
            <label className="hb-check"><input type="checkbox" checked={itemDraft.isActive} onChange={(event) => setItemDraft({ ...itemDraft, isActive: event.target.checked })} />Aktif</label>
            <p className="hb-help">Ürün bilgileri mobil doğum çantası listelerinde gösterilir. Kullanıcı notları burada yönetilmez.</p>
          </form>}
          <footer className="hb-drawer-footer"><button type="button" onClick={() => setEditor(null)} disabled={saving}>İptal</button><button className="hb-add" type="submit" form="hb-editor-form" disabled={saving}>{saving ? 'Kaydediliyor…' : 'Kaydet'}</button></footer>
        </aside>
      </div>}
    </main>
  );
}
