import { isHttpUrl, isPlainText, type EditorialStatus } from './editorial.js';
import { spiritJourneyRole } from './spirit-journey.js';

export const SPIRIT_TYPES = ['ayet', 'hadis', 'dua', 'editorial', 'zikir'] as const;

export type SpiritType = (typeof SPIRIT_TYPES)[number];

export type SpiritSourceView = {
  title: string;
  url: string | null;
  organization: string | null;
};

export type QuranVerseView = {
  verseKey: string;
  chapterNumber: number;
  verseNumber: number;
  chapterName: string;
  arabicText: string;
  translationText: string;
  translationName: string;
  source: string;
};

export type SpiritItemView = {
  id: string;
  type: SpiritType;
  title: string;
  summary: string;
  body: string;
  arabicText: string;
  turkishText: string;
  transliteration: string;
  mealSource: string;
  surahName: string;
  surahNumber: number | null;
  ayahNumber: number | null;
  theme: string;
  weekStart: number | null;
  weekEnd: number | null;
  purpose: string;
  priority: number;
  sources: SpiritSourceView[];
  quranVerse: QuranVerseView | null;
};

export type SpiritCatalogRow = {
  id: string;
  type: string;
  status: string;
  title: string;
  summary: string | null;
  body: string;
  sources: Array<{
    title: string | null;
    url: string | null;
    organization: string | null;
    reference: string;
  }>;
  arabicText?: string | null;
  transliteration?: string | null;
  mealSource?: string | null;
  surahName?: string | null;
  surahNumber?: number | null;
  ayahNumber?: number | null;
  theme?: string | null;
  weekStart?: number | null;
  weekEnd?: number | null;
  purpose?: string | null;
  priority?: number | null;
  themeSlug?: string | null;
  quranVerse?: QuranVerseView | null;
  verified?: boolean;
  translationApproved?: boolean;
};

export type SpiritDraft = {
  type: string;
  title: string;
  body: string;
  summary: string;
  arabicText: string;
  mealSource: string;
  surahName: string;
  surahNumber: number | null;
  ayahNumber: number | null;
  sources: Array<{ title: string; reference: string; url: string }>;
};

const arabicLetter = /[\u0600-\u06FF\u0750-\u077F\u08A0-\u08FF\uFB50-\uFDFF\uFE70-\uFEFF]/;

export function plainArabicText(value: string): string {
  const withoutTags = value.replace(/<[^>]*>/g, ' ');
  const decoded = withoutTags
    .replace(/&nbsp;/gi, ' ')
    .replace(/&amp;/gi, '&')
    .replace(/&lt;/gi, '<')
    .replace(/&gt;/gi, '>')
    .replace(/&quot;/gi, '"')
    .replace(/&#39;|&apos;/gi, "'");
  return decoded.replace(/<[^>]*>/g, ' ').replace(/\s+/g, ' ').trim();
}

export function arabicScriptIssues(value: string): string | null {
  const text = plainArabicText(value);
  if (!text) {
    return 'Arapça metin gerekli.';
  }
  if (text.includes('\uFFFD') || text.includes('<') || text.includes('>')) {
    return 'Arapça metin bozuk veya işaret içeriyor.';
  }
  if (!arabicLetter.test(text)) {
    return 'Arapça metin Arapça harf içermiyor.';
  }
  return null;
}

export function isSpiritType(value: string): value is SpiritType {
  return (SPIRIT_TYPES as readonly string[]).includes(value);
}

export function publicSpiritItem(row: SpiritCatalogRow): SpiritItemView | null {
  if (row.status !== 'published' || !isSpiritType(row.type)) {
    return null;
  }
  if (row.type === 'hadis' && (row.verified !== true || row.translationApproved !== true)) {
    return null;
  }
  const title = row.title.trim();
  const body = row.body.trim();
  if (!title || !body) {
    return null;
  }
  const sources = row.sources.flatMap((source) => {
    const sourceTitle = source.title?.trim() || source.reference.trim();
    if (!sourceTitle) {
      return [];
    }
    const url = source.url?.trim() || null;
    return [
      {
        title: sourceTitle,
        url,
        organization: source.organization?.trim() || null,
      },
    ];
  });
  if (sources.length === 0) {
    return null;
  }
  const verse = publicQuranVerse(row.quranVerse);
  const draft = spiritDraftFromRow(row, title, body, verse);
  if (spiritContentGaps(draft).length > 0) {
    return null;
  }
  return {
    id: row.id,
    type: row.type,
    title,
    summary: row.summary?.trim() ?? '',
    body,
    arabicText: plainArabicText(draft.arabicText),
    turkishText: row.type === 'hadis' ? body : '',
    transliteration: row.transliteration?.trim() ?? '',
    mealSource: draft.mealSource,
    surahName: draft.surahName,
    surahNumber: draft.surahNumber,
    ayahNumber: draft.ayahNumber,
    theme: row.theme?.trim() ?? '',
    weekStart: row.weekStart ?? null,
    weekEnd: row.weekEnd ?? null,
    purpose: spiritJourneyRole({ type: row.type, purpose: row.purpose ?? null }) ?? '',
    priority: row.priority ?? 0,
    sources,
    quranVerse: verse,
  };
}

export function spiritContentGaps(draft: SpiritDraft): string[] {
  const gaps: string[] = [];
  if (!isSpiritType(draft.type)) {
    gaps.push('Tür ayet, hadis, dua, editorial veya zikir olmalı.');
  }
  if (!draft.title.trim() || !isPlainText(draft.title) || !draft.body.trim() || !isPlainText(draft.body)) {
    gaps.push('Başlık ve metin düz yazı olmalı.');
  }
  if (draft.summary && !isPlainText(draft.summary)) {
    gaps.push('Özet düz yazı olmalı.');
  }
  if (draft.sources.length < 1 || draft.sources.some((source) => !source.title.trim() && !source.reference.trim())) {
    gaps.push('En az bir kaynak gerekli.');
  }
  if (draft.sources.some((source) => source.url.trim() !== '' && !isHttpUrl(source.url))) {
    gaps.push('Kaynak adresi http veya https olmalı.');
  }
  if (draft.type === 'ayet') {
    if (!draft.surahName.trim() || draft.surahNumber === null || draft.ayahNumber === null) {
      gaps.push('Sure adı, sure numarası ve ayet numarası gerekli.');
    }
    if (!draft.mealSource.trim() || !isPlainText(draft.mealSource)) {
      gaps.push('Meal kaynağı gerekli. Meal tek yorum olarak sunulmaz.');
    }
    const arabic = arabicScriptIssues(draft.arabicText);
    if (arabic) {
      gaps.push(arabic);
    }
  } else if (draft.arabicText.trim()) {
    const arabic = arabicScriptIssues(draft.arabicText);
    if (arabic) {
      gaps.push(arabic);
    }
  }
  return gaps;
}

export const SPIRIT_TRANSITIONS: Record<string, { from: EditorialStatus[]; to: EditorialStatus; permission: string }> = {
  submit: { from: ['draft', 'revision_requested'], to: 'review_requested', permission: 'content.edit' },
  review: { from: ['review_requested'], to: 'in_review', permission: 'content.review' },
  revise: { from: ['in_review'], to: 'revision_requested', permission: 'content.review' },
  approve: { from: ['in_review'], to: 'approved', permission: 'content.approve' },
  publish: { from: ['approved'], to: 'published', permission: 'content.publish' },
  archive: {
    from: ['draft', 'review_requested', 'in_review', 'revision_requested', 'approved', 'published'],
    to: 'archived',
    permission: 'content.archive',
  },
};

export function spiritActorBlock(
  action: string,
  actorId: string,
  authorId: string | null,
  approvedById: string | null,
  superAdmin = false,
): string | null {
  if (superAdmin) {
    return null;
  }
  if (action === 'approve' && authorId === actorId) {
    return 'İçeriği yazan kişi onaylayamaz.';
  }
  if (action === 'publish' && (!approvedById || approvedById === actorId)) {
    return 'Onaylayan kişi yayımlayamaz.';
  }
  return null;
}

function publicQuranVerse(verse: QuranVerseView | null | undefined): QuranVerseView | null {
  if (!verse) {
    return null;
  }
  const arabicText = verse.arabicText.trim();
  const translationText = verse.translationText.trim();
  const chapterName = verse.chapterName.trim();
  if (!verse.verseKey.trim() || verse.chapterNumber < 1 || verse.verseNumber < 1 || !arabicText || !translationText) {
    return null;
  }
  return {
    verseKey: verse.verseKey.trim(),
    chapterNumber: verse.chapterNumber,
    verseNumber: verse.verseNumber,
    chapterName,
    arabicText,
    translationText,
    translationName: verse.translationName.trim(),
    source: verse.source.trim() || 'quran-foundation',
  };
}

function spiritDraftFromRow(
  row: SpiritCatalogRow,
  title: string,
  body: string,
  verse: QuranVerseView | null,
): SpiritDraft {
  return {
    type: row.type,
    title,
    body,
    summary: row.summary?.trim() ?? '',
    arabicText: row.arabicText?.trim() || verse?.arabicText || '',
    mealSource: row.mealSource?.trim() || verse?.translationName || '',
    surahName: row.surahName?.trim() || verse?.chapterName || '',
    surahNumber: row.surahNumber ?? verse?.chapterNumber ?? null,
    ayahNumber: row.ayahNumber ?? verse?.verseNumber ?? null,
    sources: row.sources.map((source) => ({
      title: source.title?.trim() ?? '',
      reference: source.reference.trim(),
      url: source.url?.trim() ?? '',
    })),
  };
}
