import { Injectable } from '@nestjs/common';
import { spouseInviteLink, spouseInviteReminderCopy } from '@yonababy/shared';
import { PrismaService } from '../prisma/prisma.service.js';
import { spouseReminderDue } from '../pregnancy/spouse-reminder-plan.js';
import { NotificationConfigService } from './notification-config.service.js';
import { NotificationService } from './notification.service.js';

const claimLeaseMs = 10 * 60 * 1000;
const batchSize = 100;

export type SpouseReminderDecision =
  | { action: 'send' }
  | { action: 'skip'; reason: string };

export function spouseReminderDecision(input: {
  userStatus: string;
  coupleActive: boolean;
  invitePending: boolean;
  typeEnabled: boolean;
  pushEnabled: boolean;
  hasDevice: boolean;
}): SpouseReminderDecision {
  if (input.userStatus === 'deleted') {
    return { action: 'skip', reason: 'ACCOUNT_DELETED' };
  }
  if (input.userStatus !== 'active' && input.userStatus !== 'guest') {
    return { action: 'skip', reason: 'ACCOUNT_INACTIVE' };
  }
  if (input.coupleActive) {
    return { action: 'skip', reason: 'COUPLE_LINKED' };
  }
  if (input.invitePending) {
    return { action: 'skip', reason: 'INVITE_PENDING' };
  }
  if (!input.typeEnabled || !input.pushEnabled) {
    return { action: 'skip', reason: 'NOTIFICATION_DISABLED' };
  }
  if (!input.hasDevice) {
    return { action: 'skip', reason: 'NO_ACTIVE_DEVICE' };
  }
  return { action: 'send' };
}

export function spousePublishMark(status: string | null | undefined): { status: 'sent' | 'failed' | 'skipped'; reason: string | null } {
  if (status === 'sent') {
    return { status: 'sent', reason: null };
  }
  if (status === 'skipped') {
    return { status: 'skipped', reason: 'NOTIFICATION_DISABLED' };
  }
  return { status: 'failed', reason: 'DELIVERY_FAILED' };
}

type DueRow = {
  id: string;
  userId: string;
  spouseReminderDueAt: Date | null;
};

@Injectable()
export class SpouseInviteReminderService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly notices: NotificationService,
    private readonly configs: NotificationConfigService,
  ) {}

  async dispatch(now = new Date()): Promise<{ sent: number; skipped: number; failed: number }> {
    const due = await this.prisma.pregnancy.findMany({
      where: {
        setupCompletedAt: { not: null },
        spouseReminderDueAt: { lte: now },
        OR: [
          { spouseReminderStatus: { in: ['pending', 'failed'] } },
          { spouseReminderStatus: 'claiming', spouseReminderClaimedAt: { lt: new Date(now.getTime() - claimLeaseMs) } },
        ],
      },
      select: { id: true, userId: true, spouseReminderDueAt: true },
      orderBy: { spouseReminderDueAt: 'asc' },
      take: batchSize,
    });
    const totals = { sent: 0, skipped: 0, failed: 0 };
    for (const row of due) {
      if (!row.spouseReminderDueAt || !spouseReminderDue(row.spouseReminderDueAt, now)) {
        continue;
      }
      const claimed = await this.prisma.pregnancy.updateMany({
        where: {
          id: row.id,
          userId: row.userId,
          OR: [
            { spouseReminderStatus: { in: ['pending', 'failed'] } },
            { spouseReminderStatus: 'claiming', spouseReminderClaimedAt: { lt: new Date(now.getTime() - claimLeaseMs) } },
          ],
        },
        data: { spouseReminderStatus: 'claiming', spouseReminderClaimedAt: now },
      });
      if (claimed.count !== 1) {
        continue;
      }
      const mark = await this.deliver(row, now);
      totals[mark] += 1;
    }
    return totals;
  }

  private async deliver(row: DueRow, now: Date): Promise<'sent' | 'skipped' | 'failed'> {
    const decision = await this.decide(row.userId);
    if (decision.action === 'skip') {
      await this.finish(row, 'skipped', decision.reason, null);
      return 'skipped';
    }
    try {
      const result = await this.notices.publish({
        userId: row.userId,
        type: 'SPOUSE_INVITE_REMINDER',
        title: spouseInviteReminderCopy.title,
        body: spouseInviteReminderCopy.body,
        deepLink: spouseInviteLink,
        referenceId: `spouse-invite-reminder:${row.userId}`,
        deduplicationKey: `spouse-invite-reminder:${row.userId}`,
        source: 'SYSTEM',
      });
      const stored = result.id
        ? await this.prisma.notification.findFirst({ where: { id: result.id, userId: row.userId }, select: { status: true } })
        : await this.prisma.notification.findUnique({
          where: { userId_deduplicationKey: { userId: row.userId, deduplicationKey: `spouse-invite-reminder:${row.userId}` } },
          select: { status: true },
        });
      const mark = result.outcome === 'skipped'
        ? { status: 'skipped' as const, reason: result.reason ?? 'NOTIFICATION_DISABLED' }
        : spousePublishMark(stored?.status);
      await this.finish(row, mark.status, mark.reason, mark.status === 'sent' ? now : null);
      return mark.status;
    } catch {
      await this.finish(row, 'failed', 'DELIVERY_FAILED', null);
      return 'failed';
    }
  }

  private async decide(userId: string): Promise<SpouseReminderDecision> {
    const user = await this.prisma.user.findUnique({ where: { id: userId }, select: { id: true, status: true } });
    if (!user || user.id !== userId) {
      return { action: 'skip', reason: 'ACCOUNT_DELETED' };
    }
    const [owned, joined, runtime, preference, push, devices] = await Promise.all([
      this.prisma.coupleSharing.findFirst({
        where: { ownerUserId: userId, status: { in: ['pending', 'active'] } },
        select: { status: true },
      }),
      this.prisma.coupleSharing.findFirst({
        where: { partnerUserId: userId, status: 'active' },
        select: { id: true },
      }),
      this.configs.current(),
      this.prisma.notificationPreference.findUnique({
        where: { userId_type: { userId, type: 'SPOUSE_INVITE_REMINDER' } },
        select: { enabled: true },
      }),
      this.prisma.notificationPreference.findUnique({
        where: { userId_type: { userId, type: 'push' } },
        select: { enabled: true },
      }),
      this.prisma.pushDevice.count({ where: { userId, isActive: true } }),
    ]);
    return spouseReminderDecision({
      userStatus: user.status,
      coupleActive: owned?.status === 'active' || Boolean(joined),
      invitePending: owned?.status === 'pending',
      typeEnabled: runtime.pushEnabled && runtime.types.SPOUSE_INVITE_REMINDER !== false && preference?.enabled !== false,
      pushEnabled: push?.enabled !== false,
      hasDevice: devices > 0,
    });
  }

  private async finish(row: DueRow, status: 'sent' | 'skipped' | 'failed', reason: string | null, sentAt: Date | null) {
    await this.prisma.pregnancy.updateMany({
      where: { id: row.id, userId: row.userId, spouseReminderStatus: 'claiming' },
      data: {
        spouseReminderStatus: status,
        spouseReminderSkipReason: reason,
        spouseReminderSentAt: sentAt,
        spouseReminderClaimedAt: null,
      },
    });
  }
}
