import { describe, expect, it } from 'vitest';
import { diaryStorageKey, isDiaryStorageKey } from '@yonababy/shared';
import { ApiError } from '../common/api-error.js';
import { MemoryObjectStorage, UnconfiguredObjectStorage } from '../storage/object-storage.js';
import { MemoryPhotoBook } from './journal-photo-book.js';
import { JournalMediaService, type JournalMediaRow, type JournalMediaStore } from './journal-media.service.js';

const userA = '11111111-1111-4111-8111-111111111111';
const userB = '22222222-2222-4222-8222-222222222222';
const entryA = '33333333-3333-4333-8333-333333333333';

class MemoryMediaStore implements JournalMediaStore {
  readonly book = new MemoryPhotoBook();
  get rows(): JournalMediaRow[] {
    return this.book.rows;
  }

  constructor() {
    this.book.owners.set(entryA, userA);
  }

  async entryOwner(entryId: string) {
    return this.book.entryOwner(entryId);
  }

  async place(userId: string, entryId: string, row: JournalMediaRow, now: Date) {
    await this.book.place(userId, entryId, row, now);
  }

  async listActive(entryId: string, userId: string) {
    return this.book.rows.filter((row) => row.entryId === entryId && row.userId === userId && row.deletedAt === null);
  }

  async findOwned(mediaId: string, userId: string) {
    return this.book.rows.find((row) => row.id === mediaId && row.userId === userId) ?? null;
  }

  async markDeleted(mediaId: string, userId: string, deletedAt: string) {
    const row = await this.findOwned(mediaId, userId);
    if (!row) {
      return false;
    }
    row.deletedAt = deletedAt;
    return true;
  }

  async removeRow(mediaId: string) {
    this.book.rows = this.book.rows.filter((row) => row.id !== mediaId);
  }

  async listEntry(entryId: string, userId: string) {
    return this.book.rows.filter((row) => row.entryId === entryId && row.userId === userId);
  }
}

const jpeg = Uint8Array.from([
  0xff, 0xd8, 0xff, 0xc0, 0x00, 0x0b, 0x08, 0x00, 0x01, 0x00, 0x01, 0x01, 0x01, 0x11, 0x00, 0xff, 0xd9,
]);

function service(enabled: boolean, storage = new MemoryObjectStorage(), store = new MemoryMediaStore()) {
  return {
    storage,
    store,
    media: new JournalMediaService(store, storage, { enabled, maxBytes: 1024, urlTtlSeconds: 60 }),
  };
}

describe('journal media', () => {
  it('rejects upload while the photo flag is off and does not store an object', async () => {
    const { media, storage } = service(false);
    await expect(media.attach(userA, entryA, jpeg, 'image/jpeg')).rejects.toBeInstanceOf(ApiError);
    expect(storage.objects.size).toBe(0);
    await expect(media.list(userA, entryA)).resolves.toEqual({ items: [] });
  });

  it('lets the owner read a private signed url and hides it from another user', async () => {
    const { media } = service(true);
    const saved = await media.attach(userA, entryA, jpeg, 'image/jpeg', );
    expect(saved.url.startsWith('memory://')).toBe(true);
    expect(saved.url.startsWith('https://')).toBe(false);
    const listed = await media.list(userA, entryA);
    expect(listed.items).toHaveLength(1);
    await expect(media.list(userB, entryA)).rejects.toMatchObject({ status: 404 });
    await expect(media.remove(userB, entryA, saved.id)).rejects.toMatchObject({ status: 404 });
  });

  it('rejects an invalid type, a large file, and a caller-chosen path', async () => {
    const { media, storage } = service(true);
    await expect(media.attach(userA, entryA, jpeg, 'text/plain')).rejects.toMatchObject({ status: 400 });
    await expect(media.attach(userA, entryA, jpeg, '../../etc/passwd')).rejects.toMatchObject({ status: 400 });
    await expect(media.attach(userA, entryA, new Uint8Array(2048), 'image/jpeg')).rejects.toMatchObject({ status: 400 });
    expect(storage.objects.size).toBe(0);
    expect(() => diaryStorageKey('../etc', entryA, userA, 'image/jpeg')).toThrow(/diary_storage_key/);
    const key = diaryStorageKey(userA, entryA, userB, 'image/jpeg');
    expect(isDiaryStorageKey(key)).toBe(true);
    expect(key.includes('passwd')).toBe(false);
  });

  it('soft-deletes the row before removing the object and keeps it if storage fails', async () => {
    const { media, store, storage } = service(true);
    const saved = await media.attach(userA, entryA, jpeg, 'image/jpeg');
    storage.delete = async () => {
      throw new Error('upstream');
    };
    await expect(media.remove(userA, entryA, saved.id)).rejects.toMatchObject({ status: 503 });
    expect(store.rows[0]?.deletedAt).toBeTruthy();
    expect(storage.objects.size).toBe(1);
    storage.delete = async (key) => {
      storage.objects.delete(key);
    };
    await media.releaseEntry(userA, entryA);
    expect(store.rows).toHaveLength(0);
    expect(storage.objects.size).toBe(0);
  });

  it('returns owned image bytes and nothing when the object cannot be read', async () => {
    const { media, store } = service(true);
    const saved = await media.attach(userA, entryA, jpeg, 'image/jpeg');
    const opened = await media.open(userA, entryA, saved.id);
    expect(opened?.mimeType).toBe('image/jpeg');
    expect(opened?.bytes.byteLength).toBeGreaterThan(0);
    expect(await media.open(userB, entryA, saved.id)).toBeNull();
    const closed = new JournalMediaService(store, new UnconfiguredObjectStorage(), { enabled: true, maxBytes: 1024, urlTtlSeconds: 60 });
    expect(await closed.open(userA, entryA, saved.id)).toBeNull();
    expect(store.rows[0]?.deletedAt).toBeNull();
    expect(store.rows).toHaveLength(1);
  });
});
