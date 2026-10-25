import { addCalendarDays, formatIsoDate, parseIsoDate } from './pregnancy.js';

export const PRENATAL_STATUSES = [
  'NOT_PLANNED',
  'DOCTOR_RECOMMENDED',
  'SCHEDULED',
  'COMPLETED',
  'RESULT_PENDING',
  'NOT_APPLICABLE',
  'DECLINED',
] as const;

export const PRENATAL_RECOMMENDATIONS = ['ROUTINE', 'OPTIONAL_SCREENING', 'CONDITIONAL', 'DOCTOR_DECISION'] as const;
export const PRENATAL_KINDS = ['VISIT', 'LABORATORY', 'SCREENING', 'IMAGING', 'MONITORING'] as const;

export type PrenatalStatus = (typeof PRENATAL_STATUSES)[number];
export type PrenatalRecommendation = (typeof PRENATAL_RECOMMENDATIONS)[number];
export type PrenatalKind = (typeof PRENATAL_KINDS)[number];
export type PrenatalBucket = 'upcoming' | 'scheduled' | 'completed' | 'result_pending' | 'doctor_recommended';

export const PRENATAL_DISCLAIMER_TR =
  'Bu liste, T.C. Sağlık Bakanlığı Doğum Öncesi Bakım Yönetim Rehberi’ndeki genel izlem başlıklarına dayanır. Kişisel planı hekimin belirler. Geçmiş bir aralık testin yapılmadığını göstermez. Uygulama sonuç yorumlamaz, tanı veya risk skoru üretmez.';
export const PRENATAL_DISCLAIMER_EN =
  'This list follows the general visit headings in the Turkish Ministry of Health antenatal care guide. Your clinician sets the personal plan. A past window does not show that a test was missed. The app does not interpret results or score risk.';

export const PRENATAL_REMINDER_GRACE_MINUTES = 15;
export const PRENATAL_REMINDER_TITLE = 'Kontrol hatırlatması';
export const PRENATAL_REMINDER_BODY = 'Yaklaşan bir kontrol hatırlatman var.';

const UPCOMING_DAYS = 21;

export function isPrenatalStatus(value: string): value is PrenatalStatus {
  return (PRENATAL_STATUSES as readonly string[]).includes(value);
}

export function isPrenatalRecommendation(value: string): value is PrenatalRecommendation {
  return (PRENATAL_RECOMMENDATIONS as readonly string[]).includes(value);
}

export function isPrenatalKind(value: string): value is PrenatalKind {
  return (PRENATAL_KINDS as readonly string[]).includes(value);
}

export function prenatalWindow(
  startIso: string | null,
  startDay: number | null,
  endDay: number | null,
): { start: string | null; end: string | null } {
  const start = startIso ? parseIsoDate(startIso) : null;
  if (!start) return { start: null, end: null };
  return {
    start: startDay == null ? null : formatIsoDate(addCalendarDays(start, startDay)),
    end: endDay == null ? null : formatIsoDate(addCalendarDays(start, endDay)),
  };
}

export function prenatalPastWindow(today: string, windowEnd: string | null): boolean {
  return windowEnd != null && today > windowEnd;
}

export function prenatalBucket(input: {
  status: string;
  appointmentAt: string | null;
  windowStart: string | null;
  windowEnd: string | null;
  today: string;
}): PrenatalBucket | null {
  if (input.status === 'COMPLETED') return 'completed';
  if (input.status === 'RESULT_PENDING') return 'result_pending';
  if (input.status === 'DOCTOR_RECOMMENDED') return 'doctor_recommended';
  if (input.status === 'SCHEDULED' && input.appointmentAt) return 'scheduled';
  if (input.status === 'DECLINED' || input.status === 'NOT_APPLICABLE') return null;
  if (!input.windowStart || !input.windowEnd) return null;
  if (input.today > input.windowEnd) return null;
  const soon = addIsoDays(input.today, UPCOMING_DAYS);
  if (!soon) return null;
  if (input.windowStart <= soon) return 'upcoming';
  return null;
}

export function prenatalReminderDue(now: Date, reminderAt: Date | null, sentAt: Date | null): boolean {
  if (!reminderAt || sentAt) return false;
  const elapsed = now.getTime() - reminderAt.getTime();
  return elapsed >= 0 && elapsed <= PRENATAL_REMINDER_GRACE_MINUTES * 60_000;
}

export function cleanPrenatalTitle(value: string): string | null {
  const text = value.trim().replace(/\s+/g, ' ');
  if (text.length < 1 || text.length > 120) return null;
  return text;
}

export function cleanPrenatalNote(value: string | null | undefined): string | null {
  if (value == null) return null;
  const text = value.trim();
  if (!text) return null;
  if (text.length > 500) return null;
  return text;
}

export function cleanPrenatalPlace(value: string | null | undefined): string | null {
  if (value == null) return null;
  const text = value.trim().replace(/\s+/g, ' ');
  if (!text) return null;
  if (text.length > 120) return null;
  return text;
}

function addIsoDays(iso: string, days: number): string | null {
  const date = parseIsoDate(iso);
  if (!date) return null;
  return formatIsoDate(addCalendarDays(date, days));
}
