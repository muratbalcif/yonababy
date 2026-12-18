export const BABY_NAME_SEED_SOURCE = 'NUR catalog seed';

/** Tohumla gelen anlamlar kaynaktan kontrol edilmedi; editör metni değiştirene kadar uygulamaya gitmez. */
export function reviewedMeaning(
  meaning: string | null,
  sources: { sourceName: string; sourceMeaning: string | null }[],
): string | null {
  const seeded = sources.some((source) => source.sourceName === BABY_NAME_SEED_SOURCE && source.sourceMeaning === meaning);
  return seeded ? null : meaning;
}
