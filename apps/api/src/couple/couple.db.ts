export const COUPLE_DB = Symbol('COUPLE_DB');

export type CoupleSharingRow = {
  id: string;
  ownerUserId: string;
  partnerUserId: string | null;
  pregnancyId: string;
  status: string;
  endedAt: string | null;
};

export type CoupleInvitationRow = {
  id: string;
  sharingId: string;
  invitedEmail: string;
  tokenHash: string;
  message: string | null;
  status: string;
  expiresAt: string;
  acceptedAt: string | null;
  revokedAt: string | null;
};

export type CoupleMemoryRow = {
  id: string;
  sharingId: string;
  createdByUserId: string;
  title: string | null;
  body: string;
  memoryDate: string;
};

export type CoupleReminderRow = {
  id: string;
  sharingId: string;
  createdByUserId: string;
  title: string;
  description: string | null;
  time: string;
  recurrenceType: string;
  recurrenceDays: number[];
  onceDate: string | null;
  isEnabled: boolean;
};

export interface CoupleDb {
  openByOwner(ownerUserId: string): Promise<CoupleSharingRow | null>;
  activeByPartner(partnerUserId: string): Promise<CoupleSharingRow | null>;
  findSharing(id: string): Promise<CoupleSharingRow | null>;
  insertSharing(row: CoupleSharingRow): Promise<CoupleSharingRow>;
  markSharing(id: string, patch: Pick<CoupleSharingRow, 'status' | 'partnerUserId' | 'endedAt'>): Promise<void>;
  insertInvitation(row: CoupleInvitationRow): Promise<CoupleInvitationRow>;
  findInvitation(id: string): Promise<CoupleInvitationRow | null>;
  findInvitationByHash(tokenHash: string): Promise<CoupleInvitationRow | null>;
  pendingInvitation(sharingId: string): Promise<CoupleInvitationRow | null>;
  incoming(email: string): Promise<CoupleInvitationRow[]>;
  markInvitation(id: string, patch: Pick<CoupleInvitationRow, 'status' | 'acceptedAt'> & { revokedAt?: string | null }): Promise<void>;
  listMemories(sharingId: string): Promise<CoupleMemoryRow[]>;
  findMemory(id: string): Promise<CoupleMemoryRow | null>;
  insertMemory(row: CoupleMemoryRow): Promise<CoupleMemoryRow>;
  updateMemory(id: string, patch: Pick<CoupleMemoryRow, 'title' | 'body' | 'memoryDate'>): Promise<CoupleMemoryRow>;
  deleteMemory(id: string): Promise<void>;
  listReminders(sharingId: string): Promise<CoupleReminderRow[]>;
  findReminder(id: string): Promise<CoupleReminderRow | null>;
  insertReminder(row: CoupleReminderRow): Promise<CoupleReminderRow>;
  updateReminder(id: string, patch: Omit<CoupleReminderRow, 'id' | 'sharingId' | 'createdByUserId'>): Promise<CoupleReminderRow>;
  deleteReminder(id: string): Promise<void>;
}
