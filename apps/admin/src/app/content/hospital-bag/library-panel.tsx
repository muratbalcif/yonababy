'use client';

import { FormEvent, useEffect, useState } from 'react';
import { adminRequest, describeAdminError } from '@/features/content/content-api';

type Item = { id: string; nameTr: string };
type ListRow = {
  id: string;
  code: string;
  titleTr: string;
  titleEn: string;
  descriptionTr: string | null;
  descriptionEn: string | null;
  sortOrder: number;
  isActive: boolean;
  itemIds: string[];
};
type GuideRow = {
  id: string;
  code: string;
  titleTr: string;
  titleEn: string;
  bodyTr: string;
  bodyEn: string;
  sortOrder: number;
  isActive: boolean;
};

const emptyList = { id: '', code: '', titleTr: '', titleEn: '', descriptionTr: '', descriptionEn: '', sortOrder: 60, isActive: true, itemIds: [] as string[] };
const emptyGuide = { id: '', code: '', titleTr: '', titleEn: '', bodyTr: '', bodyEn: '', sortOrder: 80, isActive: true };

export function HospitalBagLibraryPanel({ mode = 'lists' }: { mode?: 'lists' | 'guides' }) {
  const [items, setItems] = useState<Item[]>([]);
  const [lists, setLists] = useState<ListRow[]>([]);
  const [guides, setGuides] = useState<GuideRow[]>([]);
  const [list, setList] = useState(emptyList);
  const [guide, setGuide] = useState(emptyGuide);
  const [message, setMessage] = useState('');

  useEffect(() => {
    void load();
  }, []);

  async function load() {
    try {
      const result = await adminRequest<{ items: Item[]; lists: ListRow[]; guides: GuideRow[] }>('/admin/hospital-bag');
      setItems(result.items);
      setLists(result.lists);
      setGuides(result.guides);
      setMessage('');
    } catch (caught: unknown) {
      setMessage(describeAdminError(caught));
    }
  }

  async function saveList(event: FormEvent) {
    event.preventDefault();
    const body = {
      code: list.code,
      titleTr: list.titleTr,
      titleEn: list.titleEn,
      descriptionTr: list.descriptionTr,
      descriptionEn: list.descriptionEn,
      sortOrder: Number(list.sortOrder),
      isActive: list.isActive,
    };
    try {
      const saved = await adminRequest<{ id: string }>(list.id ? `/admin/hospital-bag/lists/${list.id}` : '/admin/hospital-bag/lists', {
        method: list.id ? 'PATCH' : 'POST',
        body: JSON.stringify(body),
      });
      await adminRequest(`/admin/hospital-bag/lists/${saved.id}/items`, {
        method: 'PUT',
        body: JSON.stringify({ itemIds: list.itemIds }),
      });
      setList(emptyList);
      await load();
    } catch (caught: unknown) {
      setMessage(describeAdminError(caught));
    }
  }

  async function saveGuide(event: FormEvent) {
    event.preventDefault();
    const body = {
      code: guide.code,
      titleTr: guide.titleTr,
      titleEn: guide.titleEn,
      bodyTr: guide.bodyTr,
      bodyEn: guide.bodyEn,
      sortOrder: Number(guide.sortOrder),
      isActive: guide.isActive,
    };
    try {
      await adminRequest(guide.id ? `/admin/hospital-bag/guides/${guide.id}` : '/admin/hospital-bag/guides', {
        method: guide.id ? 'PATCH' : 'POST',
        body: JSON.stringify(body),
      });
      setGuide(emptyGuide);
      await load();
    } catch (caught: unknown) {
      setMessage(describeAdminError(caught));
    }
  }

  function move(id: string, direction: -1 | 1) {
    const index = list.itemIds.indexOf(id);
    const next = index + direction;
    if (index < 0 || next < 0 || next >= list.itemIds.length) return;
    const itemIds = [...list.itemIds];
    const [picked] = itemIds.splice(index, 1);
    if (!picked) return;
    itemIds.splice(next, 0, picked);
    setList({ ...list, itemIds });
  }

  return (
    <section className="hb-panel hb-library">
      <h2>{mode === "lists" ? "Hazır Listeler" : "Öneriler"}</h2>
      {message ? <p>{message}</p> : null}
      {mode === "lists" && <form className="stack" onSubmit={(event) => void saveList(event)}>
        <label>Kod <input value={list.code} onChange={(event) => setList({ ...list, code: event.target.value })} /></label>
        <label>Türkçe başlık <input value={list.titleTr} onChange={(event) => setList({ ...list, titleTr: event.target.value })} /></label>
        <label>İngilizce başlık <input value={list.titleEn} onChange={(event) => setList({ ...list, titleEn: event.target.value })} /></label>
        <label>Açıklama <input value={list.descriptionTr} onChange={(event) => setList({ ...list, descriptionTr: event.target.value })} /></label>
        <label>English note <input value={list.descriptionEn} onChange={(event) => setList({ ...list, descriptionEn: event.target.value })} /></label>
        <label>Sıra <input type="number" value={list.sortOrder} onChange={(event) => setList({ ...list, sortOrder: Number(event.target.value) })} /></label>
        <label><input type="checkbox" checked={list.isActive} onChange={(event) => setList({ ...list, isActive: event.target.checked })} /> Aktif</label>
        <p>Listedeki ürünler</p>
        {list.itemIds.map((id) => (
          <p key={id}>
            {items.find((item) => item.id === id)?.nameTr ?? id}
            {' '}
            <button type="button" onClick={() => move(id, -1)}>Yukarı</button>
            {' '}
            <button type="button" onClick={() => move(id, 1)}>Aşağı</button>
            {' '}
            <button type="button" onClick={() => setList({ ...list, itemIds: list.itemIds.filter((item) => item !== id) })}>Çıkar</button>
          </p>
        ))}
        <label>Ürün ekle
          <select value="" onChange={(event) => {
            const id = event.target.value;
            if (id && !list.itemIds.includes(id)) setList({ ...list, itemIds: [...list.itemIds, id] });
          }}>
            <option value="">Seçin</option>
            {items.map((item) => <option key={item.id} value={item.id}>{item.nameTr}</option>)}
          </select>
        </label>
        <button type="submit">Listeyi kaydet</button>
      </form>}
      {mode === "lists" && <ul>
        {lists.map((row) => (
          <li key={row.id}>
            <button type="button" onClick={() => setList({
              id: row.id,
              code: row.code,
              titleTr: row.titleTr,
              titleEn: row.titleEn,
              descriptionTr: row.descriptionTr ?? '',
              descriptionEn: row.descriptionEn ?? '',
              sortOrder: row.sortOrder,
              isActive: row.isActive,
              itemIds: row.itemIds,
            })}>{row.titleTr}</button>
            {' '}{row.itemIds.length} ürün · {row.isActive ? 'aktif' : 'pasif'}
          </li>
        ))}
      </ul>}

      {mode === "guides" && <form className="stack" onSubmit={(event) => void saveGuide(event)}>
        <label>Kod <input value={guide.code} onChange={(event) => setGuide({ ...guide, code: event.target.value })} /></label>
        <label>Türkçe başlık <input value={guide.titleTr} onChange={(event) => setGuide({ ...guide, titleTr: event.target.value })} /></label>
        <label>İngilizce başlık <input value={guide.titleEn} onChange={(event) => setGuide({ ...guide, titleEn: event.target.value })} /></label>
        <label>Türkçe metin <textarea value={guide.bodyTr} onChange={(event) => setGuide({ ...guide, bodyTr: event.target.value })} /></label>
        <label>English text <textarea value={guide.bodyEn} onChange={(event) => setGuide({ ...guide, bodyEn: event.target.value })} /></label>
        <label>Sıra <input type="number" value={guide.sortOrder} onChange={(event) => setGuide({ ...guide, sortOrder: Number(event.target.value) })} /></label>
        <label><input type="checkbox" checked={guide.isActive} onChange={(event) => setGuide({ ...guide, isActive: event.target.checked })} /> Aktif</label>
        <button type="submit">Öneriyi kaydet</button>
      </form>}
      {mode === "guides" && <ul>
        {guides.map((row) => (
          <li key={row.id}>
            <button type="button" onClick={() => setGuide({
              id: row.id,
              code: row.code,
              titleTr: row.titleTr,
              titleEn: row.titleEn,
              bodyTr: row.bodyTr,
              bodyEn: row.bodyEn,
              sortOrder: row.sortOrder,
              isActive: row.isActive,
            })}>{row.titleTr}</button>
            {' '}{row.isActive ? 'aktif' : 'pasif'}
          </li>
        ))}
      </ul>}
    </section>
  );
}
