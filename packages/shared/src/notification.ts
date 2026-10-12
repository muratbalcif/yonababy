export const notificationTypes = [
  'DAILY_CONTENT',
  'WEEKLY_PREGNANCY',
  'SPIRITUAL',
  'CARE',
  'FORUM_REPLY',
  'FORUM_MENTION',
  'FORUM_FOLLOWING',
  'FORUM_LIKE',
  'SUBSCRIPTION',
  'SYSTEM',
  'SECURITY',
  'ACCOUNT',
  'SPOUSE_INVITE_REMINDER',
] as const;

export const spouseInviteReminderCopy = {
  title: 'Bu yolculuğu birlikte yaşayın 💕',
  body: 'Bebeğinizin gelişimini eşinizle birlikte takip etmek ister misiniz? Eşinizi Yonababy\'ye davet edin.',
} as const;

export const spouseInviteLink = 'nur://couple';

export type NotificationType = (typeof notificationTypes)[number];

export const QUIET_START = '22:00';
export const QUIET_END = '08:00';
export const DEFAULT_NOTIFY_TIME = '09:00';

const mandatory = new Set<NotificationType>(['SECURITY', 'ACCOUNT']);

const careNotes = [
  { title: 'Su', body: '💧 Biraz su içmeyi unutma.' },
  { title: 'Kendine zaman', body: '🌿 Bugün kendine birkaç dakika ayırmaya ne dersin?' },
  { title: 'Özen', body: '🤍 Kendine de bebeğin kadar özen göstermeyi unutma.' },
] as const;

export type NoticePolicy = {
  pushEnabled: boolean;
  typeEnabled: boolean;
  quiet: boolean;
  systemEnabled?: boolean;
};

export type NoticeDecision =
  | { action: 'skip' }
  | { action: 'create'; push: boolean; deferPush: boolean }
  | { action: 'aggregate' };

export function isNotificationType(value: string): value is NotificationType {
  return (notificationTypes as readonly string[]).includes(value);
}

export function fcmPriority(type: string): 'high' | 'normal' {
  if (type === 'SECURITY' || type === 'ACCOUNT' || type === 'WEEKLY_PREGNANCY' || type === 'SUBSCRIPTION') {
    return 'high';
  }
  return 'normal';
}

export function preferenceType(type: NotificationType): string | null {
  if (mandatory.has(type)) {
    return null;
  }
  return type === 'DAILY_CONTENT' ? 'daily' : type;
}

export function isQuietMinutes(minutes: number, start = 22 * 60, end = 8 * 60): boolean {
  if (start < end) {
    return minutes >= start && minutes < end;
  }
  return minutes >= start || minutes < end;
}

export function istanbulParts(now: Date): { date: string; minutes: number } {
  const parts = new Intl.DateTimeFormat('en-US', {
    timeZone: 'Europe/Istanbul',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hourCycle: 'h23',
  }).formatToParts(now);
  const read = (name: string) => parts.find((part) => part.type === name)?.value ?? '';
  return {
    date: `${read('year')}-${read('month')}-${read('day')}`,
    minutes: Number(read('hour')) * 60 + Number(read('minute')),
  };
}

export function parseClock(value: string): number | null {
  const match = /^([01]\d|2[0-3]):([0-5]\d)$/.exec(value.trim());
  if (!match) {
    return null;
  }
  return Number(match[1]) * 60 + Number(match[2]);
}

export function deferUntilQuietEnd(now: Date, startMin: number, endMin: number): Date | null {
  const clock = istanbulParts(now);
  if (!isQuietMinutes(clock.minutes, startMin, endMin)) {
    return null;
  }
  const [year, month, day] = clock.date.split('-').map(Number);
  const endDay = startMin > endMin && clock.minutes >= startMin ? day + 1 : day;
  return istanbulWallToUtc(calendarDate(year, month, endDay), endMin);
}

export function quietDeliverAt(now: Date): Date | null {
  const clock = istanbulParts(now);
  if (!isQuietMinutes(clock.minutes)) {
    return null;
  }
  const [year, month, day] = clock.date.split('-').map(Number);
  const endDay = clock.minutes >= 22 * 60 ? day + 1 : day;
  return istanbulWallToUtc(calendarDate(year, month, endDay), 8 * 60);
}

function calendarDate(year: number, month: number, day: number): string {
  const stamp = new Date(Date.UTC(year, month - 1, day));
  const textMonth = String(stamp.getUTCMonth() + 1).padStart(2, '0');
  const textDay = String(stamp.getUTCDate()).padStart(2, '0');
  return `${stamp.getUTCFullYear()}-${textMonth}-${textDay}`;
}

function istanbulWallToUtc(date: string, minutes: number): Date {
  const [year, month, day] = date.split('-').map(Number);
  const normalized = ((minutes % 1440) + 1440) % 1440;
  const guess = Date.UTC(year, month - 1, day, Math.floor(normalized / 60), normalized % 60, 0);
  const first = guess - zoneOffsetMs('Europe/Istanbul', new Date(guess));
  return new Date(guess - zoneOffsetMs('Europe/Istanbul', new Date(first)));
}

function zoneOffsetMs(timeZone: string, date: Date): number {
  const parts = new Intl.DateTimeFormat('en-US', {
    timeZone,
    hourCycle: 'h23',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
  }).formatToParts(date);
  const read = (name: string) => Number(parts.find((part) => part.type === name)?.value ?? '0');
  const hour = read('hour') === 24 ? 0 : read('hour');
  return Date.UTC(read('year'), read('month') - 1, read('day'), hour, read('minute'), read('second')) - date.getTime();
}

export function noticeSkipDetail(
  existing: boolean,
  type: NotificationType,
  seen: boolean,
  policy: NoticePolicy,
): { reason: 'NOTIFICATION_DISABLED' | 'ALREADY_SENT' | 'OTHER'; message: string } | null {
  if (policy.systemEnabled === false) {
    return { reason: 'NOTIFICATION_DISABLED', message: 'Bildirim türü sistemde kapalı' };
  }
  if (!mandatory.has(type) && !policy.typeEnabled) {
    return { reason: 'NOTIFICATION_DISABLED', message: 'Kullanıcı bu bildirim türünü kapatmış' };
  }
  if (type === 'DAILY_CONTENT' && seen) {
    return { reason: 'OTHER', message: 'Günlük içerik daha önce görüntülenmiş' };
  }
  if (existing && type !== 'FORUM_LIKE') {
    return { reason: 'ALREADY_SENT', message: 'Bu bildirim yuvası daha önce yazılmış' };
  }
  return null;
}

export function decideNotice(existing: boolean, type: NotificationType, seen: boolean, policy: NoticePolicy): NoticeDecision {
  if (noticeSkipDetail(existing, type, seen, policy)) {
    return { action: 'skip' };
  }
  if (existing && type === 'FORUM_LIKE') {
    return { action: 'aggregate' };
  }
  const forced = mandatory.has(type);
  const allowed = forced || policy.pushEnabled;
  const deferPush = allowed && policy.quiet;
  return { action: 'create', push: allowed && !deferPush, deferPush };
}

export function careNote(date: string): { title: string; body: string } {
  const seed = date.split('-').reduce((sum, part) => sum + Number(part), 0);
  return careNotes[Math.abs(seed) % careNotes.length];
}

export function likeNotice(count: number): { title: string; body: string } {
  if (count <= 1) {
    return { title: 'Beğeni', body: 'İçeriğin beğenildi.' };
  }
  return { title: 'Beğeniler', body: `İçeriğin ${count} kişi tarafından beğenildi.` };
}

export function mentionKeys(body: string): string[] {
  const found = body.matchAll(/@([0-9A-Za-zÇĞİÖŞÜçğıöşü_]{2,32})/g);
  return [...new Set([...found].map((match) => match[1].toLocaleLowerCase('tr-TR')))];
}

export type NotificationTarget =
  | { kind: 'home' }
  | { kind: 'daily'; id: string }
  | { kind: 'week'; week: number }
  | { kind: 'spirit'; id: string }
  | { kind: 'care'; id: string }
  | { kind: 'forum'; id: string; replyId?: string }
  | { kind: 'inbox' }
  | { kind: 'subscription' }
  | { kind: 'profile' }
  | { kind: 'security' }
  | { kind: 'couple' };

export function dailyLink(id: string): string {
  return `nur://daily-content/${id}`;
}

export function weekLink(week: number): string {
  return `nur://pregnancy/week/${week}`;
}

export function spiritLink(id: string): string {
  return `nur://spiritual/${id}`;
}

export function forumLink(id: string): string {
  return `nur://forum/topic/${id}`;
}

export const inboxLink = 'nur://notifications';

const exact: Record<string, NotificationTarget> = {
  'nur://home': { kind: 'home' },
  'nur://notifications': { kind: 'inbox' },
  'nur://subscription': { kind: 'subscription' },
  'nur://profile': { kind: 'profile' },
  'nur://profile/security': { kind: 'security' },
  'nur://couple': { kind: 'couple' },
};

export function parseNotificationLink(value: string): NotificationTarget | null {
  const known = exact[value];
  if (known) {
    return known;
  }
  const daily = /^nur:\/\/daily-content\/([^/]+)$/.exec(value);
  if (daily?.[1]) {
    return { kind: 'daily', id: daily[1] };
  }
  const week = /^nur:\/\/pregnancy\/week\/(\d+)$/.exec(value);
  if (week) {
    const number = Number(week[1]);
    return number >= 0 && number <= 41 ? { kind: 'week', week: number } : null;
  }
  const spirit = /^nur:\/\/spiritual\/([^/]+)$/.exec(value);
  if (spirit?.[1]) {
    return { kind: 'spirit', id: spirit[1] };
  }
  const care = /^nur:\/\/care\/([^/]+)$/.exec(value);
  if (care?.[1]) {
    return { kind: 'care', id: care[1] };
  }
  const reply = /^nur:\/\/forum\/topic\/([^/]+)\/reply\/([^/]+)$/.exec(value);
  if (reply?.[1] && reply[2]) {
    return { kind: 'forum', id: reply[1], replyId: reply[2] };
  }
  const forum = /^nur:\/\/forum\/topic\/([^/]+)$/.exec(value);
  if (forum?.[1]) {
    return { kind: 'forum', id: forum[1] };
  }
  return null;
}

export function routeForNotice(value: string): string {
  const target = parseNotificationLink(value);
  if (!target) {
    return '/';
  }
  switch (target.kind) {
    case 'home':
      return '/';
    case 'daily':
      return `/daily-content/${target.id}`;
    case 'week':
      return `/pregnancy/week/${target.week}`;
    case 'spirit':
      return `/spiritual/${target.id}`;
    case 'care':
      return `/care/${target.id}`;
    case 'forum':
      return target.replyId ? `/forum/topic/${target.id}/reply/${target.replyId}` : `/forum/topic/${target.id}`;
    case 'inbox':
      return '/notifications';
    case 'subscription':
      return '/subscription';
    case 'profile':
      return '/profile';
    case 'security':
      return '/profile/security';
    case 'couple':
      return '/couple';
    default:
      return '/';
  }
}

export function expoRouteForNotice(value: string): string {
  const target = parseNotificationLink(value);
  if (!target) {
    return '/';
  }
  if (target.kind === 'week') {
    return `/week/${target.week}`;
  }
  if (target.kind === 'profile' || target.kind === 'security' || target.kind === 'subscription' || target.kind === 'couple') {
    return '/profile';
  }
  return '/';
}

export function guestCanOpen(target: NotificationTarget): boolean {
  return target.kind !== 'security';
}
