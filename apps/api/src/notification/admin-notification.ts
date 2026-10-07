import { isNotificationType, notificationTypes, parseNotificationLink, type NotificationType } from '@yonababy/shared';
import { mapFcmError } from './fcm-error-mapper.js';

export const adminTargetTypes = ['DEVICE', 'USER', 'SELECTED_DEVICES', 'PLATFORM', 'ALL_ACTIVE'] as const;
export type AdminTargetType = (typeof adminTargetTypes)[number];
export const devicePageMax = 100;
export const userChunk = 100;

const uuidPattern = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

export function isUuid(value: string): boolean {
  return uuidPattern.test(value);
}

export type AdminSendInput = {
  type: NotificationType;
  title: string;
  body: string;
  deepLink: string;
  referenceId: string;
  confirmAllActive: boolean;
  target: AdminTarget;
};

export type AdminTarget =
  | { type: 'DEVICE'; deviceId: string }
  | { type: 'USER'; userId: string }
  | { type: 'SELECTED_DEVICES'; deviceIds: string[] }
  | { type: 'PLATFORM'; platform: 'ANDROID' | 'IOS' }
  | { type: 'ALL_ACTIVE' };

export type AdminSendResult = {
  targetDevices: number;
  notifications: number;
  accepted: number;
  retrying: number;
  failed: number;
  skipped: number;
  invalidTokens: number;
  temporaryErrors: number;
  permanentErrors: number;
  idempotent: boolean;
  errors?: { code: string; count: number }[];
};

export function maskDeviceToken(token: string): string {
  if (token.length < 12) {
    return '••••••••';
  }
  return `${token.slice(0, 6)}...${token.slice(-6)}`;
}

export function adminPage(pageRaw: unknown, limitRaw: unknown, max: number): { page: number; limit: number; skip: number } | null {
  const page = pageRaw === undefined || pageRaw === '' ? 1 : Number(pageRaw);
  const limit = limitRaw === undefined || limitRaw === '' ? 20 : Number(limitRaw);
  if (!Number.isInteger(page) || page < 1 || page > 10_000) {
    return null;
  }
  if (!Number.isInteger(limit) || limit < 1 || limit > max) {
    return null;
  }
  return { page, limit, skip: (page - 1) * limit };
}

export function idempotencyKey(value: string | undefined): string | null {
  const key = value?.trim() ?? '';
  if (!/^[A-Za-z0-9_-]{8,80}$/.test(key)) {
    return null;
  }
  return key;
}

export function parseAdminSend(input: {
  type?: string;
  title?: string;
  body?: string;
  deepLink?: string;
  referenceId?: string;
  confirmAllActive?: boolean;
  target?: {
    type?: string;
    deviceId?: string;
    userId?: string;
    deviceIds?: string[];
    platform?: string;
  };
}): { ok: true; value: AdminSendInput } | { ok: false; message: string } {
  if (!input.type || !isNotificationType(input.type)) {
    return { ok: false, message: 'Bildirim türü geçersiz.' };
  }
  const title = input.title?.trim() ?? '';
  const body = input.body?.trim() ?? '';
  if (!title || title.length > 120 || !body || body.length > 500) {
    return { ok: false, message: 'Başlık ve mesaj zorunludur.' };
  }
  const deepLink = input.deepLink?.trim() ?? '';
  if (!parseNotificationLink(deepLink)) {
    return { ok: false, message: 'Bağlantı nur:// biçiminde ve bilinen bir ekran olmalıdır.' };
  }
  const referenceId = input.referenceId?.trim() ?? '';
  if (referenceId.length > 120) {
    return { ok: false, message: 'Referans çok uzun.' };
  }
  const target = parseTarget(input.target, input.confirmAllActive === true);
  if (!target.ok) {
    return target;
  }
  return {
    ok: true,
    value: { type: input.type, title, body, deepLink, referenceId, confirmAllActive: input.confirmAllActive === true, target: target.value },
  };
}

function parseTarget(
  target: { type?: string; deviceId?: string; userId?: string; deviceIds?: string[]; platform?: string } | undefined,
  confirmed: boolean,
): { ok: true; value: AdminTarget } | { ok: false; message: string } {
  if (!target?.type || !adminTargetTypes.includes(target.type as AdminTargetType)) {
    return { ok: false, message: 'Hedef geçersiz.' };
  }
  if (target.type === 'DEVICE') {
    if (!target.deviceId || !isUuid(target.deviceId)) {
      return { ok: false, message: 'Cihaz kimliği geçersiz.' };
    }
    return { ok: true, value: { type: 'DEVICE', deviceId: target.deviceId } };
  }
  if (target.type === 'USER') {
    if (!target.userId || !isUuid(target.userId)) {
      return { ok: false, message: 'Kullanıcı kimliği geçersiz.' };
    }
    return { ok: true, value: { type: 'USER', userId: target.userId } };
  }
  if (target.type === 'SELECTED_DEVICES') {
    const ids = [...new Set(target.deviceIds ?? [])];
    if (ids.length < 1 || ids.length > 100 || ids.some((id) => !isUuid(id))) {
      return { ok: false, message: 'Seçilen cihazlar geçersiz.' };
    }
    return { ok: true, value: { type: 'SELECTED_DEVICES', deviceIds: ids } };
  }
  if (target.type === 'PLATFORM') {
    if (target.platform !== 'ANDROID' && target.platform !== 'IOS') {
      return { ok: false, message: 'Platform geçersiz.' };
    }
    return { ok: true, value: { type: 'PLATFORM', platform: target.platform } };
  }
  if (!confirmed) {
    return { ok: false, message: 'Tüm aktif cihazlar için onay gerekli.' };
  }
  return { ok: true, value: { type: 'ALL_ACTIVE' } };
}

export function deviceListWhere(query: {
  platform?: string;
  isActive?: string;
  userId?: string;
  search?: string;
  installationId?: string;
  lastSeenFrom?: string;
  lastSeenTo?: string;
}): { ok: true; where: Record<string, unknown> } | { ok: false; message: string } {
  const where: Record<string, unknown> = {};
  if (query.platform && query.platform !== 'ALL') {
    if (query.platform !== 'ANDROID' && query.platform !== 'IOS') {
      return { ok: false, message: 'Platform geçersiz.' };
    }
    where.platform = query.platform;
  }
  if (query.isActive === 'true' || query.isActive === 'false') {
    where.isActive = query.isActive === 'true';
  } else if (query.isActive) {
    return { ok: false, message: 'Durum geçersiz.' };
  }
  if (query.userId) {
    if (!isUuid(query.userId)) {
      return { ok: false, message: 'Kullanıcı kimliği geçersiz.' };
    }
    where.userId = query.userId;
  }
  const search = query.search?.trim() ?? '';
  if (search.length > 80) {
    return { ok: false, message: 'Arama çok uzun.' };
  }
  if (search) {
    where.OR = [
      { user: { displayName: { contains: search, mode: 'insensitive' } } },
      { user: { email: { contains: search, mode: 'insensitive' } } },
    ];
  }
  const installationId = query.installationId?.trim() ?? '';
  if (installationId.length > 80) {
    return { ok: false, message: 'Cihaz araması çok uzun.' };
  }
  if (installationId) {
    where.installationId = { contains: installationId, mode: 'insensitive' };
  }
  const seen = dateRange(query.lastSeenFrom, query.lastSeenTo);
  if (!seen.ok) {
    return seen;
  }
  if (seen.value) {
    where.lastSeenAt = seen.value;
  }
  return { ok: true, where };
}

export function historyWhere(query: {
  type?: string;
  source?: string;
  status?: string;
  adminId?: string;
  from?: string;
  to?: string;
}): { ok: true; where: Record<string, unknown> } | { ok: false; message: string } {
  const where: Record<string, unknown> = {};
  if (query.type) {
    if (!notificationTypes.includes(query.type as NotificationType)) {
      return { ok: false, message: 'Bildirim türü geçersiz.' };
    }
    where.type = query.type;
  }
  if (query.source) {
    if (query.source !== 'SYSTEM' && query.source !== 'USER_EVENT' && query.source !== 'ADMIN') {
      return { ok: false, message: 'Kaynak geçersiz.' };
    }
    where.source = query.source;
  }
  if (query.status) {
    if (!['pending', 'deferred', 'skipped', 'sent', 'failed'].includes(query.status)) {
      return { ok: false, message: 'Durum geçersiz.' };
    }
    where.status = query.status;
  }
  if (query.adminId) {
    if (!isUuid(query.adminId)) {
      return { ok: false, message: 'Yönetici kimliği geçersiz.' };
    }
    where.createdById = query.adminId;
  }
  const created = dateRange(query.from, query.to);
  if (!created.ok) {
    return created;
  }
  if (created.value) {
    where.createdAt = created.value;
  }
  return { ok: true, where };
}

export function activeUserWhere(platform: 'ANDROID' | 'IOS' | null, cursor?: string): Record<string, unknown> {
  return {
    status: { not: 'deleted' },
    pushDevices: { some: { isActive: true, ...(platform ? { platform } : {}) } },
    ...(cursor ? { id: { gt: cursor } } : {}),
  };
}

export function tallyDeliveries(rows: { status: string; code: string | null; message?: string | null; count: number }[]): Pick<
  AdminSendResult,
  'accepted' | 'retrying' | 'failed' | 'invalidTokens' | 'temporaryErrors' | 'permanentErrors'
> {
  const totals = { accepted: 0, retrying: 0, failed: 0, invalidTokens: 0, temporaryErrors: 0, permanentErrors: 0 };
  for (const row of rows) {
    const kind = row.code ? mapFcmError(row.code, row.message ?? null).class : null;
    if (row.status === 'SENT') {
      totals.accepted += row.count;
    } else if (row.status === 'RETRYING' || row.status === 'PENDING' || row.status === 'SENDING') {
      totals.retrying += row.count;
      if (kind === 'TEMPORARY') {
        totals.temporaryErrors += row.count;
      }
    } else if (row.status === 'FAILED') {
      totals.failed += row.count;
      if (kind === 'PERMANENT_TOKEN') {
        totals.invalidTokens += row.count;
      } else if (kind === 'TEMPORARY') {
        totals.temporaryErrors += row.count;
      } else if (kind === 'PERMANENT_REQUEST' || kind === 'CONFIG_ERROR') {
        totals.permanentErrors += row.count;
      }
    }
  }
  return totals;
}

function dateRange(from: string | undefined, to: string | undefined): { ok: true; value: { gte?: Date; lte?: Date } | null } | { ok: false; message: string } {
  const start = parseInstant(from, false);
  const end = parseInstant(to, true);
  if (start === 'invalid' || end === 'invalid') {
    return { ok: false, message: 'Tarih geçersiz.' };
  }
  if (start && end && start.getTime() > end.getTime()) {
    return { ok: false, message: 'Tarih aralığı geçersiz.' };
  }
  if (!start && !end) {
    return { ok: true, value: null };
  }
  return { ok: true, value: { ...(start ? { gte: start } : {}), ...(end ? { lte: end } : {}) } };
}

function parseInstant(value: string | undefined, endOfDay: boolean): Date | null | 'invalid' {
  const text = value?.trim() ?? '';
  if (!text) {
    return null;
  }
  if (/^\d{4}-\d{2}-\d{2}$/.test(text)) {
    const [year, month, day] = text.split('-').map(Number);
    const date = endOfDay
      ? new Date(Date.UTC(year, month - 1, day, 20, 59, 59, 999))
      : new Date(Date.UTC(year, month - 1, day, -3, 0, 0, 0));
    return Number.isNaN(date.getTime()) ? 'invalid' : date;
  }
  const date = new Date(text);
  return Number.isNaN(date.getTime()) ? 'invalid' : date;
}
