import { ApiError } from '../common/api-error.js';
import type { PrismaService } from '../prisma/prisma.service.js';
import { utcDate } from '../content/daily.service.js';
import type { JournalMediaRow, JournalMediaStore } from './journal-media.service.js';
import { decidePhotoClaim, istanbulPhotoDate } from './journal-photo.js';

export class PrismaJournalMediaStore implements JournalMediaStore {
  constructor(private readonly prisma: PrismaService) {}

  async entryOwner(entryId: string): Promise<string | null> {
    const row = await this.prisma.journalEntry.findUnique({ where: { id: entryId }, select: { userId: true } });
    return row?.userId ?? null;
  }

  async place(userId: string, entryId: string, row: JournalMediaRow, now: Date): Promise<void> {
    const date = istanbulPhotoDate(now);
    await this.prisma.$transaction(async (tx) => {
      await tx.$executeRaw`SELECT pg_advisory_xact_lock(hashtext(${`journal-photo:${userId}`}))`;
      const owner = await tx.journalEntry.findFirst({ where: { id: entryId, userId }, select: { id: true } });
      if (!owner) {
        throw new ApiError(404, 'journal_not_found', 'Anı bulunamadı.');
      }
      const entryCount = await tx.journalMedia.count({ where: { entryId, deletedAt: null } });
      // Soft-deleted rows still consume lifetime free quota.
      const lifetimeCount = await tx.journalMedia.count({ where: { entry: { userId } } });
      const day = await tx.journalPhotoDay.findUnique({
        where: { userId_localDate: { userId, localDate: utcDate(date) } },
      });
      const reward = await tx.journalPhotoReward.findFirst({
        where: { userId, status: 'available' },
        orderBy: { createdAt: 'asc' },
      });
      const claim = decidePhotoClaim({
        entryCount,
        lifetimeCount,
        freeUsed: day?.freeUsed === true,
        rewardId: reward?.id ?? null,
      });
      if (!claim.ok) {
        throw new ApiError(
          claim.code === 'diary_photo_limit' ? 409 : 403,
          claim.code,
          claim.code === 'diary_photo_limit'
            ? 'Bu anıya en fazla 3 fotoğraf ekleyebilirsin.'
            : 'Bu fotoğrafı eklemek için bir ödüllü reklam izle.',
        );
      }
      if (claim.slot === 'free') {
        await tx.journalPhotoDay.upsert({
          where: { userId_localDate: { userId, localDate: utcDate(date) } },
          create: { userId, localDate: utcDate(date), freeUsed: true },
          update: { freeUsed: true },
        });
      } else {
        const taken = await tx.journalPhotoReward.updateMany({
          where: { id: claim.rewardId, userId, status: 'available' },
          data: { status: 'consumed', mediaId: row.id, consumedAt: now },
        });
        if (taken.count !== 1) {
          throw new ApiError(403, 'diary_photo_reward_required', 'Bu fotoğrafı eklemek için bir ödüllü reklam izle.');
        }
      }
      await tx.journalMedia.create({
        data: {
          id: row.id,
          entryId: row.entryId,
          storageKey: row.storageKey,
          mimeType: row.mimeType,
          sizeBytes: row.sizeBytes,
          width: row.width,
          height: row.height,
        },
      });
    });
  }

  async listActive(entryId: string, userId: string): Promise<JournalMediaRow[]> {
    const rows = await this.prisma.journalMedia.findMany({
      where: { entryId, deletedAt: null, entry: { userId } },
      include: { entry: { select: { userId: true } } },
      orderBy: { createdAt: 'asc' },
    });
    return rows.map(toRow);
  }

  async findOwned(mediaId: string, userId: string): Promise<JournalMediaRow | null> {
    const row = await this.prisma.journalMedia.findFirst({
      where: { id: mediaId, entry: { userId } },
      include: { entry: { select: { userId: true } } },
    });
    return row ? toRow(row) : null;
  }

  async markDeleted(mediaId: string, userId: string, deletedAt: string): Promise<boolean> {
    const existing = await this.findOwned(mediaId, userId);
    if (!existing) {
      return false;
    }
    await this.prisma.journalMedia.update({
      where: { id: mediaId },
      data: { deletedAt: new Date(deletedAt) },
    });
    return true;
  }

  async removeRow(mediaId: string): Promise<void> {
    await this.prisma.journalMedia.deleteMany({ where: { id: mediaId } });
  }

  async listEntry(entryId: string, userId: string): Promise<JournalMediaRow[]> {
    const rows = await this.prisma.journalMedia.findMany({
      where: { entryId, entry: { userId } },
      include: { entry: { select: { userId: true } } },
    });
    return rows.map(toRow);
  }
}

function toRow(row: {
  id: string;
  entryId: string;
  storageKey: string;
  mimeType: string | null;
  sizeBytes: number | null;
  width: number | null;
  height: number | null;
  deletedAt: Date | null;
  entry?: { userId: string };
}): JournalMediaRow {
  return {
    id: row.id,
    entryId: row.entryId,
    userId: row.entry?.userId ?? '',
    storageKey: row.storageKey,
    mimeType: row.mimeType ?? '',
    sizeBytes: row.sizeBytes ?? 0,
    width: row.width ?? 0,
    height: row.height ?? 0,
    deletedAt: row.deletedAt?.toISOString() ?? null,
  };
}
