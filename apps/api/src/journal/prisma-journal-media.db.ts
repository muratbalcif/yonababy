import type { PrismaService } from '../prisma/prisma.service.js';
import type { JournalMediaRow, JournalMediaStore } from './journal-media.service.js';

export class PrismaJournalMediaStore implements JournalMediaStore {
  constructor(private readonly prisma: PrismaService) {}

  async entryOwner(entryId: string): Promise<string | null> {
    const row = await this.prisma.journalEntry.findUnique({ where: { id: entryId }, select: { userId: true } });
    return row?.userId ?? null;
  }

  async insert(row: JournalMediaRow): Promise<void> {
    await this.prisma.journalMedia.create({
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
