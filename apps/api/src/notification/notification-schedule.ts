import { isNotificationType, istanbulParts, parseClock, type NotificationType } from '@yonababy/shared';

export const scheduleBatchSize = 100;

export type SkipReasonCode =
  | 'SCHEDULE_DISABLED'
  | 'OUTSIDE_SCHEDULE_TIME'
  | 'NO_TARGET_USER'
  | 'NO_ACTIVE_DEVICE'
  | 'NO_FCM_TOKEN'
  | 'NOTIFICATION_DISABLED'
  | 'NO_DAILY_CONTENT'
  | 'DUPLICATE'
  | 'ALREADY_SENT'
  | 'OTHER';

export type ScheduleSkip = {
  scheduleId: string;
  reason: SkipReasonCode;
  message: string;
};

export type ScheduleInput = {
  time: string;
  type: string;
  title: string;
  body: string;
  priority?: number;
  enabled?: boolean;
};

export type ScheduleValue = {
  time: string;
  type: NotificationType;
  title: string;
  body: string;
  priority: number;
  enabled: boolean;
};

export function istanbulClock(now: Date): string {
  const minutes = istanbulParts(now).minutes;
  const hour = Math.floor(minutes / 60);
  const minute = minutes % 60;
  return `${String(hour).padStart(2, '0')}:${String(minute).padStart(2, '0')}`;
}

/** A restart may finish a slot this many minutes late. Older slots are not sent in bulk. */
export const scheduleGraceMinutes = 15;

export function scheduleIsDue(time: string, clock: string, graceMinutes = scheduleGraceMinutes): boolean {
  const planned = parseClock(time);
  const current = parseClock(clock);
  if (planned === null || current === null) {
    return false;
  }
  const late = current - planned;
  return late >= 0 && late <= graceMinutes;
}

export function scheduleSlotKey(scheduleId: string, date: string, time: string, manual = false): string {
  return `schedule:${scheduleId}:${date}:${time}${manual ? ':test' : ''}`;
}

export function fillWeek(text: string, week: number): string {
  return text.replaceAll('{week}', String(week));
}

export function parseSchedule(input: ScheduleInput): { ok: true; value: ScheduleValue } | { ok: false; message: string } {
  const time = input.time?.trim() ?? '';
  if (parseClock(time) === null) {
    return { ok: false, message: 'Saat HH:mm olmalıdır.' };
  }
  if (!isNotificationType(input.type)) {
    return { ok: false, message: 'Bildirim türü geçersiz.' };
  }
  const title = input.title?.trim() ?? '';
  const body = input.body?.trim() ?? '';
  if (title.length < 1 || title.length > 120 || body.length < 1 || body.length > 500) {
    return { ok: false, message: 'Başlık ve mesaj boş bırakılamaz.' };
  }
  const priority = input.priority ?? 0;
  if (!Number.isInteger(priority) || priority < 0 || priority > 1000) {
    return { ok: false, message: 'Öncelik 0 ile 1000 arasında olmalıdır.' };
  }
  return {
    ok: true,
    value: { time, type: input.type, title, body, priority, enabled: input.enabled !== false },
  };
}
