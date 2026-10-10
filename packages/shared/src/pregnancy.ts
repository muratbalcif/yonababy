import type { WeekSizeView } from './week-size.js';

export type CalendarDate = {
  year: number;
  month: number;
  day: number;
};

export type PregnancyDateKind = 'lastPeriod' | 'due';

export type PregnancyDateError = 'invalid' | 'notStarted' | 'outOfRange';

export type PregnancyTimeline = {
  startDate: CalendarDate;
  dueDate: CalendarDate;
  week: number;
  day: number;
  totalDays: number;
};

export type GestationalTrimester = 1 | 2 | 3;

export type PregnancyProfile = {
  startDate: string;
  dueDate: string;
  week: number | null;
  day: number | null;
  totalDays: number | null;
  daysRemaining: number | null;
  trimester: GestationalTrimester | null;
  status: 'active' | 'born';
  birthDate: string | null;
  message: string | null;
  babyName: string | null;
};

export type ContentPreferences = {
  growth: boolean;
  spirit: boolean;
  care: boolean;
  journal: boolean;
  spiritTheme?: string | null;
};

export const GESTATION_DAYS = 280;
export const MAX_GESTATIONAL_DAYS = 293;
export const MAX_GESTATIONAL_WEEK = 41;

export const defaultContentPreferences: ContentPreferences = {
  growth: true,
  spirit: true,
  care: true,
  journal: false,
  spiritTheme: null,
};

export const onboardingSteps = ['date', 'preferences', 'done'] as const;

export const onboardingRequestsNotificationPermission = false;

const months = [
  'Ocak',
  'Şubat',
  'Mart',
  'Nisan',
  'Mayıs',
  'Haziran',
  'Temmuz',
  'Ağustos',
  'Eylül',
  'Ekim',
  'Kasım',
  'Aralık',
] as const;

export const pregnancyDateMessages: Record<PregnancyDateError, string> = {
  invalid: 'Bu tarih geçerli değil.',
  notStarted:
    'Bu tarih bugünden sonraki bir gebelik olur. Devam eden gebelik için daha erken bir tarih seç.',
  outOfRange: 'Bu tarih devam eden gebelik aralığının dışında.',
};

export type BirthDateError = 'invalid' | 'future' | 'beforeStart';

export const birthDateMessages: Record<BirthDateError, string> = {
  invalid: 'Bu tarih geçerli değil.',
  future: 'Doğum tarihi bugünden sonra olamaz.',
  beforeStart: 'Doğum tarihi gebelik başlangıcından önce olamaz.',
};

export function birthDateIssue(birthIso: string, startIso: string, today: CalendarDate): BirthDateError | null {
  const birth = parseIsoDate(birthIso);
  const start = parseIsoDate(startIso);
  if (!birth || !start) {
    return 'invalid';
  }
  const birthKey = formatIsoDate(birth);
  const todayKey = formatIsoDate(today);
  if (birthKey > todayKey) {
    return 'future';
  }
  if (birthKey < formatIsoDate(start)) {
    return 'beforeStart';
  }
  return null;
}

export function istanbulToday(now: Date): CalendarDate {
  const parts = new Intl.DateTimeFormat('en-US', {
    timeZone: 'Europe/Istanbul',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).formatToParts(now);
  return {
    year: numberPart(parts, 'year'),
    month: numberPart(parts, 'month'),
    day: numberPart(parts, 'day'),
  };
}

export function isValidCalendarDate(date: CalendarDate): boolean {
  if (!Number.isInteger(date.year) || !Number.isInteger(date.month) || !Number.isInteger(date.day)) {
    return false;
  }
  if (date.year < 1900 || date.year > 2200 || date.month < 1 || date.month > 12) {
    return false;
  }
  const utc = new Date(Date.UTC(date.year, date.month - 1, date.day));
  return (
    utc.getUTCFullYear() === date.year &&
    utc.getUTCMonth() === date.month - 1 &&
    utc.getUTCDate() === date.day
  );
}

export function addCalendarDays(date: CalendarDate, days: number): CalendarDate {
  const utc = new Date(Date.UTC(date.year, date.month - 1, date.day + days));
  return {
    year: utc.getUTCFullYear(),
    month: utc.getUTCMonth() + 1,
    day: utc.getUTCDate(),
  };
}

export function calendarDaysBetween(from: CalendarDate, to: CalendarDate): number {
  const start = Date.UTC(from.year, from.month - 1, from.day);
  const end = Date.UTC(to.year, to.month - 1, to.day);
  return Math.round((end - start) / 86_400_000);
}

export function formatIsoDate(date: CalendarDate): string {
  return `${date.year}-${String(date.month).padStart(2, '0')}-${String(date.day).padStart(2, '0')}`;
}

export function parseIsoDate(value: string): CalendarDate | null {
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(value);
  if (!match) {
    return null;
  }
  const date = {
    year: Number(match[1]),
    month: Number(match[2]),
    day: Number(match[3]),
  };
  return isValidCalendarDate(date) ? date : null;
}

export function formatCalendarDateTr(date: CalendarDate): string {
  return `${date.day} ${months[date.month - 1]} ${date.year}`;
}

export function formatGestationalAge(week: number, day: number): string {
  return `${week}. hafta, ${day}. gün`;
}

export function selectableBounds(
  kind: PregnancyDateKind,
  today: CalendarDate,
): { earliest: CalendarDate; latest: CalendarDate } {
  if (kind === 'lastPeriod') {
    return {
      earliest: addCalendarDays(today, -MAX_GESTATIONAL_DAYS),
      latest: today,
    };
  }
  return {
    earliest: addCalendarDays(today, -(MAX_GESTATIONAL_DAYS - GESTATION_DAYS)),
    latest: addCalendarDays(today, GESTATION_DAYS),
  };
}

export function pregnancyTimeline(
  input: { kind: PregnancyDateKind; date: CalendarDate },
  today: CalendarDate,
): { ok: true; timeline: PregnancyTimeline } | { ok: false; error: PregnancyDateError } {
  if (!isValidCalendarDate(input.date) || !isValidCalendarDate(today)) {
    return { ok: false, error: 'invalid' };
  }
  const startDate =
    input.kind === 'lastPeriod' ? input.date : addCalendarDays(input.date, -GESTATION_DAYS);
  const dueDate =
    input.kind === 'due' ? input.date : addCalendarDays(input.date, GESTATION_DAYS);
  const totalDays = calendarDaysBetween(startDate, today);
  if (totalDays < 0) {
    return { ok: false, error: 'notStarted' };
  }
  if (totalDays > MAX_GESTATIONAL_DAYS) {
    return { ok: false, error: 'outOfRange' };
  }
  return {
    ok: true,
    timeline: {
      startDate,
      dueDate,
      week: Math.floor(totalDays / 7),
      day: totalDays % 7,
      totalDays,
    },
  };
}

export function approachingBirth(trimester: GestationalTrimester | null): boolean {
  return trimester === 3;
}

export function gestationalTrimester(week: number): GestationalTrimester | null {
  if (!isGestationalWeek(week)) {
    return null;
  }
  if (week <= 13) {
    return 1;
  }
  if (week <= 27) {
    return 2;
  }
  return 3;
}

export function pregnancyProfileFromDates(
  startDate: CalendarDate,
  dueDate: CalendarDate,
  today: CalendarDate,
): PregnancyProfile {
  const expectedDue = addCalendarDays(startDate, GESTATION_DAYS);
  const aligned =
    expectedDue.year === dueDate.year &&
    expectedDue.month === dueDate.month &&
    expectedDue.day === dueDate.day;
  const totalDays = calendarDaysBetween(startDate, today);
  const base = {
    startDate: formatIsoDate(startDate),
    dueDate: formatIsoDate(dueDate),
    status: 'active' as const,
  };
  if (!aligned || totalDays < 0 || totalDays > MAX_GESTATIONAL_DAYS) {
    return {
      ...base,
      week: null,
      day: null,
      totalDays: null,
      daysRemaining: null,
      trimester: null,
      birthDate: null,
      message: pregnancyDateMessages.outOfRange,
      babyName: null,
    };
  }
  const week = Math.floor(totalDays / 7);
  return {
    ...base,
    week,
    day: totalDays % 7,
    totalDays,
    daysRemaining: calendarDaysBetween(today, dueDate),
    trimester: gestationalTrimester(week),
    birthDate: null,
    message: null,
    babyName: null,
  };
}

export type WeekSource = {
  title: string;
  url: string | null;
  organization: string | null;
};

export type WeekDevelopment = {
  week: number;
  title: string;
  summary: string;
  babyDevelopment: string;
  motherChanges: string;
  notes: string;
  contentVersion: number;
  reviewStatus: 'published';
  reviewedAt: string | null;
  sources: WeekSource[];
};

export type WeekTiming = 'current' | 'past' | 'future' | 'unknown';

export type WeekDevelopmentView = {
  week: number;
  currentWeek: number | null;
  timing: WeekTiming;
  content: WeekDevelopment | null;
  size: WeekSizeView | null;
};

export function isGestationalWeek(week: number): boolean {
  return Number.isInteger(week) && week >= 0 && week <= MAX_GESTATIONAL_WEEK;
}

export function pregnancyProgress(totalDays: number): number {
  if (!Number.isFinite(totalDays) || totalDays <= 0) {
    return 0;
  }
  if (totalDays >= MAX_GESTATIONAL_DAYS) {
    return 1;
  }
  return totalDays / MAX_GESTATIONAL_DAYS;
}

export function weekTiming(week: number, currentWeek: number | null): WeekTiming {
  if (currentWeek === null) {
    return 'unknown';
  }
  if (week === currentWeek) {
    return 'current';
  }
  return week > currentWeek ? 'future' : 'past';
}

export function homePregnancyCopy(
  profile: Pick<PregnancyProfile, 'week' | 'day' | 'dueDate' | 'message'> | null,
): { kicker: string; title: string; note: string } {
  if (!profile) {
    return {
      kicker: 'Gebelik haftan',
      title: 'Tarihini eklediğinde',
      note: 'Hafta, gün ve tahmini doğum tarihi burada görünecek.',
    };
  }
  if (profile.week === null || profile.day === null) {
    return {
      kicker: 'Gebelik haftan',
      title: 'Tarih aralığın dışında',
      note: profile.message ?? pregnancyDateMessages.outOfRange,
    };
  }
  const due = parseIsoDate(profile.dueDate);
  return {
    kicker: 'Gebelik haftan',
    title: formatGestationalAge(profile.week, profile.day),
    note: due ? `Tahmini doğum ${formatCalendarDateTr(due)}` : 'Tahmini doğum tarihi hesaplanamadı.',
  };
}

const spiritThemeKey = /^[a-z0-9-]{2,40}$/;

export function isContentPreferences(value: Partial<ContentPreferences>): value is ContentPreferences {
  const theme = value.spiritTheme;
  const themeOk = theme === undefined || theme === null || (typeof theme === 'string' && spiritThemeKey.test(theme));
  return (
    typeof value.growth === 'boolean' &&
    typeof value.spirit === 'boolean' &&
    typeof value.care === 'boolean' &&
    typeof value.journal === 'boolean' &&
    themeOk
  );
}

function numberPart(parts: Intl.DateTimeFormatPart[], type: Intl.DateTimeFormatPartTypes): number {
  return Number(parts.find((part) => part.type === type)?.value);
}
