'use client';

import { FormEvent, useEffect, useState } from 'react';
import { babyNameTraits, type BabyNameTraitKey } from '@yonababy/shared';
import { adminRequest, fetchAccess, readAdminToken } from '@/features/content/content-api';

type NameRow = {
  id: string;
  name: string;
  gender: string;
  origin: string | null;
  meaning: string | null;
  isActive: boolean;
  traits: Array<{ key: string; name: string }>;
};

const genders = [
  { key: 'female', label: 'Kız' },
  { key: 'male', label: 'Erkek' },
  { key: 'unisex', label: 'Unisex' },
  { key: 'unknown', label: 'Bilinmiyor' },
];

export default function BabyNamesPage() {
  const [rows, setRows] = useState<NameRow[]>([]);
  const [cursor, setCursor] = useState<string | null>(null);
  const [message, setMessage] = useState('Yükleniyor…');
  const [canEdit, setCanEdit] = useState(false);
  const [canPublish, setCanPublish] = useState(false);
  const [canArchive, setCanArchive] = useState(false);
  const [search, setSearch] = useState('');
  const [editing, setEditing] = useState<string | null>(null);
  const [name, setName] = useState('');
  const [gender, setGender] = useState('unknown');
  const [origin, setOrigin] = useState('');
  const [meaning, setMeaning] = useState('');
  const [traits, setTraits] = useState<BabyNameTraitKey[]>([]);

  useEffect(() => {
    void load('', null, setRows, setCursor, setMessage, setCanEdit, setCanPublish, setCanArchive);
  }, []);

  function toggleTrait(key: BabyNameTraitKey) {
    setTraits((current) => {
      if (current.includes(key)) {
        return current.filter((item) => item !== key);
      }
      if (current.length >= 3) {
        return current;
      }
      return [...current, key];
    });
  }

  async function onSave(event: FormEvent) {
    event.preventDefault();
    setMessage('Kaydediliyor…');
    try {
      const body = { name, gender, origin, meaning, traits };
      if (editing) {
        await adminRequest(`/admin/baby-names/${editing}`, { method: 'PATCH', body: JSON.stringify(body) });
      } else {
        await adminRequest('/admin/baby-names', { method: 'POST', body: JSON.stringify(body) });
      }
      clearForm(setEditing, setName, setGender, setOrigin, setMeaning, setTraits);
      await load(search, null, setRows, setCursor, setMessage, setCanEdit, setCanPublish, setCanArchive);
    } catch (caught: unknown) {
      setMessage(caught instanceof Error ? caught.message : 'Kayıt tamamlanamadı.');
    }
  }

  return (
    <section>
      <h1>Bebek isimleri</h1>
      <p className="lede">Yeni isim yayında başlamaz. Anlam boş bırakılırsa kayıt anlam taşımaz.</p>
      <p className="status">{message}</p>
      {canEdit ? (
        <form className="stack" onSubmit={onSave}>
          <label>
            İsim
            <input value={name} onChange={(event) => setName(event.target.value)} required />
          </label>
          <label>
            Cinsiyet
            <select value={gender} onChange={(event) => setGender(event.target.value)}>
              {genders.map((item) => (
                <option key={item.key} value={item.key}>{item.label}</option>
              ))}
            </select>
          </label>
          <label>
            Köken
            <input value={origin} onChange={(event) => setOrigin(event.target.value)} />
          </label>
          <label>
            Anlam
            <textarea value={meaning} onChange={(event) => setMeaning(event.target.value)} />
          </label>
          <fieldset>
            <legend>Özellik, en fazla 3</legend>
            {babyNameTraits.map((trait) => (
              <label key={trait.key}>
                <input
                  type="checkbox"
                  checked={traits.includes(trait.key)}
                  onChange={() => toggleTrait(trait.key)}
                />
                {trait.name}
              </label>
            ))}
          </fieldset>
          <button type="submit">{editing ? 'Kaydı güncelle' : 'Taslak kaydet'}</button>
        </form>
      ) : null}
      <form
        className="stack"
        onSubmit={(event) => {
          event.preventDefault();
          void load(search, null, setRows, setCursor, setMessage, setCanEdit, setCanPublish, setCanArchive);
        }}
      >
        <label>
          Ara
          <input value={search} onChange={(event) => setSearch(event.target.value)} />
        </label>
        <button type="submit">Listele</button>
      </form>
      <ul className="records">
        {rows.map((row) => (
          <li key={row.id}>
            {row.name} · {genders.find((item) => item.key === row.gender)?.label ?? row.gender} · {row.isActive ? 'Yayında' : 'Taslak'}
            {row.traits.length > 0 ? ` · ${row.traits.map((trait) => trait.name).join(', ')}` : ''}
            {row.meaning ? ` · ${row.meaning}` : ''}
            <div className="row-actions">
              {canEdit ? (
                <button
                  type="button"
                  onClick={() => {
                    setEditing(row.id);
                    setName(row.name);
                    setGender(row.gender);
                    setOrigin(row.origin ?? '');
                    setMeaning(row.meaning ?? '');
                    setTraits(row.traits.map((trait) => trait.key).filter(isTraitKey));
                  }}
                >
                  Düzenle
                </button>
              ) : null}
              {canPublish && !row.isActive ? (
                <button type="button" onClick={() => void act(row.id, 'publish', search, setRows, setCursor, setMessage, setCanEdit, setCanPublish, setCanArchive)}>Yayınla</button>
              ) : null}
              {canArchive && row.isActive ? (
                <button type="button" onClick={() => void act(row.id, 'archive', search, setRows, setCursor, setMessage, setCanEdit, setCanPublish, setCanArchive)}>Yayından al</button>
              ) : null}
            </div>
          </li>
        ))}
      </ul>
      {cursor ? (
        <button type="button" onClick={() => void load(search, cursor, setRows, setCursor, setMessage, setCanEdit, setCanPublish, setCanArchive, true)}>
          Daha fazla
        </button>
      ) : null}
    </section>
  );
}

function isTraitKey(key: string): key is BabyNameTraitKey {
  return babyNameTraits.some((trait) => trait.key === key);
}

function clearForm(
  setEditing: (value: string | null) => void,
  setName: (value: string) => void,
  setGender: (value: string) => void,
  setOrigin: (value: string) => void,
  setMeaning: (value: string) => void,
  setTraits: (value: BabyNameTraitKey[]) => void,
) {
  setEditing(null);
  setName('');
  setGender('unknown');
  setOrigin('');
  setMeaning('');
  setTraits([]);
}

async function load(
  search: string,
  cursor: string | null,
  setRows: (rows: NameRow[] | ((current: NameRow[]) => NameRow[])) => void,
  setCursor: (cursor: string | null) => void,
  setMessage: (message: string) => void,
  setCanEdit: (value: boolean) => void,
  setCanPublish: (value: boolean) => void,
  setCanArchive: (value: boolean) => void,
  append = false,
) {
  if (!readAdminToken()) {
    setMessage('Önce yönetim girişi yapın.');
    return;
  }
  try {
    const access = await fetchAccess();
    if (!access.permissions.includes('content.view')) {
      throw new Error('İçerik yetkisi yok. Sahte inceleyen kimliği açılmaz.');
    }
    setCanEdit(access.permissions.includes('content.edit'));
    setCanPublish(access.permissions.includes('content.publish'));
    setCanArchive(access.permissions.includes('content.archive'));
    const params = new URLSearchParams();
    if (search.trim()) params.set('search', search.trim());
    if (cursor) params.set('cursor', cursor);
    const query = params.size > 0 ? `?${params.toString()}` : '';
    const result = await adminRequest<{ items: NameRow[]; nextCursor: string | null }>(`/admin/baby-names${query}`);
    setRows(append ? (current) => [...current, ...result.items] : result.items);
    setCursor(result.nextCursor);
    setMessage(result.items.length === 0 ? 'Kayıt yok.' : '');
  } catch (caught: unknown) {
    setMessage(caught instanceof Error ? caught.message : 'Liste alınamadı.');
  }
}

async function act(
  id: string,
  action: 'publish' | 'archive',
  search: string,
  setRows: (rows: NameRow[] | ((current: NameRow[]) => NameRow[])) => void,
  setCursor: (cursor: string | null) => void,
  setMessage: (message: string) => void,
  setCanEdit: (value: boolean) => void,
  setCanPublish: (value: boolean) => void,
  setCanArchive: (value: boolean) => void,
) {
  try {
    await adminRequest(`/admin/baby-names/${id}/${action}`, { method: 'POST' });
    await load(search, null, setRows, setCursor, setMessage, setCanEdit, setCanPublish, setCanArchive);
  } catch (caught: unknown) {
    setMessage(caught instanceof Error ? caught.message : 'İşlem tamamlanamadı.');
  }
}
