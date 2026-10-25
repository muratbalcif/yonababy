import { isGestationalWeek, istanbulToday, parseIsoDate, pregnancyTimeline, formatIsoDate } from './pregnancy.js';

export const JOURNAL_ENTRY_TYPES = ['note', 'moment', 'letter', 'future', 'thought', 'feeling'] as const;
export const JOURNAL_FEELINGS = ['happy', 'peaceful', 'emotional', 'anxious', 'tired', 'excited', 'grateful', 'overwhelmed'] as const;
export const JOURNAL_MOODS = [...JOURNAL_FEELINGS, 'huzur', 'sevinç', 'merak', 'özlem', 'minnet', 'sakin'] as const;
export const JOURNAL_BODY_MAX = 4000;
export const JOURNAL_TITLE_MAX = 120;
export const JOURNAL_PAGE_MAX = 20;

export type JournalEntryType = (typeof JOURNAL_ENTRY_TYPES)[number];
export type JournalMood = (typeof JOURNAL_MOODS)[number];
export type JournalFeeling = (typeof JOURNAL_FEELINGS)[number];

export const JOURNAL_TYPE_LABELS: Record<JournalEntryType, string> = {
  note: 'Günlüğüm',
  moment: 'Özel an',
  letter: 'Bebeğime mektup',
  future: 'Geleceğe not',
  thought: 'Kişisel düşünce',
  feeling: 'Duygu',
};

export const JOURNAL_MOOD_LABELS: Record<JournalMood, string> = {
  happy: 'Mutlu',
  peaceful: 'Huzurlu',
  emotional: 'Duygusal',
  anxious: 'Endişeli',
  tired: 'Yorgun',
  excited: 'Heyecanlı',
  grateful: 'Şükür dolu',
  overwhelmed: 'Bunalmış',
  huzur: 'Huzur',
  sevinç: 'Sevinç',
  merak: 'Merak',
  özlem: 'Özlem',
  minnet: 'Minnet',
  sakin: 'Sakin',
};

export const JOURNAL_MOMENT_SUGGESTIONS = [
  'İlk ultrason',
  'İlk kalp atışı',
  'İlk hareket',
  'Özel gün',
  'Doktor ziyareti',
] as const;

export type JournalWriteInput = {
  title?: string | null;
  body?: string | null;
  entryDate?: string | null;
  mood?: string | null;
  entryType?: string | null;
  today: string;
};

export type PreparedJournal = {
  title: string | null;
  body: string;
  entryDate: string;
  mood: JournalMood | null;
  entryType: JournalEntryType;
};

export type JournalWriteResult =
  | { ok: true; value: PreparedJournal }
  | { ok: false; code: string; message: string };

export function journalDisplayTitle(title: string | null, body: string, entryDate: string): string {
  const named = title?.trim() ?? '';
  if (named) {
    return named;
  }
  const line = firstLine(body);
  if (line) {
    return line.slice(0, 80);
  }
  return entryDate;
}

export function journalPreview(body: string): string {
  const line = firstLine(body);
  if (line.length <= 140) {
    return line;
  }
  return `${line.slice(0, 139)}…`;
}

export type PregnancySnapshot = { week: number; day: number };

export function snapshotPregnancyAge(startDate: string | null, entryDate: string): PregnancySnapshot | null {
  if (!startDate) {
    return null;
  }
  const start = parseIsoDate(startDate);
  const entry = parseIsoDate(entryDate);
  if (!start || !entry) {
    return null;
  }
  const timeline = pregnancyTimeline({ kind: 'lastPeriod', date: start }, entry);
  if (!timeline.ok || !isGestationalWeek(timeline.timeline.week)) {
    return null;
  }
  const day = timeline.timeline.day;
  if (!Number.isInteger(day) || day < 0 || day > 6) {
    return null;
  }
  return { week: timeline.timeline.week, day };
}

export function snapshotPregnancyWeek(startDate: string | null, entryDate: string): number | null {
  return snapshotPregnancyAge(startDate, entryDate)?.week ?? null;
}

export function prepareJournalWrite(input: JournalWriteInput): JournalWriteResult {
  const body = input.body?.trim() ?? '';
  const title = input.title?.trim() ?? '';
  if (title.length > JOURNAL_TITLE_MAX) {
    return { ok: false, code: 'journal_title', message: 'Başlık en fazla 120 karakter olabilir.' };
  }
  const entryDate = (input.entryDate?.trim() || input.today);
  if (!parseIsoDate(entryDate)) {
    return { ok: false, code: 'journal_date', message: 'Anı tarihi geçerli bir gün olmalıdır.' };
  }
  if (entryDate < '1900-01-01' || entryDate > input.today) {
    return { ok: false, code: 'journal_date', message: 'Anı tarihi bugün veya geçmiş bir gün olmalıdır.' };
  }
  const entryType = input.entryType?.trim() || 'note';
  if (!isJournalEntryType(entryType)) {
    return { ok: false, code: 'journal_type', message: 'Anı türü geçerli değil.' };
  }
  const moodText = input.mood?.trim() ?? '';
  let mood: JournalMood | null = null;
  if (moodText) {
    if (!isJournalMood(moodText)) {
      return { ok: false, code: 'journal_mood', message: 'Duygu etiketi geçerli değil.' };
    }
    mood = moodText;
  }
  if (entryType === 'feeling' && !mood) {
    return { ok: false, code: 'journal_mood', message: 'Duygu seçilmelidir.' };
  }
  if (entryType !== 'feeling' && !body) {
    return { ok: false, code: 'journal_empty', message: 'Not boş bırakılamaz.' };
  }
  if (body.length > JOURNAL_BODY_MAX) {
    return { ok: false, code: 'journal_too_long', message: 'Not en fazla 4000 karakter olabilir.' };
  }
  return {
    ok: true,
    value: {
      title: title || null,
      body,
      entryDate,
      mood,
      entryType,
    },
  };
}

export function isJournalEntryType(value: string): value is JournalEntryType {
  return (JOURNAL_ENTRY_TYPES as readonly string[]).includes(value);
}

export function isJournalMood(value: string): value is JournalMood {
  return (JOURNAL_MOODS as readonly string[]).includes(value);
}

export function journalToday(now: Date): string {
  return formatIsoDate(istanbulToday(now));
}

function firstLine(body: string): string {
  return body
    .split('\n')
    .map((line) => line.trim())
    .find((line) => line.length > 0) ?? '';
}
