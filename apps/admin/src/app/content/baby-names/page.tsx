'use client';

import Link from 'next/link';
import { FormEvent, useEffect, useState } from 'react';
import { genderLabel, loadBabyNames, setBabyNameActive, type NameRow } from './client';

export default function BabyNamesPage() {
  const [rows, setRows] = useState<NameRow[]>([]);
  const [cursor, setCursor] = useState<string | null>(null);
  const [message, setMessage] = useState('Yükleniyor…');
  const [canEdit, setCanEdit] = useState(false);
  const [canPublish, setCanPublish] = useState(false);
  const [canArchive, setCanArchive] = useState(false);
  const [search, setSearch] = useState('');

  useEffect(() => {
    void refresh('', null, false);
  }, []);

  async function refresh(nextSearch: string, nextCursor: string | null, append: boolean) {
    try {
      const result = await loadBabyNames(nextSearch, nextCursor);
      setCanEdit(result.canEdit);
      setCanPublish(result.canPublish);
      setCanArchive(result.canArchive);
      setRows(append ? (current) => [...current, ...result.items] : result.items);
      setCursor(result.nextCursor);
      setMessage(result.items.length === 0 && !append ? 'Kayıt yok.' : '');
    } catch (caught: unknown) {
      setMessage(caught instanceof Error ? caught.message : 'Liste alınamadı.');
    }
  }

  async function act(id: string, action: 'publish' | 'archive') {
    try {
      await setBabyNameActive(id, action);
      await refresh(search, null, false);
    } catch (caught: unknown) {
      setMessage(caught instanceof Error ? caught.message : 'İşlem tamamlanamadı.');
    }
  }

  function onSearch(event: FormEvent) {
    event.preventDefault();
    void refresh(search, null, false);
  }

  return (
    <section>
      <header className="page-head">
        <div>
          <h1>Bebek isimleri</h1>
          <p className="lede">Yeni isim yayında başlamaz. Anlam boş bırakılırsa kayıt anlam taşımaz.</p>
        </div>
        {canEdit ? <Link className="primary" href="/content/baby-names/new">Yeni isim ekle</Link> : null}
      </header>
      {message ? <p className="status">{message}</p> : null}
      <form className="stack" onSubmit={onSearch}>
        <label>
          Ara
          <input value={search} onChange={(event) => setSearch(event.target.value)} />
        </label>
        <button type="submit">Listele</button>
      </form>
      <ul className="records">
        {rows.map((row) => (
          <li key={row.id}>
            {row.name} · {genderLabel(row.gender)} · {row.isActive ? 'Yayında' : 'Taslak'}
            {row.traits.length > 0 ? ` · ${row.traits.map((trait) => trait.name).join(', ')}` : ''}
            {row.meaning ? ` · ${row.meaning}` : ''}
            <div className="row-actions">
              {canEdit ? <Link href={`/content/baby-names/${row.id}`}>Düzenle</Link> : null}
              {canPublish && !row.isActive ? (
                <button type="button" onClick={() => void act(row.id, 'publish')}>Yayınla</button>
              ) : null}
              {canArchive && row.isActive ? (
                <button type="button" onClick={() => void act(row.id, 'archive')}>Yayından al</button>
              ) : null}
            </div>
          </li>
        ))}
      </ul>
      {cursor ? (
        <button type="button" onClick={() => void refresh(search, cursor, true)}>Daha fazla</button>
      ) : null}
    </section>
  );
}
