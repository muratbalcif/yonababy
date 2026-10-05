import type { SpiritCatalogRow } from '@yonababy/shared';

export const spiritInclude = { sources: true, spiritMeta: { include: { theme: true } } } as const;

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
    theme: { label: string; slug: string } | null;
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
  };
}
