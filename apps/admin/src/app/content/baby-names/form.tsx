'use client';

import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { FormEvent, useEffect, useState } from 'react';
import { babyNameTraits, type BabyNameTraitKey } from '@yonababy/shared';
import { genders, isTraitKey, loadBabyName, readNameAccess, saveBabyName } from './client';

export function BabyNameForm({ id }: { id?: string }) {
  const router = useRouter();
  const [message, setMessage] = useState(id ? 'Yükleniyor…' : '');
  const [canEdit, setCanEdit] = useState(false);
  const [name, setName] = useState('');
  const [gender, setGender] = useState('unknown');
  const [origin, setOrigin] = useState('');
  const [meaning, setMeaning] = useState('');
  const [traits, setTraits] = useState<BabyNameTraitKey[]>([]);

  useEffect(() => {
    let cancelled = false;
    void readNameAccess().then(async (rights) => {
      if (cancelled) {
        return;
      }
      setCanEdit(rights.canEdit);
      if (!rights.canEdit) {
        setMessage('Bu hesap isim yazamaz.');
        return;
      }
      if (!id) {
        setMessage('');
        return;
      }
      const row = await loadBabyName(id);
      if (cancelled) {
        return;
      }
      setName(row.name);
      setGender(row.gender);
      setOrigin(row.origin ?? '');
      setMeaning(row.meaning ?? '');
      setTraits(row.traits.map((trait) => trait.key).filter(isTraitKey));
      setMessage('');
    }).catch((caught: unknown) => {
      if (!cancelled) {
        setMessage(caught instanceof Error ? caught.message : 'İsim alınamadı.');
      }
    });
    return () => {
      cancelled = true;
    };
  }, [id]);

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
      await saveBabyName(id ?? null, { name, gender, origin, meaning, traits });
      router.push('/content/baby-names');
    } catch (caught: unknown) {
      setMessage(caught instanceof Error ? caught.message : 'Kayıt tamamlanamadı.');
    }
  }

  return (
    <section>
      <p><Link href="/content/baby-names">Listeye dön</Link></p>
      <h1>{id ? 'İsmi düzenle' : 'Yeni isim'}</h1>
      <p className="lede">Yeni isim yayında başlamaz. Anlam boş bırakılırsa kayıt anlam taşımaz.</p>
      {message ? <p className="status">{message}</p> : null}
      {canEdit ? (
        <form className="stack" onSubmit={(event) => void onSave(event)}>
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
          <button type="submit">{id ? 'Kaydı güncelle' : 'Taslak kaydet'}</button>
        </form>
      ) : null}
    </section>
  );
}
