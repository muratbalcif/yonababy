import { randomUUID } from 'node:crypto';
import { diaryStorageKey, isDiaryStorageKey } from '@yonababy/shared';
import { ApiError } from '../common/api-error.js';
import { StorageNotConfigured, type ObjectStorage } from '../storage/object-storage.js';
import { DiaryImageError, readDiaryImage } from './diary-image.js';

export type JournalMediaRow = {
  id: string;
  entryId: string;
  userId: string;
  storageKey: string;
  mimeType: string;
  sizeBytes: number;
  width: number;
  height: number;
  deletedAt: string | null;
};

export type JournalMediaView = {
  id: string;
  mimeType: string;
  sizeBytes: number;
  width: number;
  height: number;
  url: string;
};

export interface JournalMediaStore {
  entryOwner(entryId: string): Promise<string | null>;
  place(userId: string, entryId: string, row: JournalMediaRow, now: Date): Promise<void>;
  listActive(entryId: string, userId: string): Promise<JournalMediaRow[]>;
  findOwned(mediaId: string, userId: string): Promise<JournalMediaRow | null>;
  markDeleted(mediaId: string, userId: string, deletedAt: string): Promise<boolean>;
  removeRow(mediaId: string): Promise<void>;
  listEntry(entryId: string, userId: string): Promise<JournalMediaRow[]>;
}

export type DiaryMediaConfig = {
  enabled: boolean;
  maxBytes: number;
  urlTtlSeconds: number;
};

export function readDiaryMediaConfig(source: Record<string, string | undefined>): DiaryMediaConfig {
  return {
    enabled: source.DIARY_PHOTO_ENABLED === 'true',
    maxBytes: positive(source.DIARY_MEDIA_MAX_BYTES, 8_388_608),
    urlTtlSeconds: positive(source.DIARY_MEDIA_URL_TTL_SECONDS, 120),
  };
}

export class JournalMediaService {
  constructor(
    private readonly store: JournalMediaStore,
    private readonly storage: ObjectStorage,
    private readonly config: DiaryMediaConfig,
  ) {}

  get enabled(): boolean {
    return this.config.enabled;
  }

  async attach(userId: string, entryId: string, bytes: Uint8Array, declaredMime: string, now = new Date()): Promise<JournalMediaView> {
    this.requireEnabled();
    await this.ownedEntry(userId, entryId);
    let image;
    try {
      image = readDiaryImage(bytes, declaredMime, this.config.maxBytes);
    } catch (error) {
      if (error instanceof DiaryImageError) {
        throw new ApiError(400, error.code, 'Fotoğraf kabul edilmedi.');
      }
      throw error;
    }
    const id = randomUUID();
    const storageKey = diaryStorageKey(userId, entryId, id, image.mimeType);
    if (!isDiaryStorageKey(storageKey)) {
      throw new ApiError(400, 'diary_media_type', 'Fotoğraf kabul edilmedi.');
    }
    const row: JournalMediaRow = {
      id,
      entryId,
      userId,
      storageKey,
      mimeType: image.mimeType,
      sizeBytes: image.sizeBytes,
      width: image.width,
      height: image.height,
      deletedAt: null,
    };
    try {
      await this.storage.put({ storageKey, body: image.body, mimeType: image.mimeType });
      await this.store.place(userId, entryId, row, now);
    } catch (error) {
      await this.storage.delete(storageKey).catch(() => undefined);
      if (error instanceof StorageNotConfigured) {
        throw new ApiError(503, 'storage_not_configured', 'Fotoğraf saklama hazır değil.');
      }
      throw error;
    }
    return this.view(row);
  }

  async list(userId: string, entryId: string): Promise<{ items: JournalMediaView[] }> {
    if (!this.config.enabled) {
      return { items: [] };
    }
    await this.ownedEntry(userId, entryId);
    const rows = await this.store.listActive(entryId, userId);
    return { items: await Promise.all(rows.map((row) => this.view(row))) };
  }

  async open(userId: string, entryId: string, mediaId: string): Promise<{ mimeType: string; bytes: Uint8Array } | null> {
    const row = await this.store.findOwned(mediaId, userId);
    if (!row || row.entryId !== entryId || row.deletedAt || !diaryImageTypes.has(row.mimeType)) {
      return null;
    }
    try {
      const bytes = await this.storage.read(row.storageKey);
      if (!bytes || bytes.byteLength === 0) {
        return null;
      }
      return { mimeType: row.mimeType, bytes };
    } catch {
      return null;
    }
  }

  async remove(userId: string, entryId: string, mediaId: string): Promise<void> {
    this.requireEnabled();
    await this.ownedEntry(userId, entryId);
    const row = await this.store.findOwned(mediaId, userId);
    if (!row || row.entryId !== entryId) {
      throw new ApiError(404, 'journal_not_found', 'Anı bulunamadı.');
    }
    await this.erase(row);
  }

  async releaseEntry(userId: string, entryId: string): Promise<void> {
    const owner = await this.store.entryOwner(entryId);
    if (!owner) {
      return;
    }
    if (owner !== userId) {
      throw new ApiError(404, 'journal_not_found', 'Anı bulunamadı.');
    }
    const rows = await this.store.listEntry(entryId, userId);
    for (const row of rows) {
      await this.erase(row);
    }
  }

  private async erase(row: JournalMediaRow): Promise<void> {
    const deleted = await this.store.markDeleted(row.id, row.userId, new Date().toISOString());
    if (!deleted && row.deletedAt === null) {
      throw new ApiError(404, 'journal_not_found', 'Anı bulunamadı.');
    }
    try {
      await this.storage.delete(row.storageKey);
    } catch {
      throw new ApiError(503, 'diary_media_cleanup', 'Anı fotoğrafı silinemedi. Yeniden dene.');
    }
    await this.store.removeRow(row.id);
  }

  private async view(row: JournalMediaRow): Promise<JournalMediaView> {
    const url = await this.storage.createSignedUrl(row.storageKey, this.config.urlTtlSeconds);
    return {
      id: row.id,
      mimeType: row.mimeType,
      sizeBytes: row.sizeBytes,
      width: row.width,
      height: row.height,
      url,
    };
  }

  private requireEnabled(): void {
    if (!this.config.enabled) {
      throw new ApiError(404, 'journal_not_found', 'Anı bulunamadı.');
    }
  }

  private async ownedEntry(userId: string, entryId: string): Promise<void> {
    const owner = await this.store.entryOwner(entryId);
    if (!owner || owner !== userId) {
      throw new ApiError(404, 'journal_not_found', 'Anı bulunamadı.');
    }
  }
}

const diaryImageTypes = new Set(['image/jpeg', 'image/png', 'image/webp']);

function positive(value: string | undefined, fallback: number): number {
  if (!value) {
    return fallback;
  }
  const parsed = Number(value);
  if (!Number.isInteger(parsed) || parsed < 1) {
    return fallback;
  }
  return parsed;
}
