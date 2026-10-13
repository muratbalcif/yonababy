import { formatIsoDate, isValidCalendarDate, istanbulToday, parseIsoDate } from '@yonababy/shared';

export type ForumQuestionRow = {
  id: string;
  categoryId: string;
  categoryName: string;
  question: string;
  description: string | null;
  sortOrder: number;
  isActive: boolean;
  isFeatured: boolean;
};

export type ForumQuestionDraft = {
  categoryId: string;
  question: string;
  description: string | null;
  sortOrder: number;
  isActive: boolean;
  isFeatured: boolean;
};

export function istanbulQuestionDay(now = new Date()): string {
  return formatIsoDate(istanbulToday(now));
}

export function questionDay(value: string): string | null {
  const parsed = parseIsoDate(value);
  if (!parsed || !isValidCalendarDate(parsed) || formatIsoDate(parsed) !== value) {
    return null;
  }
  return value;
}

export function questionDate(day: string): Date {
  const parsed = parseIsoDate(day);
  if (!parsed) {
    throw new Error('Tarih geçersiz.');
  }
  return new Date(Date.UTC(parsed.year, parsed.month - 1, parsed.day));
}

export function questionDayKey(value: Date): string {
  const year = value.getUTCFullYear();
  const month = String(value.getUTCMonth() + 1).padStart(2, '0');
  const day = String(value.getUTCDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

export function pickDailyQuestion<T extends { id: string; sortOrder: number }>(items: readonly T[], day: string): T | null {
  if (items.length === 0) {
    return null;
  }
  const sorted = [...items].sort((left, right) => left.sortOrder - right.sortOrder || left.id.localeCompare(right.id));
  let hash = 0;
  for (const char of day) {
    hash = Math.imul(hash, 33) + char.charCodeAt(0);
  }
  return sorted[(hash >>> 0) % sorted.length] ?? null;
}

export function presentQuestion(row: ForumQuestionRow) {
  return {
    id: row.id,
    categoryId: row.categoryId,
    categoryName: row.categoryName,
    question: row.question,
    description: row.description,
    sortOrder: row.sortOrder,
    isFeatured: row.isFeatured,
  };
}

export function cleanQuestion(value: string | undefined): string | null {
  const text = value?.trim() ?? '';
  if (!text || text.length > 120) {
    return null;
  }
  return text;
}

export function forumQuestionMode(env: NodeJS.ProcessEnv): { mode: 'dry-run' | 'write' } | { mode: 'refused'; reason: string } {
  if (env.FORUM_QUESTIONS_CONFIRM !== 'yes') {
    return { mode: 'dry-run' };
  }
  const url = env.DATABASE_URL ?? '';
  const local = url.includes('127.0.0.1:55432');
  const productionApproved = env.NODE_ENV === 'production' && env.FORUM_QUESTIONS_ENV === 'production';
  if (env.NODE_ENV === 'production' && !productionApproved) {
    return { mode: 'refused', reason: 'Üretim seed için FORUM_QUESTIONS_ENV=production ve FORUM_QUESTIONS_CONFIRM=yes birlikte gerekir.' };
  }
  if (!local && !productionApproved) {
    return { mode: 'refused', reason: 'Yazma yalnız 127.0.0.1:55432 test veritabanına veya açık üretim onayına yapılır.' };
  }
  return { mode: 'write' };
}

export function cleanQuestionNote(value: string | undefined | null): string | null {
  if (value == null) {
    return null;
  }
  const text = value.trim();
  if (!text) {
    return null;
  }
  if (text.length > 400) {
    return '';
  }
  return text;
}
