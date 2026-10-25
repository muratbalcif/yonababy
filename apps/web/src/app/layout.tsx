import type { Metadata } from 'next';
import { Plus_Jakarta_Sans } from 'next/font/google';
import type { ReactNode } from 'react';
import { siteOrigin } from '@/site/site-config';
import '@/site/site.css';

const sans = Plus_Jakarta_Sans({ subsets: ['latin', 'latin-ext'], display: 'swap' });

export const dynamic = 'force-dynamic';

export const metadata: Metadata = {
  metadataBase: new URL(siteOrigin),
  title: 'yonababy',
  description: 'Gebelik boyunca haftalık gelişim, anı günlüğü ve isteğe bağlı manevi içerik.',
};

export default function RootLayout({ children }: { children: ReactNode }) {
  return (
    <html lang="tr">
      <body className={sans.className}>{children}</body>
    </html>
  );
}
