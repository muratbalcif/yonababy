/**
 * Tanıtım sitesinin tek bağlantı kaynağı.
 * Google Play, gizlilik ve site adresi repoda yok. Tahmini adres yazılmaz.
 * Değer yalnızca https ile başlayan ortam değişkeninden okunur.
 */

function httpsUrl(name: string): string {
  const value = process.env[name]?.trim() ?? '';
  return value.startsWith('https://') ? value : '';
}

export const playStoreUrl = httpsUrl('NEXT_PUBLIC_PLAY_STORE_URL');
export const privacyPolicyUrl = httpsUrl('NEXT_PUBLIC_PRIVACY_POLICY_URL');
export const siteOrigin = httpsUrl('NEXT_PUBLIC_SITE_ORIGIN');

export function isPublicSite(pathname: string): boolean {
  return pathname === '/site' || pathname.startsWith('/site/');
}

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
    image: '',
    alt: '',
    width: 0,
    height: 0,
  },
  {
    id: 'week',
    title: 'Haftalık gelişim',
    detail: 'Bebeğin bu haftası',
    image: '',
    alt: '',
    width: 0,
    height: 0,
  },
  {
    id: 'journal',
    title: 'Anı günlüğü',
    detail: 'Sana ait notlar',
    image: '',
    alt: '',
    width: 0,
    height: 0,
  },
  {
    id: 'spirit',
    title: 'Manevi yolculuk',
    detail: 'İsteğe bağlı durak',
    image: '',
    alt: '',
    width: 0,
    height: 0,
  },
];
