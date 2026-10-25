import { randomUUID } from 'node:crypto';
import { ApiError } from '../common/api-error.js';
import { utcDate } from '../content/daily.service.js';
import type { PrismaService } from '../prisma/prisma.service.js';
import { istanbulPhotoDate, photoAllowance, type PhotoAllowance } from './journal-photo.js';

export type PhotoGrantResult = 'granted' | 'duplicate' | 'rejected';

export class PrismaJournalPhotoDirectory {
  constructor(
    private readonly prisma: PrismaService,
    readonly ssvEnabled: boolean,
  ) {}

  async snapshot(userId: string, entryId: string, now: Date): Promise<PhotoAllowance> {
    const owner = entryId ? await this.prisma.journalEntry.findFirst({ where: { id: entryId, userId }, select: { id: true } }) : { id: '' };
    if (!owner) {
      throw new ApiError(404, 'journal_not_found', 'Anı bulunamadı.');
    }
    const date = istanbulPhotoDate(now);
    const [entryCount, userTotalPhotoCount, day, rewardAvailable] = await Promise.all([
      entryId ? this.prisma.journalMedia.count({ where: { entryId, deletedAt: null } }) : Promise.resolve(0),
      // Include soft-deleted media: deleting a photo never restores a free credit.
      this.prisma.journalMedia.count({ where: { entry: { userId } } }),
      this.prisma.journalPhotoDay.findUnique({ where: { userId_localDate: { userId, localDate: utcDate(date) } } }),
      this.prisma.journalPhotoReward.count({ where: { userId, status: 'available' } }),
    ]);
    return photoAllowance({
      now,
      entryCount,
      userTotalPhotoCount,
      freeUsed: day?.freeUsed === true,
      rewardAvailable,
      rewardVerification: this.ssvEnabled,
    });
  }

  async openChallenge(userId: string): Promise<{ challengeId: string }> {
    if (!this.ssvEnabled) {
      throw new ApiError(503, 'reward_verification_unavailable', 'Reklam doğrulaması hazır değil.');
    }
    const challengeId = randomUUID();
    await this.prisma.journalPhotoReward.create({
      data: { userId, challengeId, status: 'pending' },
    });
    return { challengeId };
  }

  async grantVerified(userId: string, challengeId: string, transactionId: string): Promise<PhotoGrantResult> {
    try {
      return await this.prisma.$transaction(async (tx) => {
        await tx.$executeRaw`SELECT pg_advisory_xact_lock(hashtext(${`journal-photo:${userId}`}))`;
        const existing = await tx.journalPhotoReward.findFirst({ where: { transactionId }, select: { id: true } });
        if (existing) {
          return 'duplicate';
        }
        const row = await tx.journalPhotoReward.findUnique({ where: { challengeId } });
        if (!row || row.userId !== userId) {
          return 'rejected';
        }
        if (row.status !== 'pending') {
          return 'duplicate';
        }
        const taken = await tx.journalPhotoReward.updateMany({
          where: { id: row.id, userId, status: 'pending', transactionId: null },
          data: { status: 'available', transactionId },
        });
        return taken.count === 1 ? 'granted' : 'duplicate';
      });
    } catch (error) {
      if (isUnique(error)) {
        return 'duplicate';
      }
      throw error;
    }
  }
}

function isUnique(error: unknown): boolean {
  return typeof error === 'object' && error !== null && 'code' in error && error.code === 'P2002';
}
