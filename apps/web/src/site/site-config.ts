/**
 * Tanıtım sitesinin tek bağlantı kaynağı.
 * Google Play adresi ve veri sorumlusu bilgisi repoda yok. Tahmini adres yazılmaz.
 * Kanonik kök üretimde https://yonababy.com dur. Başka bir https kökü ortamdan gelir.
 */

const productionOrigin = 'https://yonababy.com';

function envValue(name: string): string {
  const value = process.env[name];
  return typeof value === 'string' ? value.trim() : '';
}

function firstValue(...names: string[]): string {
  for (const name of names) {
    const value = envValue(name);
    if (value) return value;
  }
  return '';
}

function httpsUrl(...names: string[]): string {
  const value = firstValue(...names);
  return value.startsWith('https://') ? value : '';
}

function plain(...names: string[]): string {
  return firstValue(...names);
}

function contactEmail(...names: string[]): string {
  const value = plain(...names);
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value) ? value : '';
}

function calendarDate(...names: string[]): string {
  const value = plain(...names);
  return /^\d{4}-\d{2}-\d{2}$/.test(value) ? value : '';
}

export const playStoreUrl = httpsUrl('PLAY_STORE_URL', 'NEXT_PUBLIC_PLAY_STORE_URL');
export const siteOrigin = httpsUrl('SITE_ORIGIN', 'NEXT_PUBLIC_SITE_ORIGIN') || productionOrigin;

/** Boş alanlar sayfada “doldurulacak” olarak kalır. Uydurulmuş tüzel bilgi yazılmaz. */
export const privacyControllerName = plain('PRIVACY_CONTROLLER_NAME', 'NEXT_PUBLIC_PRIVACY_CONTROLLER_NAME');
export const privacyControllerAddress = plain('PRIVACY_CONTROLLER_ADDRESS', 'NEXT_PUBLIC_PRIVACY_CONTROLLER_ADDRESS');
export const privacyContactEmail = contactEmail('PRIVACY_CONTACT_EMAIL', 'NEXT_PUBLIC_PRIVACY_CONTACT_EMAIL');
export const privacyEffectiveDate = calendarDate('PRIVACY_EFFECTIVE_DATE', 'NEXT_PUBLIC_PRIVACY_EFFECTIVE_DATE');
export const privacyHostingName = plain('PRIVACY_HOSTING_NAME', 'NEXT_PUBLIC_PRIVACY_HOSTING_NAME');
export const privacyTransferBasis = plain('PRIVACY_TRANSFER_BASIS', 'NEXT_PUBLIC_PRIVACY_TRANSFER_BASIS');

export type ScreenSlot = {
  id: string;
  title: string;
  detail: string;
  /** `public/site` altındaki gerçek ekran görüntüsü. Boşsa çerçeve boş kalır. */
  image: string;
  alt: string;
  width: number;
  height: number;
};

export const screenSlots: ScreenSlot[] = [
  {
    id: 'home',
    title: 'Ana sayfa',
    detail: 'Gebelik haftası',
    image: '/site/home.png',
    alt: 'Yonababy ana sayfa: hafta kartı, isim keşfi ve bebeğin bu haftası',
    width: 1080,
    height: 2400,
  },
  {
    id: 'week',
    title: 'Haftalık gelişim',
    detail: 'Bebeğin bu haftası',
    image: '/site/week.png',
    alt: 'Haftalık gelişim ekranı: hafta seçici, gelişim çizimi ve bebek notu',
    width: 1080,
    height: 2400,
  },
  {
    id: 'journal',
    title: 'Anı günlüğü',
    detail: 'Sana ait notlar',
    image: '/site/journal.png',
    alt: 'Anı günlüğü: henüz kayıt yokken ilk anı yazma ekranı',
    width: 1080,
    height: 2400,
  },
  {
    id: 'spirit',
    title: 'Manevi yolculuk',
    detail: 'İsteğe bağlı durak',
    image: '/site/spirit.png',
    alt: 'Manevi yolculuk: bugünün niyeti ve duası',
    width: 1080,
    height: 2400,
  },
];
