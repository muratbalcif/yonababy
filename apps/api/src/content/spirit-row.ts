import type { QuranVerseView, SpiritCatalogRow } from '@yonababy/shared';

export const spiritInclude = {
  sources: true,
  spiritMeta: { include: { theme: true, quranVerse: true } },
} as const;

type SpiritRow = {
  id: string;
  type: string;
  status: string;
  title: string;
  summary: string | null;
  body: string;
  sources: SpiritCatalogRow['sources'];
  spiritMeta: {
    arabicText: string | null;
    transliteration: string | null;
    mealSource: string | null;
    surahName: string | null;
    surahNumber: number | null;
    ayahNumber: number | null;
    weekStart: number | null;
    weekEnd: number | null;
    purpose: string | null;
    priority: number;
    verifiedAt?: Date | null;
    turkishTranslationStatus?: string | null;
    theme: { label: string; slug: string } | null;
    quranVerse: {
      verseKey: string;
      chapterNumber: number;
      verseNumber: number;
      chapterName: string | null;
      arabicText: string;
      translationText: string;
      translationName: string;
      source: string;
    } | null;
  } | null;
};

export function toSpiritCatalogRow(row: SpiritRow): SpiritCatalogRow {
  return {
    id: row.id,
    type: row.type,
    status: row.status,
    title: row.title,
    summary: row.summary,
    body: row.body,
    sources: row.sources,
    arabicText: row.spiritMeta?.arabicText,
    transliteration: row.spiritMeta?.transliteration,
    mealSource: row.spiritMeta?.mealSource,
    surahName: row.spiritMeta?.surahName,
    surahNumber: row.spiritMeta?.surahNumber,
    ayahNumber: row.spiritMeta?.ayahNumber,
    theme: row.spiritMeta?.theme?.label,
    weekStart: row.spiritMeta?.weekStart,
    weekEnd: row.spiritMeta?.weekEnd,
    purpose: row.spiritMeta?.purpose,
    priority: row.spiritMeta?.priority,
    themeSlug: row.spiritMeta?.theme?.slug,
    verified: row.type === 'hadis' ? Boolean(row.spiritMeta?.verifiedAt) : true,
    translationApproved: row.type === 'hadis' ? row.spiritMeta?.turkishTranslationStatus === 'APPROVED' : true,
    quranVerse: publicVerse(row.spiritMeta?.quranVerse),
  };
}

function publicVerse(verse: NonNullable<SpiritRow['spiritMeta']>['quranVerse'] | undefined): QuranVerseView | null {
  if (!verse) {
    return null;
  }
  return {
    verseKey: verse.verseKey,
    chapterNumber: verse.chapterNumber,
    verseNumber: verse.verseNumber,
    chapterName: verse.chapterName ?? '',
    arabicText: verse.arabicText,
    translationText: verse.translationText,
    translationName: verse.translationName,
    source: verse.source,
  };
}
