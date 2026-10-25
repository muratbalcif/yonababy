import { formatIsoDate, type DailyCandidate } from '@yonababy/shared';

export type DailySourceView = {
  title: string;
  url: string | null;
  organization: string | null;
};

export type DailyView = {
  id: string;
  title: string;
  summary: string;
  body: string;
  category: string;
  date: string;
  imageKey: string | null;
  sources: DailySourceView[];
};

type DailyRow = {
  id: string;
  category: string;
  publishDate: Date;
  weekStart: number | null;
  weekEnd: number | null;
  dayStart: number | null;
  dayEnd: number | null;
  priority: number;
  content: {
    title: string;
    summary: string | null;
    body: string;
    status: string;
    imageKey: string | null;
    sources: Array<{ title: string | null; reference: string; url: string | null; organization: string | null }>;
  };
};

export function toDailyCandidate(row: DailyRow): DailyCandidate {
  return {
    id: row.id,
    category: row.category,
    status: row.content.status,
    publishDate: formatIsoDate(dateParts(row.publishDate)),
    weekStart: row.weekStart,
    weekEnd: row.weekEnd,
    dayStart: row.dayStart,
    dayEnd: row.dayEnd,
    priority: row.priority,
    title: row.content.title,
    body: row.content.body,
    sourceCount: row.content.sources.filter((source) => (source.title?.trim() || source.reference.trim()).length > 0).length,
  };
}

export function toDailyView(row: DailyRow): DailyView {
  return {
    id: row.id,
    title: row.content.title.trim(),
    summary: row.content.summary?.trim() ?? '',
    body: row.content.body.trim(),
    category: row.category,
    date: formatIsoDate(dateParts(row.publishDate)),
    imageKey: row.content.imageKey,
    sources: row.content.sources.flatMap((source) => {
      const title = source.title?.trim() || source.reference.trim();
      if (!title) {
        return [];
      }
      return [{ title, url: source.url?.trim() || null, organization: source.organization?.trim() || null }];
    }),
  };
}

function dateParts(value: Date): { year: number; month: number; day: number } {
  return {
    year: value.getUTCFullYear(),
    month: value.getUTCMonth() + 1,
    day: value.getUTCDate(),
  };
}
