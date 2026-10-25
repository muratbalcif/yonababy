import { randomUUID } from 'node:crypto';
import { ApiError } from '../common/api-error.js';
import { StorageNotConfigured, type ObjectStorage } from '../storage/object-storage.js';
import type { PrenatalDb } from './prenatal.db.js';

const MAX_BYTES = 8_388_608;
const ALLOWED = new Set(['application/pdf', 'image/jpeg', 'image/png']);

export function sniffPrenatalFile(bytes: Uint8Array, declared: string): { mimeType: string } | null {
  if (bytes.byteLength < 8 || bytes.byteLength > MAX_BYTES || !ALLOWED.has(declared)) return null;
  if (declared === 'application/pdf' && ascii(bytes, 0, 4) === '%PDF') return { mimeType: declared };
  if (declared === 'image/jpeg' && bytes[0] === 0xff && bytes[1] === 0xd8) return { mimeType: declared };
  if (declared === 'image/png' && bytes[0] === 0x89 && ascii(bytes, 1, 3) === 'PNG') return { mimeType: declared };
  return null;
}

export function prenatalStorageKey(userId: string, userTestId: string, id: string, mimeType: string): string {
  const ext = mimeType === 'application/pdf' ? 'pdf' : mimeType === 'image/png' ? 'png' : 'jpg';
  return `prenatal/${userId}/${userTestId}/${id}.${ext}`;
}

export function safeFileName(value: string): string {
  const name = value.split(/[/\\]/).pop()?.replace(/[^\w.\- ]+/g, '').trim() ?? '';
  return (name || 'belge').slice(0, 120);
}

export class PrenatalFileService {
  constructor(
    private readonly db: PrenatalDb,
    private readonly storage: ObjectStorage,
    private readonly urlTtlSeconds = 120,
  ) {}

  async attach(userId: string, userTestId: string, bytes: Uint8Array, declared: string, fileName: string): Promise<{ id: string; url: string }> {
    const owned = (await this.db.rows(userId)).find((row) => row.id === userTestId);
    if (!owned) throw new ApiError(404, 'prenatal_not_found', 'Kayıt bulunamadı.');
    const file = sniffPrenatalFile(bytes, declared);
    if (!file) throw new ApiError(400, 'validation_error', 'Dosya kabul edilmedi.');
    const id = randomUUID();
    const storageKey = prenatalStorageKey(userId, userTestId, id, file.mimeType);
    try {
      await this.storage.put({ storageKey, body: bytes, mimeType: file.mimeType });
      await this.db.addAttachment({
        id,
        userTestId,
        storageKey,
        originalFileName: safeFileName(fileName),
        mimeType: file.mimeType,
        size: bytes.byteLength,
        createdAt: new Date().toISOString(),
      });
    } catch (error) {
      await this.storage.delete(storageKey).catch(() => undefined);
      if (error instanceof StorageNotConfigured) throw new ApiError(503, 'storage_not_configured', 'Dosya saklama hazır değil.');
      throw error;
    }
    const url = await this.storage.createSignedUrl(storageKey, this.urlTtlSeconds);
    return { id, url };
  }

  async open(userId: string, id: string): Promise<{ mimeType: string; bytes: Uint8Array; fileName: string } | null> {
    const row = await this.db.findAttachment(userId, id);
    if (!row || !row.storageKey.startsWith(`prenatal/${userId}/`)) return null;
    try {
      const bytes = await this.storage.read(row.storageKey);
      if (!bytes || bytes.byteLength === 0) return null;
      return { mimeType: row.mimeType, bytes, fileName: row.originalFileName };
    } catch {
      return null;
    }
  }

  async remove(userId: string, id: string): Promise<void> {
    const row = await this.db.findAttachment(userId, id);
    if (!row) throw new ApiError(404, 'prenatal_not_found', 'Dosya bulunamadı.');
    try {
      await this.storage.delete(row.storageKey);
    } catch (error) {
      if (error instanceof StorageNotConfigured) throw new ApiError(503, 'storage_not_configured', 'Dosya silinemedi.');
      throw error;
    }
    const removed = await this.db.removeAttachment(userId, id);
    if (!removed) throw new ApiError(404, 'prenatal_not_found', 'Dosya bulunamadı.');
  }
}

function ascii(bytes: Uint8Array, start: number, length: number): string {
  return String.fromCharCode(...bytes.slice(start, start + length));
}
