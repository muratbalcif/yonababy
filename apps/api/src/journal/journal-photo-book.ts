import { randomUUID } from 'node:crypto';
import { ApiError } from '../common/api-error.js';
import type { JournalMediaRow } from './journal-media.service.js';
import {
  decidePhotoClaim,
  istanbulPhotoDate,
  photoAllowance,
  type PhotoAllowance,
} from './journal-photo.js';

export type PhotoRewardRow = {
  id: string;
  userId: string;
  challengeId: string;
  transactionId: string | null;
  status: 'pending' | 'available' | 'consumed';
  mediaId: string | null;
};

export class MemoryPhotoBook {
  rows: JournalMediaRow[] = [];
  owners = new Map<string, string>();
  rewards: PhotoRewardRow[] = [];
  private readonly freeUsed = new Set<string>();
  private tail: Promise<unknown> = Promise.resolve();
  ssvEnabled = true;

  lock<T>(work: () => Promise<T>): Promise<T> {
    const run = this.tail.then(work, work);
    this.tail = run.then(() => undefined, () => undefined);
    return run;
  }

  entryOwner(entryId: string): string | null {
    return this.owners.get(entryId) ?? null;
  }

  async place(userId: string, entryId: string, row: JournalMediaRow, now: Date): Promise<void> {
    await this.lock(async () => {
      this.requireOwner(userId, entryId);
      const date = istanbulPhotoDate(now);
      const entryCount = this.active(entryId).length;
      const reward = this.rewards.find((item) => item.userId === userId && item.status === 'available') ?? null;
      const claim = decidePhotoClaim({
        entryCount,
        lifetimeCount: this.rows.filter(item => item.userId === userId).length,
        freeUsed: this.freeUsed.has(this.dayKey(userId, date)),
        rewardId: reward?.id ?? null,
      });
      if (!claim.ok) {
        throw new ApiError(claim.code === 'diary_photo_limit' ? 409 : 403, claim.code, photoMessage(claim.code));
      }
      if (claim.slot === 'free') {
        this.freeUsed.add(this.dayKey(userId, date));
      } else if (reward && reward.id === claim.rewardId) {
        reward.status = 'consumed';
        reward.mediaId = row.id;
      }
      this.rows.push(row);
    });
  }

  snapshot(userId: string, entryId: string, now: Date): PhotoAllowance {
    if (entryId) this.requireOwner(userId, entryId);
    const date = istanbulPhotoDate(now);
    return photoAllowance({
      now,
      entryCount: entryId ? this.active(entryId).length : 0,
      userTotalPhotoCount: this.rows.filter(item => item.userId === userId).length,
      freeUsed: this.freeUsed.has(this.dayKey(userId, date)),
      rewardAvailable: this.rewards.filter((item) => item.userId === userId && item.status === 'available').length,
      rewardVerification: this.ssvEnabled,
    });
  }

  openChallenge(userId: string): { challengeId: string } {
    if (!this.ssvEnabled) {
      throw new ApiError(503, 'reward_verification_unavailable', 'Reklam doğrulaması hazır değil.');
    }
    const challengeId = randomUUID();
    this.rewards.push({
      id: randomUUID(),
      userId,
      challengeId,
      transactionId: null,
      status: 'pending',
      mediaId: null,
    });
    return { challengeId };
  }

  grantVerified(userId: string, challengeId: string, transactionId: string): 'granted' | 'duplicate' | 'rejected' {
    if (this.rewards.some((item) => item.transactionId === transactionId)) {
      return 'duplicate';
    }
    const row = this.rewards.find((item) => item.challengeId === challengeId && item.userId === userId);
    if (!row) {
      return 'rejected';
    }
    if (row.status !== 'pending') {
      return 'duplicate';
    }
    row.status = 'available';
    row.transactionId = transactionId;
    return 'granted';
  }

  private active(entryId: string): JournalMediaRow[] {
    return this.rows.filter((row) => row.entryId === entryId && row.deletedAt === null);
  }

  private requireOwner(userId: string, entryId: string): void {
    const owner = this.entryOwner(entryId);
    if (!owner || owner !== userId) {
      throw new ApiError(404, 'journal_not_found', 'Anı bulunamadı.');
    }
  }

  private dayKey(userId: string, date: string): string {
    return `${userId}:${date}`;
  }
}

function photoMessage(code: 'diary_photo_limit' | 'diary_photo_reward_required'): string {
  if (code === 'diary_photo_limit') {
    return 'Bu anıya en fazla 3 fotoğraf ekleyebilirsin.';
  }
  return 'Bu fotoğrafı eklemek için bir ödüllü reklam izle.';
}
