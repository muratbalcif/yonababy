/**
 * Tanıtım sitesinin tek bağlantı kaynağı.
 * Google Play adresi sabittir. Geçerli bir https ortam değeri varsa o kullanılır. Veri sorumlusu bilgisi uydurulmaz.
 * Kanonik kök üretimde https://yonababy.com dur. Başka bir https kökü ortamdan gelir.
 */

const productionOrigin = 'https://yonababy.com';

function envText(value: string | undefined): string {
  return typeof value === 'string' ? value.trim() : '';
}

/** Doğrudan `process.env.AD` Next tarafından derlemede gömülür. `env.AD` çalışma anında okunur. */
function runtimeText(name: string): string {
  const env = process.env;
  return envText(env[name]);
}

function firstText(...values: Array<string | undefined>): string {
  for (const value of values) {
    const text = envText(value);
    if (text) return text;
  }
  return '';
}

function httpsUrl(...values: Array<string | undefined>): string {
  const value = firstText(...values);
  return value.startsWith('https://') ? value : '';
}

function plain(...values: Array<string | undefined>): string {
  return firstText(...values);
}

function contactEmail(...values: Array<string | undefined>): string {
  const value = plain(...values);
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value) ? value : '';
}

function calendarDate(...values: Array<string | undefined>): string {
  const value = plain(...values);
  return /^\d{4}-\d{2}-\d{2}$/.test(value) ? value : '';
}

export const playStoreUrl = 'https://play.google.com/store/apps/details?id=com.yonababy.app';

export function readPlayStoreUrl(): string {
  return (
    httpsUrl(
      process.env.PLAY_STORE_URL,
      process.env.NEXT_PUBLIC_PLAY_STORE_URL,
      runtimeText('PLAY_STORE_URL'),
      runtimeText('NEXT_PUBLIC_PLAY_STORE_URL'),
    ) || playStoreUrl
  );
}

export const siteOrigin =
  httpsUrl(process.env.SITE_ORIGIN, process.env.NEXT_PUBLIC_SITE_ORIGIN, runtimeText('SITE_ORIGIN'), runtimeText('NEXT_PUBLIC_SITE_ORIGIN')) ||
  productionOrigin;

/** Boş alanlar sayfada “doldurulacak” olarak kalır. Uydurulmuş tüzel bilgi yazılmaz. */
export const privacyControllerName = plain(
  process.env.PRIVACY_CONTROLLER_NAME,
  process.env.NEXT_PUBLIC_PRIVACY_CONTROLLER_NAME,
  runtimeText('PRIVACY_CONTROLLER_NAME'),
  runtimeText('NEXT_PUBLIC_PRIVACY_CONTROLLER_NAME'),
);
export const privacyControllerAddress = plain(
  process.env.PRIVACY_CONTROLLER_ADDRESS,
  process.env.NEXT_PUBLIC_PRIVACY_CONTROLLER_ADDRESS,
  runtimeText('PRIVACY_CONTROLLER_ADDRESS'),
  runtimeText('NEXT_PUBLIC_PRIVACY_CONTROLLER_ADDRESS'),
);
export const privacyContactEmail = contactEmail(
  process.env.PRIVACY_CONTACT_EMAIL,
  process.env.NEXT_PUBLIC_PRIVACY_CONTACT_EMAIL,
  runtimeText('PRIVACY_CONTACT_EMAIL'),
  runtimeText('NEXT_PUBLIC_PRIVACY_CONTACT_EMAIL'),
);
export const privacyEffectiveDate = calendarDate(
  process.env.PRIVACY_EFFECTIVE_DATE,
  process.env.NEXT_PUBLIC_PRIVACY_EFFECTIVE_DATE,
  runtimeText('PRIVACY_EFFECTIVE_DATE'),
  runtimeText('NEXT_PUBLIC_PRIVACY_EFFECTIVE_DATE'),
);
export const privacyHostingName = plain(
  process.env.PRIVACY_HOSTING_NAME,
  process.env.NEXT_PUBLIC_PRIVACY_HOSTING_NAME,
  runtimeText('PRIVACY_HOSTING_NAME'),
  runtimeText('NEXT_PUBLIC_PRIVACY_HOSTING_NAME'),
);
export const privacyTransferBasis = plain(
  process.env.PRIVACY_TRANSFER_BASIS,
  process.env.NEXT_PUBLIC_PRIVACY_TRANSFER_BASIS,
  runtimeText('PRIVACY_TRANSFER_BASIS'),
  runtimeText('NEXT_PUBLIC_PRIVACY_TRANSFER_BASIS'),
);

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
