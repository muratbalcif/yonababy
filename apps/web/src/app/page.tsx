import type { Metadata } from 'next';
import { connection } from 'next/server';
import { LandingPage } from '@/site/landing';
import { siteOrigin } from '@/site/site-config';

const title = 'yonababy — Bir mucize büyüyor';
const description =
  'Bebeğinin gelişimini takip et, güzel anılarını biriktir ve bu özel yolculukta kendine zaman ayır.';

export const metadata: Metadata = {
  title,
  description,
  alternates: { canonical: '/' },
  openGraph: {
    title,
    description,
    locale: 'tr_TR',
    type: 'website',
    url: `${siteOrigin}/`,
  },
  twitter: {
    card: 'summary',
    title,
    description,
  },
};

export default async function HomePage() {
  await connection();
  return <LandingPage />;
}
