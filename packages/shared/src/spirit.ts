import { isHttpUrl, isPlainText, type EditorialStatus } from './editorial.js';
import { spiritJourneyRole } from './spirit-journey.js';

export const SPIRIT_TYPES = ['ayet', 'hadis', 'dua', 'editorial', 'zikir'] as const;

export type SpiritType = (typeof SPIRIT_TYPES)[number];

export type SpiritSourceView = {
  title: string;
  url: string | null;
  organization: string | null;
};

export type SpiritItemView = {
  id: string;
  type: SpiritType;
  title: string;
  summary: string;
  body: string;
  arabicText: string;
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

export function arabicScriptIssues(value: string): string | null {
  const text = value.trim();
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
  const draft = spiritDraftFromRow(row, title, body);
  if (spiritContentGaps(draft).length > 0) {
    return null;
  }
  return {
    id: row.id,
    type: row.type,
    title,
    summary: row.summary?.trim() ?? '',
    body,
    arabicText: row.arabicText?.trim() ?? '',
    transliteration: row.transliteration?.trim() ?? '',
    mealSource: row.mealSource?.trim() ?? '',
    surahName: row.surahName?.trim() ?? '',
    surahNumber: row.surahNumber ?? null,
    ayahNumber: row.ayahNumber ?? null,
    theme: row.theme?.trim() ?? '',
    weekStart: row.weekStart ?? null,
    weekEnd: row.weekEnd ?? null,
    purpose: spiritJourneyRole({ type: row.type, purpose: row.purpose ?? null }) ?? '',
    priority: row.priority ?? 0,
    sources,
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

function spiritDraftFromRow(row: SpiritCatalogRow, title: string, body: string): SpiritDraft {
  return {
    type: row.type,
    title,
    body,
    summary: row.summary?.trim() ?? '',
    arabicText: row.arabicText?.trim() ?? '',
    mealSource: row.mealSource?.trim() ?? '',
    surahName: row.surahName?.trim() ?? '',
    surahNumber: row.surahNumber ?? null,
    ayahNumber: row.ayahNumber ?? null,
    sources: row.sources.map((source) => ({
      title: source.title?.trim() ?? '',
      reference: source.reference.trim(),
      url: source.url?.trim() ?? '',
    })),
  };
}
