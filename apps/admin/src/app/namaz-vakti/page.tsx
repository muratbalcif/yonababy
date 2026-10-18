'use client';

import { useEffect, useState } from 'react';
import { adminRequest } from '@/features/content/content-api';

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
            onClick={() => setTab(item.id)}
          >
            {item.label}
          </button>
        ))}
      </div>
      <article>
        <h2>{selected.title}</h2>
        <p>{selected.description}</p>
        <ul className="records">
          {selected.actions.map((item) => <li key={item}>{item}</li>)}
        </ul>
        <p className="status">
          Bu bölümün arayüzü hazır. Kayıt oluşturma, düzenleme ve yayımlama işlemleri
          ayrı Namaz Vakti API yetkilendirmesi ve veri modeli tamamlandıktan sonra açılacak.
        </p>
      </article>
    </section>
  );
}
