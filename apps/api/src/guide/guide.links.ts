export const PRENATAL_GUIDE_SLUGS: Record<string, string> = {
  FIRST_VISIT: 'gebelikte-ilk-izlem',
  CBC: 'gebelikte-tam-kan-sayimi',
  BLOOD_GROUP: 'kan-grubu-ve-rh',
  URINE: 'gebelikte-idrar-testleri',
  INFECTION: 'gebelikte-enfeksiyon-degerlendirmeleri',
  COMBINED: 'ilk-muayenede-degerlendirme',
  TRIPLE: 'ikinci-gebelik-izlemi',
  QUAD: 'ikinci-gebelik-izlemi',
  AFP: 'ikinci-gebelik-izlemi',
  ANOMALY_US: 'ikinci-gebelik-izlemi',
  GLUCOSE: 'gebelikte-kan-sekeri',
  FOLLOW_UP_LABS: 'gebelikte-tam-kan-sayimi',
  RH_FOLLOW: 'kan-grubu-ve-rh',
  GROWTH: 'gebelikte-kilo-takibi',
  BIRTH_REVIEW: 'dorduncu-gebelik-izlemi',
};

export function prenatalGuideSlug(code: string | null | undefined): string | null {
  if (!code) {
    return null;
  }
  return PRENATAL_GUIDE_SLUGS[code] ?? null;
}
