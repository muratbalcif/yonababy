const uuid = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

export const DIARY_IMAGE_TYPES = ['image/jpeg', 'image/png', 'image/webp'] as const;

export type DiaryImageType = (typeof DIARY_IMAGE_TYPES)[number];

const extensions: Record<DiaryImageType, string> = {
  'image/jpeg': 'jpg',
  'image/png': 'png',
  'image/webp': 'webp',
};

export function isDiaryImageType(value: string): value is DiaryImageType {
  return (DIARY_IMAGE_TYPES as readonly string[]).includes(value);
}

export function diaryStorageKey(userId: string, entryId: string, mediaId: string, mimeType: DiaryImageType): string {
  if (!uuid.test(userId) || !uuid.test(entryId) || !uuid.test(mediaId)) {
    throw new Error('diary_storage_key');
  }
  return `users/${userId.toLowerCase()}/journal/${entryId.toLowerCase()}/${mediaId.toLowerCase()}.${extensions[mimeType]}`;
}

export function isDiaryStorageKey(value: string): boolean {
  return /^users\/[0-9a-f-]{36}\/journal\/[0-9a-f-]{36}\/[0-9a-f-]{36}\.(jpg|png|webp)$/.test(value);
}
