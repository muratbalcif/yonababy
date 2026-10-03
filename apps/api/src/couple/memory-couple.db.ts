import { ApiError } from '../common/api-error.js';
import type { CoupleDb, CoupleInvitationRow, CoupleMemoryRow, CoupleReminderRow, CoupleSharingRow } from './couple.db.js';

export class MemoryCoupleDb implements CoupleDb {
  sharings: CoupleSharingRow[] = [];
  invitations: CoupleInvitationRow[] = [];
  memories: CoupleMemoryRow[] = [];
  reminders: CoupleReminderRow[] = [];

  async openByOwner(ownerUserId: string) {
    return this.sharings.find((row) => row.ownerUserId === ownerUserId && (row.status === 'pending' || row.status === 'active')) ?? null;
  }

  async activeByPartner(partnerUserId: string) {
    return this.sharings.find((row) => row.partnerUserId === partnerUserId && row.status === 'active') ?? null;
  }

  async findSharing(id: string) {
    return this.sharings.find((row) => row.id === id) ?? null;
  }

  async insertSharing(row: CoupleSharingRow) {
    const open = this.sharings.some((item) => item.pregnancyId === row.pregnancyId && (item.status === 'pending' || item.status === 'active'));
    if (open) {
      throw new ApiError(409, 'couple_taken', 'Bu gebelik için açık bir eş daveti veya paylaşım var.');
    }
    this.sharings.push(row);
    return row;
  }

  async markSharing(id: string, patch: Pick<CoupleSharingRow, 'status' | 'partnerUserId' | 'endedAt'>) {
    const row = await this.findSharing(id);
    if (row) {
      row.status = patch.status;
      row.partnerUserId = patch.partnerUserId;
      row.endedAt = patch.endedAt;
    }
  }

  async insertInvitation(row: CoupleInvitationRow) {
    this.invitations.push(row);
    return row;
  }

  async findInvitation(id: string) {
    return this.invitations.find((row) => row.id === id) ?? null;
  }

  async findInvitationByHash(tokenHash: string) {
    return this.invitations.find((row) => row.tokenHash === tokenHash) ?? null;
  }

  async pendingInvitation(sharingId: string) {
    return this.invitations.find((row) => row.sharingId === sharingId && row.status === 'pending') ?? null;
  }

  async incoming(email: string) {
    return this.invitations.filter((row) => row.invitedEmail === email && row.status === 'pending');
  }

  async markInvitation(id: string, patch: Pick<CoupleInvitationRow, 'status' | 'acceptedAt'> & { revokedAt?: string | null }) {
    const row = await this.findInvitation(id);
    if (row) {
      row.status = patch.status;
      row.acceptedAt = patch.acceptedAt;
      if (patch.revokedAt !== undefined) {
        row.revokedAt = patch.revokedAt;
      }
    }
  }

  async listMemories(sharingId: string) {
    return this.memories.filter((row) => row.sharingId === sharingId);
  }

  async findMemory(id: string) {
    return this.memories.find((row) => row.id === id) ?? null;
  }

  async insertMemory(row: CoupleMemoryRow) {
    this.memories.push(row);
    return row;
  }

  async updateMemory(id: string, patch: Pick<CoupleMemoryRow, 'title' | 'body' | 'memoryDate'>) {
    const row = await this.findMemory(id);
    if (!row) {
      throw new Error('missing');
    }
    row.title = patch.title;
    row.body = patch.body;
    row.memoryDate = patch.memoryDate;
    return row;
  }

  async deleteMemory(id: string) {
    this.memories = this.memories.filter((row) => row.id !== id);
  }

  async listReminders(sharingId: string) {
    return this.reminders.filter((row) => row.sharingId === sharingId);
  }

  async findReminder(id: string) {
    return this.reminders.find((row) => row.id === id) ?? null;
  }

  async insertReminder(row: CoupleReminderRow) {
    this.reminders.push(row);
    return row;
  }

  async updateReminder(id: string, patch: Omit<CoupleReminderRow, 'id' | 'sharingId' | 'createdByUserId'>) {
    const row = await this.findReminder(id);
    if (!row) {
      throw new Error('missing');
    }
    Object.assign(row, patch);
    return row;
  }

  async deleteReminder(id: string) {
    this.reminders = this.reminders.filter((row) => row.id !== id);
  }
}
