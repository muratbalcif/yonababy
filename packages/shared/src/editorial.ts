import type { WeekDevelopment } from './pregnancy.js';

export const EDITORIAL_STATUSES = [
  'draft',
  'review_requested',
  'in_review',
  'revision_requested',
  'approved',
  'published',
  'archived',
] as const;

export type EditorialStatus = (typeof EDITORIAL_STATUSES)[number];

export const EDITORIAL_STATUS_LABELS: Record<EditorialStatus, string> = {
  draft: 'Taslak',
  review_requested: 'İnceleme bekliyor',
  in_review: 'İncelemede',
  revision_requested: 'Revizyon gerekli',
  approved: 'Onaylandı',
  published: 'Yayımlandı',
  archived: 'Arşivlendi',
};

export const STAFF_PERMISSIONS = [
  'content.view',
  'content.edit',
  'content.review',
  'content.approve',
  'content.publish',
  'content.archive',
] as const;

export type StaffPermission = (typeof STAFF_PERMISSIONS)[number];

export const SOURCE_TYPES = [
  'peer_reviewed',
  'health_organization',
  'academic',
  'guideline',
  'other',
] as const;

export type SourceType = (typeof SOURCE_TYPES)[number];

export const SOURCE_TYPE_LABELS: Record<SourceType, string> = {
  peer_reviewed: 'Hakemli bilimsel yayın',
  health_organization: 'Sağlık kuruluşu',
  academic: 'Üniversite veya akademik kurum',
  guideline: 'Klinik rehber',
  other: 'Diğer',
};

export type EditorialSource = {
  id: string;
  title: string;
  organization: string;
  url: string;
  publishedOn: string | null;
  accessedOn: string;
  sourceType: SourceType;
  note: string;
};

export type EditorialContent = {
  id: string;
  week: number;
  title: string;
  summary: string;
  babyDevelopment: string;
  motherChanges: string;
  notes: string;
  status: EditorialStatus;
  version: number;
  authorId: string;
  approvedById: string | null;
  publishedAt: string | null;
  reviewedAt: string | null;
  updatedAt: string;
  sources: EditorialSource[];
};

export type WeekContentListItem = {
  week: number;
  title: string | null;
  hasBabyText: boolean;
  hasMotherText: boolean;
  sourceCount: number;
  status: EditorialStatus | null;
  published: boolean;
  updatedAt: string | null;
  empty: boolean;
};

const editableStatuses: EditorialStatus[] = ['draft', 'revision_requested'];

export function isEditorialStatus(value: string): value is EditorialStatus {
  return (EDITORIAL_STATUSES as readonly string[]).includes(value);
}

export function isSourceType(value: string): value is SourceType {
  return (SOURCE_TYPES as readonly string[]).includes(value);
}

export function isPlainText(value: string): boolean {
  return !value.includes('<') && !value.includes('>');
}

export function isHttpUrl(value: string): boolean {
  try {
    const url = new URL(value);
    return url.protocol === 'http:' || url.protocol === 'https:';
  } catch {
    return false;
  }
}

export function contentGaps(content: Pick<
  EditorialContent,
  'summary' | 'babyDevelopment' | 'motherChanges' | 'sources'
>): string[] {
  const gaps: string[] = [];
  if (!content.summary.trim()) {
    gaps.push('Özet gerekli.');
  }
  if (!content.babyDevelopment.trim()) {
    gaps.push('Bebek gelişimi metni gerekli.');
  }
  if (!content.motherChanges.trim()) {
    gaps.push('Anne değişimleri metni gerekli.');
  }
  if (content.sources.length < 1) {
    gaps.push('En az bir kaynak gerekli.');
  }
  return gaps;
}

export function canEditStatus(status: EditorialStatus): boolean {
  return editableStatuses.includes(status);
}

export function mobileWeekView(row: EditorialContent): WeekDevelopment | null {
  if (row.status !== 'published') {
    return null;
  }
  if (contentGaps(row).length > 0) {
    return null;
  }
  const sources = row.sources.flatMap((source) => {
    const title = source.title.trim();
    if (!title && !source.url.trim()) {
      return [];
    }
    return [
      {
        title: title || 'Kaynak',
        url: source.url.trim() || null,
        organization: source.organization.trim() || null,
      },
    ];
  });
  if (sources.length === 0) {
    return null;
  }
  return {
    week: row.week,
    title: row.title.trim(),
    summary: row.summary.trim(),
    babyDevelopment: row.babyDevelopment.trim(),
    motherChanges: row.motherChanges.trim(),
    notes: row.notes.trim(),
    contentVersion: row.version,
    reviewStatus: 'published',
    reviewedAt: row.reviewedAt,
    sources,
  };
}

export function filterWeekRows(
  weeks: WeekContentListItem[],
  query: string,
  status: string,
): WeekContentListItem[] {
  const needle = query.trim().toLocaleLowerCase('tr');
  return weeks.filter((week) => {
    const matchesStatus = status === 'all' || (status === 'empty' ? week.empty : week.status === status);
    const haystack = `${week.week} ${week.title ?? ''}`.toLocaleLowerCase('tr');
    return matchesStatus && haystack.includes(needle);
  });
}

export function highestPublished(rows: EditorialContent[]): EditorialContent | null {
  return rows
    .filter((row) => row.status === 'published')
    .sort((left, right) => right.version - left.version)[0] ?? null;
}
