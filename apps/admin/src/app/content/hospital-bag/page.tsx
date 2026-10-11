'use client';

import { FormEvent, useEffect, useState } from 'react';
import { adminRequest, describeAdminError } from '@/features/content/content-api';
import { HospitalBagLibraryPanel } from './library-panel';

type Category = {
  id: string;
  code: string;
  nameTr: string;
  nameEn: string;
  descriptionTr: string | null;
  descriptionEn: string | null;
  sortOrder: number;
  isActive: boolean;
};

type Item = {
  id: string;
  categoryId: string;
  code: string;
  nameTr: string;
  nameEn: string;
  descriptionTr: string | null;
  descriptionEn: string | null;
  quantity: number;
  unit: string | null;
  priority: string;
  sortOrder: number;
  isActive: boolean;
};

function CategoryCreate({ onCreated, onError }: { onCreated: () => Promise<void>; onError: (message: string) => void }) {
  const [code, setCode] = useState('');
  const [nameTr, setNameTr] = useState('');
  const [nameEn, setNameEn] = useState('');
  const [sortOrder, setSortOrder] = useState(40);

  async function submit(event: FormEvent) {
    event.preventDefault();
    try {
      await adminRequest('/admin/hospital-bag/categories', {
        method: 'POST',
        body: JSON.stringify({ code, nameTr, nameEn, sortOrder, isActive: true }),
      });
      setCode('');
      setNameTr('');
      setNameEn('');
      await onCreated();
    } catch (caught: unknown) {
      onError(describeAdminError(caught));
    }
  }

  return (
    <form className="stack" onSubmit={(event) => void submit(event)}>
      <label>Kod <input value={code} onChange={(event) => setCode(event.target.value)} /></label>
      <label>Türkçe ad <input value={nameTr} onChange={(event) => setNameTr(event.target.value)} /></label>
      <label>İngilizce ad <input value={nameEn} onChange={(event) => setNameEn(event.target.value)} /></label>
      <label>Sıra <input type="number" value={sortOrder} onChange={(event) => setSortOrder(Number(event.target.value))} /></label>
      <button type="submit">Kategori ekle</button>
    </form>
  );
}

const emptyItem = {
  categoryId: '',
  code: '',
  nameTr: '',
  nameEn: '',
  descriptionTr: '',
  descriptionEn: '',
  quantity: 1,
  unit: 'piece',
  priority: 'RECOMMENDED',
  sortOrder: 10,
  isActive: true,
};

export default function HospitalBagAdminPage() {
  const [categories, setCategories] = useState<Category[]>([]);
  const [items, setItems] = useState<Item[]>([]);
  const [message, setMessage] = useState('Yükleniyor…');
  const [draft, setDraft] = useState({ ...emptyItem, id: '' });

  useEffect(() => {
    void load();
  }, []);

  async function load() {
    try {
      const result = await adminRequest<{ categories: Category[]; items: Item[] }>('/admin/hospital-bag');
      setCategories(result.categories);
      setItems(result.items);
      setMessage(result.items.length === 0 ? 'Hazır ürün yok. Seed ayrıca çalıştırılır.' : '');
    } catch (caught: unknown) {
      setMessage(describeAdminError(caught));
    }
  }

  function edit(item: Item) {
    setDraft({
      id: item.id,
      categoryId: item.categoryId,
      code: item.code,
      nameTr: item.nameTr,
      nameEn: item.nameEn,
      descriptionTr: item.descriptionTr ?? '',
      descriptionEn: item.descriptionEn ?? '',
      quantity: item.quantity,
      unit: item.unit ?? 'piece',
      priority: item.priority,
      sortOrder: item.sortOrder,
      isActive: item.isActive,
    });
  }

  async function saveItem(event: FormEvent) {
    event.preventDefault();
    const body = {
      categoryId: draft.categoryId,
      code: draft.code,
      nameTr: draft.nameTr,
      nameEn: draft.nameEn,
      descriptionTr: draft.descriptionTr,
      descriptionEn: draft.descriptionEn,
      quantity: Number(draft.quantity),
      unit: draft.unit,
      priority: draft.priority,
      sortOrder: Number(draft.sortOrder),
      isActive: draft.isActive,
    };
    try {
      await adminRequest(draft.id ? `/admin/hospital-bag/items/${draft.id}` : '/admin/hospital-bag/items', {
        method: draft.id ? 'PATCH' : 'POST',
        body: JSON.stringify(body),
      });
      setDraft({ ...emptyItem, id: '' });
      await load();
    } catch (caught: unknown) {
      setMessage(describeAdminError(caught));
    }
  }

  async function saveCategory(category: Category) {
    try {
      await adminRequest(`/admin/hospital-bag/categories/${category.id}`, {
        method: 'PATCH',
        body: JSON.stringify({
          code: category.code,
          nameTr: category.nameTr,
          nameEn: category.nameEn,
          descriptionTr: category.descriptionTr ?? '',
          descriptionEn: category.descriptionEn ?? '',
          sortOrder: category.sortOrder,
          isActive: category.isActive,
        }),
      });
      await load();
    } catch (caught: unknown) {
      setMessage(describeAdminError(caught));
    }
  }

  return (
    <main className="stack">
      <h1>Doğum Çantası</h1>
      <p>Ürünler, kategoriler ve hazır listeler. Kullanıcı notları bu ekranda yoktur.</p>
      {message ? <p>{message}</p> : null}
      <section>
        <h2>Yeni kategori</h2>
        <CategoryCreate onCreated={load} onError={setMessage} />
      </section>
      <section>
        <h2>Kategoriler</h2>
        {categories.map((category) => (
          <form key={category.id} className="stack" onSubmit={(event) => { event.preventDefault(); void saveCategory(category); }}>
            <label>Türkçe ad <input value={category.nameTr} onChange={(event) => setCategories((rows) => rows.map((row) => row.id === category.id ? { ...row, nameTr: event.target.value } : row))} /></label>
            <label>İngilizce ad <input value={category.nameEn} onChange={(event) => setCategories((rows) => rows.map((row) => row.id === category.id ? { ...row, nameEn: event.target.value } : row))} /></label>
            <label>Sıra <input type="number" value={category.sortOrder} onChange={(event) => setCategories((rows) => rows.map((row) => row.id === category.id ? { ...row, sortOrder: Number(event.target.value) } : row))} /></label>
            <label><input type="checkbox" checked={category.isActive} onChange={(event) => setCategories((rows) => rows.map((row) => row.id === category.id ? { ...row, isActive: event.target.checked } : row))} /> Aktif</label>
            <button type="submit">Kategoriyi kaydet</button>
          </form>
        ))}
      </section>
      <section>
        <h2>{draft.id ? 'Ürünü düzenle' : 'Yeni ürün'}</h2>
        <form className="stack" onSubmit={(event) => void saveItem(event)}>
          <label>Kategori
            <select value={draft.categoryId} onChange={(event) => setDraft({ ...draft, categoryId: event.target.value })}>
              <option value="">Seçin</option>
              {categories.map((category) => <option key={category.id} value={category.id}>{category.nameTr}</option>)}
            </select>
          </label>
          <label>Kod <input value={draft.code} onChange={(event) => setDraft({ ...draft, code: event.target.value })} /></label>
          <label>Türkçe ad <input value={draft.nameTr} onChange={(event) => setDraft({ ...draft, nameTr: event.target.value })} /></label>
          <label>İngilizce ad <input value={draft.nameEn} onChange={(event) => setDraft({ ...draft, nameEn: event.target.value })} /></label>
          <label>Açıklama <input value={draft.descriptionTr} onChange={(event) => setDraft({ ...draft, descriptionTr: event.target.value })} /></label>
          <label>English note <input value={draft.descriptionEn} onChange={(event) => setDraft({ ...draft, descriptionEn: event.target.value })} /></label>
          <label>Miktar <input type="number" min={0} max={99} value={draft.quantity} onChange={(event) => setDraft({ ...draft, quantity: Number(event.target.value) })} /></label>
          <label>Birim
            <select value={draft.unit} onChange={(event) => setDraft({ ...draft, unit: event.target.value })}>
              {['piece', 'pair', 'pack', 'small_pack', 'set', 'list', 'as_needed'].map((unit) => <option key={unit}>{unit}</option>)}
            </select>
          </label>
          <label>Öncelik
            <select value={draft.priority} onChange={(event) => setDraft({ ...draft, priority: event.target.value })}>
              <option value="ESSENTIAL">Öncelikli</option>
              <option value="RECOMMENDED">Önerilen</option>
              <option value="OPTIONAL">İsteğe bağlı</option>
            </select>
          </label>
          <label>Sıra <input type="number" value={draft.sortOrder} onChange={(event) => setDraft({ ...draft, sortOrder: Number(event.target.value) })} /></label>
          <label><input type="checkbox" checked={draft.isActive} onChange={(event) => setDraft({ ...draft, isActive: event.target.checked })} /> Aktif</label>
          <button type="submit">Ürünü kaydet</button>
        </form>
      </section>
      <section>
        <h2>Hazır ürünler</h2>
        <ul>
          {items.map((item) => (
            <li key={item.id}>
              <button type="button" onClick={() => edit(item)}>{item.nameTr}</button>
              {' '}{item.priority} · {item.quantity} {item.unit} · {item.isActive ? 'aktif' : 'pasif'}
            </li>
          ))}
        </ul>
      </section>
      <HospitalBagLibraryPanel />
    </main>
  );
}
