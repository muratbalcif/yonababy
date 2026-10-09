import type { Metadata } from 'next';
import { PrivacyPage } from '@/site/privacy';
import { siteOrigin } from '@/site/site-config';

const title = 'Gizlilik Politikası — yonababy';
const description =
  'yonababy uygulaması ve tanıtım sitesinde işlenen hesap, gebelik, anı, forum, bildirim, reklam ve ölçüm verilerinin taslak açıklaması.';

export const metadata: Metadata = {
  title,
  description,
  ...(siteOrigin
    ? {
        metadataBase: new URL(siteOrigin),
        alternates: { canonical: '/gizlilik-politikasi' },
      }
    : {}),
  openGraph: {
    title,
    description,
    locale: 'tr_TR',
    type: 'website',
    ...(siteOrigin ? { url: `${siteOrigin}/gizlilik-politikasi` } : {}),
  },
};

export default function PrivacyPolicyRoute() {
  return <PrivacyPage />;
}
