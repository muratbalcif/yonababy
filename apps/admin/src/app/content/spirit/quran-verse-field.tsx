'use client';

import { useState } from 'react';
import { adminRequest, describeAdminError } from '@/features/content/content-api';

export type QuranVerseChoice = {
  id: string;
  verseKey: string;
  chapterName: string | null;
  verseNumber: number;
  arabicText: string;
  translationText: string;
  translationName: string;
};

export function QuranVerseField({
  selected,
  onSelect,
}: {
  selected: QuranVerseChoice | null;
  onSelect: (verse: QuranVerseChoice | null) => void;
}) {
  const [query, setQuery] = useState('');
  const [items, setItems] = useState<QuranVerseChoice[]>([]);
  const [message, setMessage] = useState('');

  async function search() {
    setMessage('Aranıyor…');
    try {
      const payload = await adminRequest<{ items: QuranVerseChoice[] }>(`/admin/quran/verses?q=${encodeURIComponent(query.trim())}`);
      setItems(payload.items);
      setMessage(payload.items.length === 0 ? 'Kayıt yok. Önce Kur’an eşitlemesi gerekir.' : '');
    } catch (caught: unknown) {
      setItems([]);
      setMessage(describeAdminError(caught));
    }
  }

  return (
    <div>
      <label>
        Kur’an ayeti
        <input value={query} onChange={(event) => setQuery(event.target.value)} placeholder="94:5" />
      </label>
      <button type="button" onClick={() => void search()}>Ara</button>
      {selected ? (
        <p>
          {selected.verseKey}
          <br />
          {selected.arabicText}
          <br />
          {selected.translationText}
          <br />
          <button type="button" onClick={() => onSelect(null)}>Seçimi kaldır</button>
        </p>
      ) : null}
      {items.map((item) => (
        <p key={item.id}>
          {item.verseKey}
          <br />
          {item.arabicText}
          <br />
          {item.translationText}
          <br />
          <button type="button" onClick={() => onSelect(item)}>Bu ayeti seç</button>
        </p>
      ))}
      {message ? <p>{message}</p> : null}
    </div>
  );
}
