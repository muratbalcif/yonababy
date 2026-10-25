export const STORY_BOOK_TITLE = 'Benim Hamilelik Hikâyem';
export const STORY_BOOK_PRICE_LABEL = '19,90 TL';

export type StoryPhoto = {
  id: string;
  mimeType: string;
  width: number;
  height: number;
  bytes: Uint8Array;
};

export type StoryMemory = {
  id: string;
  userId: string;
  title: string | null;
  body: string;
  entryDate: string;
  pregnancyWeek: number | null;
  pregnancyDay: number | null;
  mood: string | null;
  entryType?: string;
  photos?: StoryPhoto[];
};

export type StorySection = {
  week: number | null;
  entries: StoryMemory[];
};

export function storyBookTitle(input: string | undefined): string {
  const clean = (input ?? '').replace(/[\u0000-\u001f]/g, ' ').replace(/\s+/g, ' ').trim();
  if (!clean) {
    return STORY_BOOK_TITLE;
  }
  return clean.slice(0, 80);
}

export function storySections(entries: StoryMemory[]): StorySection[] {
  const sorted = [...entries].sort((left, right) => {
    const week = (left.pregnancyWeek ?? Number.MAX_SAFE_INTEGER) - (right.pregnancyWeek ?? Number.MAX_SAFE_INTEGER);
    if (week !== 0) {
      return week;
    }
    const day = (left.pregnancyDay ?? 0) - (right.pregnancyDay ?? 0);
    if (day !== 0) {
      return day;
    }
    if (left.entryDate !== right.entryDate) {
      return left.entryDate < right.entryDate ? -1 : 1;
    }
    return left.id < right.id ? -1 : 1;
  });
  const sections: StorySection[] = [];
  for (const entry of sorted) {
    const last = sections.at(-1);
    if (last && last.week === entry.pregnancyWeek) {
      last.entries.push(entry);
    } else {
      sections.push({ week: entry.pregnancyWeek, entries: [entry] });
    }
  }
  return sections;
}
