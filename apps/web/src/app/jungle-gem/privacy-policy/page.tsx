import type { Metadata } from 'next';
import { JungleGemPrivacy } from '@/site/jungle-gem-privacy';
import { siteOrigin } from '@/site/site-config';

export const metadata: Metadata = {
  title: 'Jungle Gem – Privacy Policy / Gizlilik Politikası',
  description: 'Jungle Gem – Block Puzzle gizlilik politikası / privacy policy',
  alternates: { canonical: '/jungle-gem/privacy-policy' },
  openGraph: {
    title: 'Jungle Gem – Privacy Policy / Gizlilik Politikası',
    description: 'Jungle Gem – Block Puzzle gizlilik politikası / privacy policy',
    url: `${siteOrigin}/jungle-gem/privacy-policy`,
  },
};

export default async function JungleGemPrivacyPolicyPage({
  searchParams,
}: {
  searchParams: Promise<{ lang?: string }>;
}) {
  const params = await searchParams;
  const initialLanguage = params.lang === 'en' ? 'en' : 'tr';

  return <JungleGemPrivacy initialLanguage={initialLanguage} />;
}
