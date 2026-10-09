import type { Metadata } from 'next';
import { LandingPage } from '@/site/landing';
import { siteOrigin } from '@/site/site-config';

const title = 'yonababy — Bir mucize büyüyor';
const description =
  'Bebeğinin gelişimini takip et, güzel anılarını biriktir ve bu özel yolculukta kendine zaman ayır.';

export const metadata: Metadata = {
  title,
  description,
  ...(siteOrigin
    ? {
        metadataBase: new URL(siteOrigin),
        alternates: { canonical: '/site' },
      }
    : {}),
  openGraph: {
    title,
    description,
    locale: 'tr_TR',
    type: 'website',
    ...(siteOrigin ? { url: `${siteOrigin}/site` } : {}),
  },
  twitter: {
    card: 'summary',
    title,
    description,
  },
};

export default function SitePage() {
  return <LandingPage />;
}
