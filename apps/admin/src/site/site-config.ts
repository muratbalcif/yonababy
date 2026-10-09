/**
 * Tanıtım sitesinin tek bağlantı kaynağı.
 * Google Play adresi ve veri sorumlusu bilgisi repoda yok. Tahmini adres yazılmaz.
 * Değer yalnızca ortam değişkeninden okunur. Adresler https ile başlamalıdır.
 */

function httpsUrl(name: string): string {
  const value = process.env[name]?.trim() ?? '';
  return value.startsWith('https://') ? value : '';
}

function plain(name: string): string {
  return process.env[name]?.trim() ?? '';
}

function contactEmail(name: string): string {
  const value = plain(name);
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value) ? value : '';
}

function calendarDate(name: string): string {
  const value = plain(name);
  return /^\d{4}-\d{2}-\d{2}$/.test(value) ? value : '';
}

export const playStoreUrl = httpsUrl('NEXT_PUBLIC_PLAY_STORE_URL');
export const siteOrigin = httpsUrl('NEXT_PUBLIC_SITE_ORIGIN');

/** Boş alanlar sayfada “doldurulacak” olarak kalır. Uydurulmuş tüzel bilgi yazılmaz. */
export const privacyControllerName = plain('NEXT_PUBLIC_PRIVACY_CONTROLLER_NAME');
export const privacyControllerAddress = plain('NEXT_PUBLIC_PRIVACY_CONTROLLER_ADDRESS');
export const privacyContactEmail = contactEmail('NEXT_PUBLIC_PRIVACY_CONTACT_EMAIL');
export const privacyEffectiveDate = calendarDate('NEXT_PUBLIC_PRIVACY_EFFECTIVE_DATE');
export const privacyHostingName = plain('NEXT_PUBLIC_PRIVACY_HOSTING_NAME');
export const privacyTransferBasis = plain('NEXT_PUBLIC_PRIVACY_TRANSFER_BASIS');

const publicPaths = new Set(['/site', '/gizlilik-politikasi']);

export function isPublicSite(pathname: string): boolean {
  if (publicPaths.has(pathname)) {
    return true;
  }
  return pathname.startsWith('/site/');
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
