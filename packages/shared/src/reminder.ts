import { addCalendarDays, formatIsoDate, parseIsoDate, type CalendarDate } from './pregnancy.js';

export const REMINDER_TYPES = [
  'appointment',
  'checkup',
  'ultrasound',
  'journal',
  'moment',
  'water',
  'rest',
  'walk',
  'care',
  'note',
  'spirit',
  'custom',
] as const;

export const REMINDER_RECURRENCE = ['once', 'daily', 'weekly', 'custom'] as const;
export const REMINDER_TITLE_MAX = 80;
export const REMINDER_DESCRIPTION_MAX = 280;
export const REMINDER_LIST_MAX = 30;

export type ReminderType = (typeof REMINDER_TYPES)[number];
export type ReminderRecurrence = (typeof REMINDER_RECURRENCE)[number];

export const REMINDER_TYPE_LABELS: Record<ReminderType, string> = {
  appointment: 'Doktor randevusu',
  checkup: 'Kontrol günü',
  ultrasound: 'Ultrason randevusu',
  journal: 'Deftere not',
  moment: 'Özel bir an',
  water: 'Su molası',
  rest: 'Dinlenme',
  walk: 'Kısa yürüyüş',
  care: 'Kişisel bakım',
  note: 'Günlük not',
  spirit: 'Manevi okuma',
  custom: 'Kendi hatırlatmam',
};

export type ReminderPlan = {
  title: string;
  description: string | null;
  type: ReminderType;
  time: string;
  recurrenceType: ReminderRecurrence;
  recurrenceDays: number[];
  onceDate: string | null;
  startDate: string | null;
  endDate: string | null;
  isEnabled: boolean;
};

export type CivilNow = {
  date: string;
  minutes: number;
};

type ReminderInput = {
  title?: string | null;
  description?: string | null;
  type?: string | null;
  time?: string | null;
  recurrenceType?: string | null;
  recurrenceDays?: number[] | null;
  onceDate?: string | null;
  startDate?: string | null;
  endDate?: string | null;
  isEnabled?: boolean | null;
  localNow?: string | null;
};

export type ReminderWriteResult =
  | { ok: true; value: ReminderPlan }
  | { ok: false; code: string; message: string };

export function prepareReminder(input: ReminderInput): ReminderWriteResult {
  const title = input.title?.trim() ?? '';
  if (!title) {
    return { ok: false, code: 'reminder_title', message: 'Başlık gerekli.' };
  }
  if (title.length > REMINDER_TITLE_MAX) {
    return { ok: false, code: 'reminder_title', message: 'Başlık en fazla 80 karakter olabilir.' };
  }
  const description = input.description?.trim() ?? '';
  if (description.length > REMINDER_DESCRIPTION_MAX) {
    return { ok: false, code: 'reminder_description', message: 'Açıklama en fazla 280 karakter olabilir.' };
  }
  const type = (input.type?.trim() || 'custom').toLowerCase();
  if (!isReminderType(type)) {
    return { ok: false, code: 'reminder_type', message: 'Hatırlatma türü geçerli değil.' };
  }
  const recurrenceType = (input.recurrenceType?.trim() || 'once').toLowerCase();
  if (!isReminderRecurrence(recurrenceType)) {
    return { ok: false, code: 'reminder_recurrence', message: 'Tekrar türü geçerli değil.' };
  }
  const time = input.time?.trim() ?? '';
  const minutes = clockMinutes(time);
  if (minutes === null) {
    return { ok: false, code: 'reminder_time', message: 'Saat SS:dd biçiminde olmalıdır.' };
  }
  const onceDate = blankToNull(input.onceDate);
  const startDate = blankToNull(input.startDate);
  const endDate = blankToNull(input.endDate);
  if (onceDate && !parseIsoDate(onceDate)) {
    return { ok: false, code: 'reminder_date', message: 'Tarih geçerli bir gün olmalıdır.' };
  }
  if (startDate && !parseIsoDate(startDate)) {
    return { ok: false, code: 'reminder_date', message: 'Başlangıç tarihi geçerli bir gün olmalıdır.' };
  }
  if (endDate && !parseIsoDate(endDate)) {
    return { ok: false, code: 'reminder_date', message: 'Bitiş tarihi geçerli bir gün olmalıdır.' };
  }
  if (startDate && endDate && startDate > endDate) {
    return { ok: false, code: 'reminder_range', message: 'Bitiş tarihi başlangıçtan önce olamaz.' };
  }
  const days = [...(input.recurrenceDays ?? [])].sort((left, right) => left - right);
  if (recurrenceType === 'once') {
    if (!onceDate) {
      return { ok: false, code: 'reminder_date', message: 'Tek seferlik hatırlatma için tarih gerekli.' };
    }
    if (days.length > 0) {
      return { ok: false, code: 'reminder_days', message: 'Tek seferlik hatırlatmada gün seçilmez.' };
    }
    if (endDate && endDate < onceDate) {
      return { ok: false, code: 'reminder_range', message: 'Bitiş tarihi anı gününden önce olamaz.' };
    }
    const localNow = parseCivil(input.localNow);
    if (localNow && compareCivil(onceDate, minutes, localNow) <= 0) {
      return { ok: false, code: 'reminder_past', message: 'Tek seferlik hatırlatma geçmiş bir zamana kurulamaz.' };
    }
  } else if (days.length > 0 && recurrenceType === 'daily') {
    return { ok: false, code: 'reminder_days', message: 'Her gün tekrarında gün seçilmez.' };
  } else if ((recurrenceType === 'weekly' || recurrenceType === 'custom') && !validDays(days)) {
    return { ok: false, code: 'reminder_days', message: 'Haftanın en az bir günü seçilmelidir.' };
  }
  return {
    ok: true,
    value: {
      title,
      description: description || null,
      type,
      time,
      recurrenceType,
      recurrenceDays: recurrenceType === 'weekly' || recurrenceType === 'custom' ? days : [],
      onceDate: recurrenceType === 'once' ? onceDate : null,
      startDate,
      endDate,
      isEnabled: input.isEnabled !== false,
    },
  };
}

export function nextReminderSlot(plan: Pick<ReminderPlan, 'isEnabled' | 'time' | 'recurrenceType' | 'recurrenceDays' | 'onceDate' | 'startDate' | 'endDate'>, localNow: string | null): { date: string; time: string } | null {
  if (!plan.isEnabled) {
    return null;
  }
  const minutes = clockMinutes(plan.time);
  const now = parseCivil(localNow);
  if (minutes === null || !now) {
    return null;
  }
  if (plan.recurrenceType === 'once') {
    if (!plan.onceDate || compareCivil(plan.onceDate, minutes, now) <= 0) {
      return null;
    }
    return { date: plan.onceDate, time: plan.time };
  }
  const today = parseIsoDate(now.date);
  if (!today) {
    return null;
  }
  for (let offset = 0; offset < 370; offset += 1) {
    const date = addCalendarDays(today, offset);
    const iso = formatIsoDate(date);
    if (plan.startDate && iso < plan.startDate) {
      continue;
    }
    if (plan.endDate && iso > plan.endDate) {
      return null;
    }
    const day = isoWeekday(date);
    const matches = plan.recurrenceType === 'daily' || plan.recurrenceDays.includes(day);
    if (!matches) {
      continue;
    }
    if (offset === 0 && minutes <= now.minutes) {
      continue;
    }
    return { date: iso, time: plan.time };
  }
  return null;
}

export function isReminderType(value: string): value is ReminderType {
  return (REMINDER_TYPES as readonly string[]).includes(value);
}

export function isReminderRecurrence(value: string): value is ReminderRecurrence {
  return (REMINDER_RECURRENCE as readonly string[]).includes(value);
}

function validDays(days: number[]): boolean {
  return days.length > 0 && new Set(days).size === days.length && days.every((day) => Number.isInteger(day) && day >= 1 && day <= 7);
}

function blankToNull(value: string | null | undefined): string | null {
  const text = value?.trim() ?? '';
  return text || null;
}

function clockMinutes(value: string): number | null {
  const match = /^([01]\d|2[0-3]):([0-5]\d)$/.exec(value);
  if (!match) {
    return null;
  }
  return Number(match[1]) * 60 + Number(match[2]);
}

function parseCivil(value: string | null | undefined): CivilNow | null {
  if (!value) {
    return null;
  }
  const [date, clock] = value.split('T');
  if (!date || !parseIsoDate(date)) {
    return null;
  }
  const minutes = clockMinutes(clock ?? '');
  if (minutes === null) {
    return null;
  }
  return { date, minutes };
}

function compareCivil(date: string, minutes: number, now: CivilNow): number {
  if (date !== now.date) {
    return date < now.date ? -1 : 1;
  }
  return minutes - now.minutes;
}

function isoWeekday(date: CalendarDate): number {
  const utc = new Date(Date.UTC(date.year, date.month - 1, date.day));
  const day = utc.getUTCDay();
  return day === 0 ? 7 : day;
}
