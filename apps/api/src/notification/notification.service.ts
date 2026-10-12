import { Inject, Injectable, type OnModuleDestroy, type OnModuleInit } from '@nestjs/common';
import {
  decideNotice,
  noticeSkipDetail,
  deferUntilQuietEnd,
  isNotificationType,
  likeNotice,
  mentionKeys,
  parseClock,
  preferenceType,
  istanbulParts,
  isQuietMinutes,
  type NotificationType,
} from '@yonababy/shared';
import { ApiError } from '../common/api-error.js';
import { replyNoticeRecipients, type ForumLikeNotice, type ForumNotices, type ForumReplyNotice } from '../forum/forum-notices.js';
import type { Prisma } from '../generated/prisma/client.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { setPasswordNotice } from './notice-bus.js';
import { deliveryPolicy, pushGate, type NoticeRuntime, type PushGate } from './notification-config.js';
import type { SkipReasonCode } from './notification-schedule.js';
import { NotificationConfigService } from './notification-config.service.js';
import { retryDueDeliveries, sendNewDeliveries } from './notification.delivery.js';
import { noticeDedupKey, nurDeepLink, pageWindow, preferenceResponse, devicePlatform, fcmRegistrationToken } from './notification.contract.js';
import { PUSH_PROVIDER, type PushProvider } from './push-provider.js';

const optionalTypes = [
  'WEEKLY_PREGNANCY',
  'SPIRITUAL',
  'CARE',
  'FORUM_REPLY',
  'FORUM_MENTION',
  'FORUM_FOLLOWING',
  'FORUM_LIKE',
  'SUBSCRIPTION',
  'SYSTEM',
  'SPOUSE_INVITE_REMINDER',
] as const;

export type NoticeDraft = {
  userId: string;
  type: NotificationType;
  title: string;
  body: string;
  deepLink: string;
  referenceId: string;
  deduplicationKey?: string;
  data?: Record<string, string | number | boolean | null>;
  seen?: boolean;
  count?: number;
  source?: 'SYSTEM' | 'USER_EVENT' | 'ADMIN';
  createdById?: string;
  deviceIds?: string[];
};

@Injectable()
export class NotificationService implements OnModuleInit, OnModuleDestroy, ForumNotices {
  constructor(
    private readonly prisma: PrismaService,
    @Inject(PUSH_PROVIDER) private readonly outbound: PushProvider,
    private readonly configs: NotificationConfigService,
  ) {}

  onModuleInit(): void {
    setPasswordNotice((userId) => this.passwordChanged(userId));
  }

  onModuleDestroy(): void {
    setPasswordNotice(null);
  }

  async publish(draft: NoticeDraft): Promise<{ created: boolean; id?: string; outcome: 'created' | 'skipped' | 'duplicate'; reason?: SkipReasonCode; message?: string }> {
    const deepLink = nurDeepLink(draft.deepLink);
    const deduplicationKey = noticeDedupKey(draft.type, draft.referenceId, draft.deduplicationKey);
    if (!deepLink || !deduplicationKey) {
      throw new ApiError(400, 'validation_error', 'Bildirim bağlantısı geçersiz.');
    }
    const existing = await this.prisma.notification.findUnique({
      where: { userId_deduplicationKey: { userId: draft.userId, deduplicationKey } },
    });
    const policy = await this.policy(draft.userId, draft.type);
    const decision = decideNotice(Boolean(existing), draft.type, draft.seen === true, policy);
    if (decision.action === 'skip') {
      const detail = noticeSkipDetail(Boolean(existing), draft.type, draft.seen === true, policy) ?? {
        reason: 'OTHER' as const,
        message: 'Yayın kuralı bildirimi yazmadı',
      };
      return { created: false, outcome: 'skipped', reason: detail.reason, message: detail.message };
    }
    if (decision.action === 'aggregate' && existing) {
      const count = draft.count ?? 1;
      const text = likeNotice(count);
      await this.prisma.notification.update({
        where: { id: existing.id },
        data: { title: text.title, body: text.body, data: { ...(draft.data ?? {}), count } },
      });
      return { created: false, outcome: 'duplicate' };
    }
    const runtime = await this.configs.current();
    const window = quietWindow(runtime);
    const deliverAt = decision.action === 'create' && decision.deferPush && window
      ? deferUntilQuietEnd(new Date(), window.start, window.end)
      : null;
    try {
      const row = await this.prisma.notification.create({
        data: {
          userId: draft.userId,
          type: draft.type,
          title: draft.title,
          body: draft.body,
          deepLink,
          referenceId: draft.referenceId,
          deduplicationKey,
          data: noticeData(draft),
          source: draft.source ?? 'USER_EVENT',
          createdById: draft.createdById,
          deliverAt,
          status: decision.action === 'create' && decision.push ? 'pending' : deliverAt ? 'deferred' : 'skipped',
        },
      });
      await this.event(row.id, draft.userId, 'created');
      const held = decision.action === 'create' && decision.push
        ? await this.push(row.id)
        : decision.action === 'create' && decision.deferPush
          ? { reason: 'OTHER' as const, message: 'Sessiz saat; FCM sessiz saat bitene ertelendi' }
          : decision.action === 'create'
            ? { reason: 'NOTIFICATION_DISABLED' as const, message: 'Push kapalı; FCM çağrılmadı' }
            : null;
      return { created: true, id: row.id, outcome: 'created', reason: held?.reason, message: held?.message };
    } catch (error) {
      if (!isUnique(error)) {
        throw error;
      }
      return { created: false, outcome: 'duplicate' };
    }
  }

  async list(userId: string, unread: boolean, page = 1, limit = 20) {
    const window = pageWindow(page, limit);
    if (!window) {
      throw new ApiError(400, 'validation_error', 'Sayfa ölçüsü geçersiz.');
    }
    const where = { userId, ...(unread ? { isRead: false } : {}) };
    const [total, items] = await Promise.all([
      this.prisma.notification.count({ where }),
      this.prisma.notification.findMany({
        where,
        orderBy: { createdAt: 'desc' },
        skip: window.skip,
        take: window.limit,
      }),
    ]);
    return {
      items: items.map(present),
      page: window.page,
      limit: window.limit,
      total,
      hasNext: window.page * window.limit < total,
    };
  }

  async unreadCount(userId: string): Promise<{ count: number }> {
    const count = await this.prisma.notification.count({ where: { userId, isRead: false } });
    return { count };
  }

  async markRead(userId: string, id: string) {
    const row = await this.prisma.notification.findFirst({ where: { id, userId } });
    if (!row) {
      throw new ApiError(404, 'notification_not_found', 'Bildirim yok.');
    }
    const readAt = row.isRead ? row.readAt ?? new Date() : new Date();
    if (!row.isRead) {
      await this.prisma.notification.update({ where: { id }, data: { isRead: true, readAt } });
      await this.event(id, userId, 'opened');
    }
    return { id, isRead: true, readAt: readAt.toISOString() };
  }

  async markAllRead(userId: string): Promise<{ updatedCount: number; count: number }> {
    const result = await this.prisma.notification.updateMany({
      where: { userId, isRead: false },
      data: { isRead: true, readAt: new Date() },
    });
    return { updatedCount: result.count, count: result.count };
  }

  async preferenceView(userId: string) {
    const rows = await this.prisma.notificationPreference.findMany({ where: { userId } });
    return preferenceResponse(rows);
  }

  async saveType(userId: string, type: string, enabled: boolean, time?: string | null) {
    if (type !== 'daily' && type !== 'push' && !optionalTypes.includes(type as (typeof optionalTypes)[number])) {
      throw new ApiError(400, 'validation_error', 'Bildirim türü geçersiz.');
    }
    await this.prisma.notificationPreference.upsert({
      where: { userId_type: { userId, type } },
      create: { userId, type, enabled, time: time ?? null },
      update: { enabled, ...(time !== undefined ? { time } : {}) },
    });
  }

  async registerDevice(userId: string, token: string, platform: string, installationId: string) {
    const clean = token.trim();
    const install = installationId.trim();
    const storedPlatform = devicePlatform(platform);
    if (!fcmRegistrationToken(clean) || install.length < 8 || install.length > 128 || !storedPlatform) {
      throw new ApiError(400, 'validation_error', 'Cihaz kaydı geçersiz.');
    }
    const others = await this.prisma.pushDevice.count({ where: { userId, isActive: true, token: { not: clean } } });
    const current = await this.prisma.pushDevice.findUnique({ where: { token: clean } });
    const device = await this.prisma.$transaction(async (tx) => {
      const tokenOwner = await tx.pushDevice.findUnique({ where: { token: clean } });
      const installOwner = await tx.pushDevice.findFirst({ where: { userId, installationId: install } });
      if (tokenOwner && installOwner && tokenOwner.id !== installOwner.id) {
        await tx.pushDevice.update({ where: { id: installOwner.id }, data: { isActive: false, installationId: null } });
      }
      const targetId = tokenOwner?.id ?? installOwner?.id;
      const data = {
        userId,
        token: clean,
        platform: storedPlatform,
        installationId: install,
        isActive: true,
        lastSeenAt: new Date(),
      };
      return targetId
        ? tx.pushDevice.update({ where: { id: targetId }, data })
        : tx.pushDevice.create({ data });
    });
    if (others > 0 && current?.userId !== userId) {
      await this.publish({
        userId,
        type: 'SECURITY',
        title: 'Yeni cihaz',
        body: '🔐 Hesabına yeni bir cihazdan giriş yapıldı.',
        deepLink: 'nur://profile/security',
        referenceId: `device:${device.id}`,
      });
    }
    return { id: device.id };
  }

  async deactivateDevice(userId: string, id: string) {
    const row = await this.prisma.pushDevice.findFirst({ where: { id, userId } });
    if (!row) {
      throw new ApiError(404, 'device_not_found', 'Cihaz yok.');
    }
    await this.prisma.pushDevice.update({ where: { id }, data: { isActive: false } });
  }

  async prune(now: Date, days: number): Promise<number> {
    const cutoff = new Date(now.getTime() - days * 24 * 60 * 60 * 1000);
    const old = await this.prisma.notification.findMany({
      where: { createdAt: { lt: cutoff } },
      select: { id: true },
      take: 200,
    });
    if (old.length === 0) {
      return 0;
    }
    const ids = old.map((row) => row.id);
    await this.prisma.notificationDelivery.deleteMany({ where: { notificationId: { in: ids } } });
    await this.prisma.notificationEvent.deleteMany({ where: { notificationId: { in: ids } } });
    await this.prisma.notification.deleteMany({ where: { id: { in: ids } } });
    return ids.length;
  }

  async retryDeliveries(now = new Date()): Promise<number> {
    const runtime = await this.configs.current();
    return retryDueDeliveries(this.prisma, this.outbound, now, deliveryPolicy(runtime), (row) => this.deliveryGate(row.userId, row.type, runtime));
  }

  async dispatchDue(now = new Date()): Promise<number> {
    const due = await this.prisma.notification.findMany({
      where: { status: 'deferred', deliverAt: { lte: now } },
      take: 100,
    });
    for (const row of due) {
      await this.push(row.id);
    }
    return due.length;
  }

  async passwordChanged(userId: string) {
    const stamp = istanbulParts(new Date()).date;
    await this.publish({
      userId,
      type: 'ACCOUNT',
      title: 'Parola',
      body: '🔑 Şifren başarıyla değiştirildi.',
      deepLink: 'nur://profile',
      referenceId: `password:${stamp}`,
    });
  }

  async onReply(event: ForumReplyNotice) {
    for (const userId of replyNoticeRecipients(event)) {
      const toParent = userId === event.parentAuthorUserId;
      await this.publish({
        userId,
        type: 'FORUM_REPLY',
        title: 'Yanıt',
        body: toParent ? '💬 Yorumuna yeni bir yanıt geldi.' : '💬 Konuna yeni bir cevap geldi.',
        deepLink: `nur://forum/topic/${event.topicId}/reply/${event.replyId}`,
        referenceId: toParent ? `reply-to:${event.replyId}` : `reply:${event.replyId}`,
      });
    }
    const direct = new Set(replyNoticeRecipients(event));
    const follows = await this.prisma.forumTopicFollow.findMany({
      where: { topicId: event.topicId },
      select: { userId: true },
    });
    for (const follow of follows) {
      if (follow.userId === event.authorUserId || direct.has(follow.userId)) {
        continue;
      }
      await this.publish({
        userId: follow.userId,
        type: 'FORUM_FOLLOWING',
        title: 'Takip',
        body: '💬 Takip ettiğin konuda yeni bir cevap var.',
        deepLink: `nur://forum/topic/${event.topicId}`,
        referenceId: `follow:${event.replyId}`,
      });
    }
    const keys = mentionKeys(event.body);
    if (keys.length === 0) {
      return;
    }
    const profiles = await this.prisma.forumProfile.findMany({ where: { nicknameKey: { in: keys } }, select: { userId: true } });
    for (const profile of profiles) {
      if (profile.userId === event.authorUserId || direct.has(profile.userId)) {
        continue;
      }
      await this.publish({
        userId: profile.userId,
        type: 'FORUM_MENTION',
        title: 'Bahsetme',
        body: '💬 Bir kullanıcı senden bahsetti.',
        deepLink: `nur://forum/topic/${event.topicId}`,
        referenceId: `mention:${event.replyId}:${profile.userId}`,
      });
    }
  }

  async onLike(event: ForumLikeNotice) {
    if (event.ownerUserId === event.actorUserId) {
      return;
    }
    const text = likeNotice(event.likeCount);
    await this.publish({
      userId: event.ownerUserId,
      type: 'FORUM_LIKE',
      title: text.title,
      body: text.body,
      deepLink: `nur://forum/topic/${event.topicId}`,
      referenceId: `like:${event.targetType}:${event.targetId}`,
      count: event.likeCount,
    });
  }

  private async policy(userId: string, type: NotificationType) {
    const runtime = await this.configs.current();
    const key = preferenceType(type);
    const [typed, push] = await Promise.all([
      key
        ? this.prisma.notificationPreference.findUnique({ where: { userId_type: { userId, type: key } } })
        : Promise.resolve(null),
      this.prisma.notificationPreference.findUnique({ where: { userId_type: { userId, type: 'push' } } }),
    ]);
    const window = quietWindow(runtime);
    const bypass = (type === 'SECURITY' && runtime.securityBypassQuietHours) || (type === 'ACCOUNT' && runtime.accountBypassQuietHours);
    return {
      systemEnabled: runtime.types[type] !== false,
      typeEnabled: key === null || typed?.enabled !== false,
      pushEnabled: runtime.pushEnabled && push?.enabled !== false,
      quiet: runtime.quietHoursEnabled && !bypass && window !== null && isQuietMinutes(istanbulParts(new Date()).minutes, window.start, window.end),
    };
  }

  private async deliveryGate(userId: string, type: string, runtime: NoticeRuntime): Promise<PushGate> {
    const key = isNotificationType(type) ? preferenceType(type) : type;
    const [typed, push] = await Promise.all([
      key
        ? this.prisma.notificationPreference.findUnique({ where: { userId_type: { userId, type: key } } })
        : Promise.resolve(null),
      this.prisma.notificationPreference.findUnique({ where: { userId_type: { userId, type: 'push' } } }),
    ]);
    return pushGate({
      type,
      systemTypeEnabled: isNotificationType(type) && runtime.types[type] !== false,
      systemPushEnabled: runtime.pushEnabled,
      userTypeEnabled: key === null || typed?.enabled !== false,
      userPushEnabled: push?.enabled !== false,
    });
  }

  private async push(id: string): Promise<{ reason: SkipReasonCode; message: string } | null> {
    const row = await this.prisma.notification.findUnique({ where: { id } });
    if (!row) {
      return { reason: 'OTHER', message: 'Bildirim kaydı bulunamadı' };
    }
    const runtime = await this.configs.current();
    const gate = await this.deliveryGate(row.userId, row.type, runtime);
    if (gate !== 'send') {
      await this.prisma.notification.update({ where: { id }, data: { status: 'skipped', sentAt: new Date(), deliverAt: null } });
      return gate === 'preference_disabled'
        ? { reason: 'NOTIFICATION_DISABLED', message: 'Kullanıcı push veya tür tercihini kapatmış' }
        : { reason: 'NOTIFICATION_DISABLED', message: 'Sistem push veya tür kapalı' };
    }
    const limited = targetedDeviceIds(row.data);
    const devices = await this.prisma.pushDevice.findMany({
      where: {
        userId: row.userId,
        isActive: true,
        ...(limited ? { id: { in: limited } } : {}),
      },
    });
    if (devices.length === 0) {
      await this.prisma.notification.update({ where: { id }, data: { status: 'skipped', sentAt: new Date() } });
      return { reason: 'NO_ACTIVE_DEVICE', message: 'Aktif FCM cihazı bulunamadı' };
    }
    const status = await sendNewDeliveries(this.prisma, this.outbound, row, devices, new Date(), deliveryPolicy(runtime));
    await this.event(id, row.userId, status === 'sent' ? 'sent' : 'failed');
    await this.prisma.notification.update({
      where: { id },
      data: { status, sentAt: new Date(), deliverAt: null },
    });
    return null;
  }

  private async event(notificationId: string, userId: string, name: string) {
    await this.prisma.notificationEvent.create({ data: { notificationId, userId, name } });
  }
}

function quietWindow(runtime: NoticeRuntime): { start: number; end: number } | null {
  const start = parseClock(runtime.quietHoursStart);
  const end = parseClock(runtime.quietHoursEnd);
  if (start === null || end === null || start === end) {
    return null;
  }
  return { start, end };
}

function present(row: {
  id: string;
  type: string;
  title: string;
  body: string;
  deepLink: string;
  isRead: boolean;
  createdAt: Date;
}) {
  return {
    id: row.id,
    type: isNotificationType(row.type) ? row.type : row.type,
    title: row.title,
    body: row.body,
    deepLink: row.deepLink,
    isRead: row.isRead,
    createdAt: row.createdAt.toISOString(),
  };
}

function noticeData(draft: NoticeDraft): Prisma.InputJsonValue | undefined {
  const data: Record<string, string | number | boolean | null | string[]> = { ...(draft.data ?? {}) };
  if (draft.deviceIds) {
    data.deviceIds = draft.deviceIds;
  }
  if (Object.keys(data).length === 0) {
    return undefined;
  }
  return data as Prisma.InputJsonValue;
}

function targetedDeviceIds(data: unknown): string[] | null {
  if (!data || typeof data !== 'object' || Array.isArray(data)) {
    return null;
  }
  const value = (data as { deviceIds?: unknown }).deviceIds;
  if (!Array.isArray(value)) {
    return null;
  }
  return value.filter((item): item is string => typeof item === 'string');
}

function isUnique(error: unknown): boolean {
  return typeof error === 'object' && error !== null && 'code' in error && error.code === 'P2002';
}
