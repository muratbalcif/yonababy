import type { StoryMemory, StoryPhoto } from './story-book-order.js';
import type { StoryPhotoMeta } from './story-book.store.js';

export type StoryPhotoSource = {
  read(storageKey: string): Promise<Uint8Array | null>;
};

export async function attachStoryPhotos(
  memories: StoryMemory[],
  photos: StoryPhotoMeta[],
  source: StoryPhotoSource,
): Promise<{ memories: StoryMemory[]; skipped: number }> {
  const owned = new Set(memories.map((row) => row.id));
  const grouped = new Map<string, StoryPhoto[]>();
  let skipped = 0;
  for (const photo of photos) {
    if (!owned.has(photo.entryId)) {
      continue;
    }
    const bytes = await readPhoto(source, photo.storageKey);
    if (!bytes) {
      skipped += 1;
      continue;
    }
    const list = grouped.get(photo.entryId) ?? [];
    list.push({
      id: photo.id,
      mimeType: photo.mimeType,
      width: photo.width,
      height: photo.height,
      bytes,
    });
    grouped.set(photo.entryId, list);
  }
  return {
    skipped,
    memories: memories.map((memory) => {
      const attached = grouped.get(memory.id);
      if (!attached || attached.length === 0) {
        return { ...memory, photos: undefined };
      }
      return { ...memory, photos: attached };
    }),
  };
}

async function readPhoto(source: StoryPhotoSource, storageKey: string): Promise<Uint8Array | null> {
  try {
    const bytes = await source.read(storageKey);
    if (!bytes || bytes.byteLength === 0) {
      return null;
    }
    return bytes;
  } catch {
    return null;
  }
}
