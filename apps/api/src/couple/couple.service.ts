import { createHash, randomInt } from 'node:crypto';
import { Inject, Injectable, Optional } from '@nestjs/common';
import { ApiError } from '../common/api-error.js';
import { CoupleRecords } from './couple-records.js';
import { COUPLE_DB, type CoupleDb, type CoupleSharingRow } from './couple.db.js';
import { COUPLE_READERS, type CoupleReaders } from './couple.readers.js';

const INVITE_MS = 7 * 24 * 60 * 60 * 1000;

export const COUPLE_MAIL = Symbol('COUPLE_MAIL');

export type InviteMail = {
  to: string;
  token: string;
  note: string | null;
  inviterName: string;
};

export interface CoupleMail {
  sendInvite(message: InviteMail): Promise<boolean>;
}

const idleMail: CoupleMail = {
  sendInvite: () => Promise.resolve(false),
};

export type InviteResult = {
  invitationId: string;
  expiresAt: string;
  delivery: 'sent' | 'unconfigured';
  token?: string;
};

export type CoupleStatusView = {
  accountRequired: boolean;
  owned: { status: string; invitation: { id: string; invitedEmail: string; status: string; expiresAt: string } | null } | null;
  joined: { status: string; ownerName: string } | null;
};

@Injectable()
export class CoupleService {
  private readonly records: CoupleRecords;

  constructor(
    @Inject(COUPLE_DB) private readonly db: CoupleDb,
    @Inject(COUPLE_READERS) private readonly readers: CoupleReaders,
    @Optional() @Inject(COUPLE_MAIL) private readonly mail: CoupleMail = idleMail,
  ) {
    this.records = new CoupleRecords(db);
  }

  async status(userId: string): Promise<CoupleStatusView> {
    const account = await this.account(userId);
    if (account.status === 'guest' || !account.email) {
      return { accountRequired: true, owned: null, joined: null };
    }
    const owned = await this.expireOpen(await this.db.openByOwner(userId), new Date());
    const joined = await this.db.activeByPartner(userId);
    return {
      accountRequired: false,
      owned: owned ? { status: owned.status, invitation: await this.pendingInvite(owned.id) } : null,
      joined: joined ? { status: joined.status, ownerName: (await this.readers.account(joined.ownerUserId))?.displayName || 'Eşin' } : null,
    };
  }

  async invite(userId: string, email: string, message: string | undefined, now = new Date()): Promise<InviteResult> {
    const account = await this.requireAccount(userId);
    const pregnancy = await this.readers.activePregnancy(userId);
    if (!pregnancy) {
      throw new ApiError(400, 'couple_pregnancy', 'Önce gebelik tarihi kaydedilmeli.');
    }
    const invitedEmail = normalizeEmail(email);
    if (!invitedEmail) {
      throw new ApiError(400, 'couple_email', 'E-posta adresi geçerli değil.');
    }
    if (invitedEmail === account.email) {
      throw new ApiError(400, 'couple_self', 'Kendi adresini davet edemezsin.');
    }
    if (await this.expireOpen(await this.db.openByOwner(userId), now)) {
      throw new ApiError(409, 'couple_taken', 'Bu gebelik için açık bir eş daveti veya paylaşım var.');
    }
    const note = message?.trim() ?? '';
    if (note.length > 280) {
      throw new ApiError(400, 'couple_message', 'Davet notu en fazla 280 karakter olabilir.');
    }
    const token = await this.freshInviteCode();
    const sharing = await this.db.insertSharing({
      id: crypto.randomUUID(),
      ownerUserId: userId,
      partnerUserId: null,
      pregnancyId: pregnancy.id,
      status: 'pending',
      endedAt: null,
    });
    const invitation = await this.db.insertInvitation({
      id: crypto.randomUUID(),
      sharingId: sharing.id,
      invitedEmail,
      tokenHash: hashToken(token),
      message: note || null,
      status: 'pending',
      expiresAt: new Date(now.getTime() + INVITE_MS).toISOString(),
      acceptedAt: null,
      revokedAt: null,
    });
    const sent = await this.mail.sendInvite({
      to: invitedEmail,
      token,
      note: note || null,
      inviterName: account.displayName?.trim() || 'Bir yonababy kullanıcısı',
    });
    if (sent) {
      return { invitationId: invitation.id, expiresAt: invitation.expiresAt, delivery: 'sent' as const };
    }
    return {
      invitationId: invitation.id,
      expiresAt: invitation.expiresAt,
      delivery: 'unconfigured' as const,
      token,
    };
  }

  async invitations(userId: string) {
    const account = await this.requireAccount(userId);
    const owned = await this.db.openByOwner(userId);
    const incoming = await this.db.incoming(account.email);
    return {
      outgoing: owned ? await this.pendingInvite(owned.id) : null,
      incoming: await Promise.all(incoming.map(async (row) => {
        const sharing = await this.db.findSharing(row.sharingId);
        const owner = sharing ? await this.readers.account(sharing.ownerUserId) : null;
        return { id: row.id, ownerName: owner?.displayName || 'Eşin', expiresAt: row.expiresAt, status: row.status };
      })),
    };
  }

  async preview(userId: string, token: string, now = new Date()) {
    const invitation = await this.validInvitation(token, now);
    const account = await this.requireAccount(userId);
    this.assertEmail(account.email, invitation.invitedEmail);
    const sharing = await this.mustSharing(invitation.sharingId);
    const pregnancy = await this.readers.activePregnancy(sharing.ownerUserId);
    const owner = await this.readers.account(sharing.ownerUserId);
    return {
      invitationId: invitation.id,
      ownerName: owner?.displayName || 'Eşin',
      week: pregnancy?.week ?? null,
      day: pregnancy?.day ?? null,
      scope: 'Gebelik haftası, günlük içerik, anılar ve ortak hatırlatmalar paylaşılır. E-posta, parola ve hesap ayarları paylaşılmaz.',
    };
  }

  async accept(userId: string, invitationId: string, token: string, confirm: boolean, now = new Date()) {
    if (confirm !== true) {
      throw new ApiError(400, 'couple_confirm', 'Katılmak için onay gerekli.');
    }
    const invitation = await this.invitationFor(invitationId, token, now);
    const account = await this.requireAccount(userId);
    this.assertEmail(account.email, invitation.invitedEmail);
    const sharing = await this.mustSharing(invitation.sharingId);
    if (sharing.ownerUserId === userId) {
      throw new ApiError(400, 'couple_self', 'Kendi davetini kabul edemezsin.');
    }
    if (await this.db.activeByPartner(userId)) {
      throw new ApiError(409, 'couple_taken', 'Zaten bir gebelik paylaşımındasın.');
    }
    await this.db.markInvitation(invitation.id, { status: 'accepted', acceptedAt: now.toISOString() });
    await this.db.markSharing(sharing.id, { status: 'active', partnerUserId: userId, endedAt: null });
    return { status: 'active' as const };
  }

  async decline(userId: string, invitationId: string, token: string, now = new Date()) {
    const invitation = await this.invitationFor(invitationId, token, now);
    const account = await this.requireAccount(userId);
    this.assertEmail(account.email, invitation.invitedEmail);
    await this.db.markInvitation(invitation.id, { status: 'declined', acceptedAt: null });
    await this.db.markSharing(invitation.sharingId, { status: 'ended', partnerUserId: null, endedAt: now.toISOString() });
    return { status: 'declined' as const };
  }

  async revoke(userId: string, invitationId: string, now = new Date()) {
    const invitation = await this.db.findInvitation(invitationId);
    if (!invitation || invitation.status !== 'pending') {
      throw new ApiError(404, 'couple_not_found', 'Davet bulunamadı.');
    }
    const sharing = await this.mustSharing(invitation.sharingId);
    if (sharing.ownerUserId !== userId) {
      throw new ApiError(404, 'couple_not_found', 'Davet bulunamadı.');
    }
    await this.db.markInvitation(invitation.id, { status: 'revoked', acceptedAt: null, revokedAt: now.toISOString() });
    await this.db.markSharing(sharing.id, { status: 'revoked', partnerUserId: null, endedAt: now.toISOString() });
    return { status: 'revoked' as const };
  }

  async end(userId: string, now = new Date()) {
    const sharing = await this.db.openByOwner(userId);
    if (!sharing || sharing.status !== 'active') {
      throw new ApiError(404, 'couple_not_found', 'Aktif paylaşım yok.');
    }
    await this.db.markSharing(sharing.id, { status: 'revoked', partnerUserId: sharing.partnerUserId, endedAt: now.toISOString() });
    return { status: 'revoked' as const };
  }

  async leave(userId: string, now = new Date()) {
    const sharing = await this.db.activeByPartner(userId);
    if (!sharing) {
      throw new ApiError(404, 'couple_not_found', 'Aktif paylaşım yok.');
    }
    await this.db.markSharing(sharing.id, { status: 'ended', partnerUserId: userId, endedAt: now.toISOString() });
    return { status: 'ended' as const };
  }

  async space(userId: string) {
    const sharing = await this.activeSharing(userId);
    const ownerId = sharing.ownerUserId;
    const pregnancy = await this.readers.activePregnancy(ownerId);
    const daily = await this.readers.daily(ownerId);
    const journal = await this.readers.journal(ownerId);
    return {
      role: sharing.ownerUserId === userId ? 'owner' as const : 'partner' as const,
      pregnancy: pregnancy ? { week: pregnancy.week, day: pregnancy.day, dueDate: pregnancy.dueDate } : null,
      daily,
      journal,
      ...(await this.records.views(sharing.id)),
    };
  }

  async addMemory(userId: string, input: { title?: string | null; body?: string | null; entryDate?: string | null }, now = new Date()) {
    const sharing = await this.activeSharing(userId);
    return this.records.addMemory(sharing.id, userId, input, now);
  }

  async changeMemory(userId: string, id: string, input: { title?: string | null; body?: string | null; entryDate?: string | null }) {
    const sharing = await this.activeSharing(userId);
    return this.records.changeMemory(sharing.id, userId, id, input);
  }

  async removeMemory(userId: string, id: string) {
    const sharing = await this.activeSharing(userId);
    await this.records.removeMemory(sharing.id, userId, id);
  }

  async addReminder(userId: string, input: Parameters<CoupleRecords['addReminder']>[2]) {
    const sharing = await this.activeSharing(userId);
    return this.records.addReminder(sharing.id, userId, input);
  }

  async changeReminder(userId: string, id: string, input: Parameters<CoupleRecords['changeReminder']>[3]) {
    const sharing = await this.activeSharing(userId);
    return this.records.changeReminder(sharing.id, userId, id, input);
  }

  async removeReminder(userId: string, id: string) {
    const sharing = await this.activeSharing(userId);
    await this.records.removeReminder(sharing.id, userId, id);
  }

  private async activeSharing(userId: string) {
    const owned = await this.db.openByOwner(userId);
    if (owned?.status === 'active') {
      return owned;
    }
    const joined = await this.db.activeByPartner(userId);
    if (!joined) {
      throw new ApiError(404, 'couple_not_found', 'Aktif paylaşım yok.');
    }
    return joined;
  }

  private async freshInviteCode() {
    for (let attempt = 0; attempt < 8; attempt += 1) {
      const token = randomInt(0, 1_000_000).toString().padStart(6, '0');
      const existing = await this.db.findInvitationByHash(hashToken(token));
      if (!existing) {
        return token;
      }
    }
    throw new ApiError(503, 'couple_code', 'Davet kodu oluşturulamadı. Yeniden dene.');
  }

  private async invitationFor(id: string, token: string, now: Date) {
    const invitation = await this.validInvitation(token, now);
    if (invitation.id !== id) {
      throw new ApiError(404, 'couple_not_found', 'Davet bulunamadı.');
    }
    return invitation;
  }

  private async validInvitation(token: string, now: Date) {
    const invitation = await this.db.findInvitationByHash(hashToken(token));
    if (!invitation || invitation.status !== 'pending') {
      throw new ApiError(404, 'couple_not_found', 'Davet bulunamadı.');
    }
    if (invitation.expiresAt <= now.toISOString()) {
      await this.db.markInvitation(invitation.id, { status: 'expired', acceptedAt: null });
      await this.db.markSharing(invitation.sharingId, { status: 'ended', partnerUserId: null, endedAt: now.toISOString() });
      throw new ApiError(400, 'couple_expired', 'Davetin süresi doldu.');
    }
    return invitation;
  }

  private async expireOpen(sharing: CoupleSharingRow | null, now: Date) {
    if (!sharing || sharing.status !== 'pending') {
      return sharing;
    }
    const invitation = await this.db.pendingInvitation(sharing.id);
    if (!invitation || invitation.expiresAt > now.toISOString()) {
      return sharing;
    }
    await this.db.markInvitation(invitation.id, { status: 'expired', acceptedAt: null });
    await this.db.markSharing(sharing.id, { status: 'ended', partnerUserId: null, endedAt: now.toISOString() });
    return null;
  }

  private async pendingInvite(sharingId: string) {
    const invitation = await this.db.pendingInvitation(sharingId);
    if (!invitation) {
      return null;
    }
    return { id: invitation.id, invitedEmail: invitation.invitedEmail, status: invitation.status, expiresAt: invitation.expiresAt };
  }

  private async mustSharing(id: string) {
    const sharing = await this.db.findSharing(id);
    if (!sharing || (sharing.status !== 'pending' && sharing.status !== 'active')) {
      throw new ApiError(404, 'couple_not_found', 'Paylaşım bulunamadı.');
    }
    return sharing;
  }

  private async requireAccount(userId: string) {
    const account = await this.account(userId);
    if (account.status === 'guest' || !account.email) {
      throw new ApiError(403, 'couple_account', 'Eş paylaşımı için hesabını oluşturman gerekir. Diğer bölümler hesapsız kullanılabilir.');
    }
    return { email: account.email, status: account.status, displayName: account.displayName };
  }

  private async account(userId: string) {
    const account = await this.readers.account(userId);
    if (!account) {
      throw new ApiError(401, 'unauthorized', 'Oturum bulunamadı.');
    }
    return account;
  }

  private assertEmail(email: string, invited: string) {
    if (email !== invited) {
      throw new ApiError(403, 'couple_email', 'Bu davet bu hesabın e-posta adresi için değil.');
    }
  }
}

export function hashToken(token: string): string {
  return createHash('sha256').update(token).digest('hex');
}

function normalizeEmail(value: string): string | null {
  const email = value.trim().toLowerCase();
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email) ? email : null;
}

export type { CoupleSharingRow };
