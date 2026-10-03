import { Injectable } from '@nestjs/common';
import { ApiError } from '../common/api-error.js';
import { PrismaService } from '../prisma/prisma.service.js';
import type { CoupleDb, CoupleInvitationRow, CoupleMemoryRow, CoupleReminderRow, CoupleSharingRow } from './couple.db.js';
export { PrismaCoupleReaders } from './prisma-couple.readers.js';

function day(value: Date): string {
  return value.toISOString().slice(0, 10);
}

@Injectable()
export class PrismaCoupleDb implements CoupleDb {
  constructor(private readonly prisma: PrismaService) {}

  async openByOwner(ownerUserId: string) {
    const row = await this.prisma.coupleSharing.findFirst({
      where: { ownerUserId, status: { in: ['pending', 'active'] } },
    });
    return row ? toSharing(row) : null;
  }

  async activeByPartner(partnerUserId: string) {
    const row = await this.prisma.coupleSharing.findFirst({
      where: { partnerUserId, status: 'active' },
    });
    return row ? toSharing(row) : null;
  }

  async findSharing(id: string) {
    const row = await this.prisma.coupleSharing.findUnique({ where: { id } });
    return row ? toSharing(row) : null;
  }

  async insertSharing(row: CoupleSharingRow) {
    try {
      const created = await this.prisma.coupleSharing.create({
        data: {
          id: row.id,
          ownerUserId: row.ownerUserId,
          partnerUserId: row.partnerUserId,
          pregnancyId: row.pregnancyId,
          status: row.status,
          endedAt: row.endedAt ? new Date(row.endedAt) : null,
        },
      });
      return toSharing(created);
    } catch (error) {
      if (typeof error === 'object' && error !== null && 'code' in error && error.code === 'P2002') {
        throw new ApiError(409, 'couple_taken', 'Bu gebelik için açık bir eş daveti veya paylaşım var.');
      }
      throw error;
    }
  }

  async markSharing(id: string, patch: Pick<CoupleSharingRow, 'status' | 'partnerUserId' | 'endedAt'>) {
    await this.prisma.coupleSharing.update({
      where: { id },
      data: {
        status: patch.status,
        partnerUserId: patch.partnerUserId,
        endedAt: patch.endedAt ? new Date(patch.endedAt) : null,
      },
    });
  }

  async insertInvitation(row: CoupleInvitationRow) {
    const created = await this.prisma.coupleInvitation.create({ data: toInvitationData(row) });
    return toInvitation(created);
  }

  async findInvitation(id: string) {
    const row = await this.prisma.coupleInvitation.findUnique({ where: { id } });
    return row ? toInvitation(row) : null;
  }

  async findInvitationByHash(tokenHash: string) {
    const row = await this.prisma.coupleInvitation.findUnique({ where: { tokenHash } });
    return row ? toInvitation(row) : null;
  }

  async pendingInvitation(sharingId: string) {
    const row = await this.prisma.coupleInvitation.findFirst({ where: { sharingId, status: 'pending' } });
    return row ? toInvitation(row) : null;
  }

  async incoming(email: string) {
    const rows = await this.prisma.coupleInvitation.findMany({
      where: { invitedEmail: email, status: 'pending' },
      orderBy: { createdAt: 'desc' },
    });
    return rows.map(toInvitation);
  }

  async markInvitation(id: string, patch: Pick<CoupleInvitationRow, 'status' | 'acceptedAt'> & { revokedAt?: string | null }) {
    await this.prisma.coupleInvitation.update({
      where: { id },
      data: {
        status: patch.status,
        acceptedAt: patch.acceptedAt ? new Date(patch.acceptedAt) : null,
        revokedAt: patch.revokedAt ? new Date(patch.revokedAt) : undefined,
      },
    });
  }

  async listMemories(sharingId: string) {
    const rows = await this.prisma.coupleMemory.findMany({
      where: { sharingId },
      orderBy: [{ memoryDate: 'desc' }, { id: 'desc' }],
    });
    return rows.map(toMemory);
  }

  async findMemory(id: string) {
    const row = await this.prisma.coupleMemory.findUnique({ where: { id } });
    return row ? toMemory(row) : null;
  }

  async insertMemory(row: CoupleMemoryRow) {
    const created = await this.prisma.coupleMemory.create({
      data: {
        id: row.id,
        sharingId: row.sharingId,
        createdByUserId: row.createdByUserId,
        title: row.title,
        body: row.body,
        memoryDate: new Date(`${row.memoryDate}T00:00:00.000Z`),
      },
    });
    return toMemory(created);
  }

  async updateMemory(id: string, patch: Pick<CoupleMemoryRow, 'title' | 'body' | 'memoryDate'>) {
    const updated = await this.prisma.coupleMemory.update({
      where: { id },
      data: {
        title: patch.title,
        body: patch.body,
        memoryDate: new Date(`${patch.memoryDate}T00:00:00.000Z`),
      },
    });
    return toMemory(updated);
  }

  async deleteMemory(id: string) {
    await this.prisma.coupleMemory.delete({ where: { id } });
  }

  async listReminders(sharingId: string) {
    const rows = await this.prisma.coupleReminder.findMany({ where: { sharingId }, orderBy: { createdAt: 'desc' } });
    return rows.map(toReminder);
  }

  async findReminder(id: string) {
    const row = await this.prisma.coupleReminder.findUnique({ where: { id } });
    return row ? toReminder(row) : null;
  }

  async insertReminder(row: CoupleReminderRow) {
    const created = await this.prisma.coupleReminder.create({ data: reminderData(row) });
    return toReminder(created);
  }

  async updateReminder(id: string, patch: Omit<CoupleReminderRow, 'id' | 'sharingId' | 'createdByUserId'>) {
    const updated = await this.prisma.coupleReminder.update({
      where: { id },
      data: {
        title: patch.title,
        description: patch.description,
        time: patch.time,
        recurrenceType: patch.recurrenceType,
        recurrenceDays: patch.recurrenceDays,
        onceDate: patch.onceDate ? new Date(`${patch.onceDate}T00:00:00.000Z`) : null,
        isEnabled: patch.isEnabled,
      },
    });
    return toReminder(updated);
  }

  async deleteReminder(id: string) {
    await this.prisma.coupleReminder.delete({ where: { id } });
  }
}

function toSharing(row: { id: string; ownerUserId: string; partnerUserId: string | null; pregnancyId: string; status: string; endedAt: Date | null }): CoupleSharingRow {
  return {
    id: row.id,
    ownerUserId: row.ownerUserId,
    partnerUserId: row.partnerUserId,
    pregnancyId: row.pregnancyId,
    status: row.status,
    endedAt: row.endedAt ? row.endedAt.toISOString() : null,
  };
}

function toInvitation(row: {
  id: string;
  sharingId: string;
  invitedEmail: string;
  tokenHash: string;
  message: string | null;
  status: string;
  expiresAt: Date;
  acceptedAt: Date | null;
  revokedAt: Date | null;
}): CoupleInvitationRow {
  return {
    id: row.id,
    sharingId: row.sharingId,
    invitedEmail: row.invitedEmail,
    tokenHash: row.tokenHash,
    message: row.message,
    status: row.status,
    expiresAt: row.expiresAt.toISOString(),
    acceptedAt: row.acceptedAt ? row.acceptedAt.toISOString() : null,
    revokedAt: row.revokedAt ? row.revokedAt.toISOString() : null,
  };
}

function toInvitationData(row: CoupleInvitationRow) {
  return {
    id: row.id,
    sharingId: row.sharingId,
    invitedEmail: row.invitedEmail,
    tokenHash: row.tokenHash,
    message: row.message,
    status: row.status,
    expiresAt: new Date(row.expiresAt),
    acceptedAt: row.acceptedAt ? new Date(row.acceptedAt) : null,
    revokedAt: row.revokedAt ? new Date(row.revokedAt) : null,
  };
}

function toMemory(row: { id: string; sharingId: string; createdByUserId: string; title: string | null; body: string; memoryDate: Date }): CoupleMemoryRow {
  return {
    id: row.id,
    sharingId: row.sharingId,
    createdByUserId: row.createdByUserId,
    title: row.title,
    body: row.body,
    memoryDate: day(row.memoryDate),
  };
}

function toReminder(row: {
  id: string;
  sharingId: string;
  createdByUserId: string;
  title: string;
  description: string | null;
  time: string;
  recurrenceType: string;
  recurrenceDays: number[];
  onceDate: Date | null;
  isEnabled: boolean;
}): CoupleReminderRow {
  return {
    id: row.id,
    sharingId: row.sharingId,
    createdByUserId: row.createdByUserId,
    title: row.title,
    description: row.description,
    time: row.time,
    recurrenceType: row.recurrenceType,
    recurrenceDays: row.recurrenceDays,
    onceDate: row.onceDate ? day(row.onceDate) : null,
    isEnabled: row.isEnabled,
  };
}

function reminderData(row: CoupleReminderRow) {
  return {
    id: row.id,
    sharingId: row.sharingId,
    createdByUserId: row.createdByUserId,
    title: row.title,
    description: row.description,
    time: row.time,
    recurrenceType: row.recurrenceType,
    recurrenceDays: row.recurrenceDays,
    onceDate: row.onceDate ? new Date(`${row.onceDate}T00:00:00.000Z`) : null,
    isEnabled: row.isEnabled,
  };
}
