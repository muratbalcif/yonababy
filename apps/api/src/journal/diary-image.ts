import { isDiaryImageType, type DiaryImageType } from '@yonababy/shared';

const maxEdge = 16_000;

export class DiaryImageError extends Error {
  constructor(readonly code: 'diary_media_type' | 'diary_media_size' | 'diary_media_image') {
    super(code);
  }
}

export type DiaryImage = {
  mimeType: DiaryImageType;
  sizeBytes: number;
  width: number;
  height: number;
  body: Uint8Array;
};

export function readDiaryImage(bytes: Uint8Array, declaredMime: string, maxBytes: number): DiaryImage {
  if (bytes.byteLength < 1 || bytes.byteLength > maxBytes) {
    throw new DiaryImageError('diary_media_size');
  }
  const detected = detect(bytes);
  if (!detected || !isDiaryImageType(declaredMime) || detected !== declaredMime) {
    throw new DiaryImageError('diary_media_type');
  }
  const image = detected === 'image/jpeg' ? readJpeg(bytes) : detected === 'image/png' ? readPng(bytes) : readWebp(bytes);
  if (image.width < 1 || image.height < 1 || image.width > maxEdge || image.height > maxEdge) {
    throw new DiaryImageError('diary_media_image');
  }
  return {
    mimeType: detected,
    sizeBytes: image.body.byteLength,
    width: image.width,
    height: image.height,
    body: image.body,
  };
}

function detect(bytes: Uint8Array): DiaryImageType | null {
  if (bytes.length >= 3 && bytes[0] === 0xff && bytes[1] === 0xd8 && bytes[2] === 0xff) {
    return 'image/jpeg';
  }
  if (bytes.length >= 8 && bytes[0] === 0x89 && bytes[1] === 0x50 && bytes[2] === 0x4e && bytes[3] === 0x47) {
    return 'image/png';
  }
  if (ascii(bytes, 0, 4) === 'RIFF' && ascii(bytes, 8, 4) === 'WEBP') {
    return 'image/webp';
  }
  return null;
}

function readJpeg(bytes: Uint8Array): { width: number; height: number; body: Uint8Array } {
  const parts: Uint8Array[] = [bytes.subarray(0, 2)];
  let width = 0;
  let height = 0;
  let offset = 2;
  while (offset + 4 <= bytes.length) {
    if (bytes[offset] !== 0xff) {
      break;
    }
    const marker = bytes[offset + 1] ?? 0;
    if (marker === 0xd9 || marker === 0xda) {
      parts.push(bytes.subarray(offset));
      break;
    }
    if (marker === 0x01 || (marker >= 0xd0 && marker <= 0xd7)) {
      parts.push(bytes.subarray(offset, offset + 2));
      offset += 2;
      continue;
    }
    const length = readUint16(bytes, offset + 2);
    const next = offset + 2 + length;
    if (length < 2 || next > bytes.length) {
      throw new DiaryImageError('diary_media_image');
    }
    if (marker !== 0xe1) {
      parts.push(bytes.subarray(offset, next));
    }
    if (marker >= 0xc0 && marker <= 0xcf && marker !== 0xc4 && marker !== 0xc8 && marker !== 0xcc) {
      height = readUint16(bytes, offset + 5);
      width = readUint16(bytes, offset + 7);
    }
    offset = next;
  }
  if (!width || !height) {
    throw new DiaryImageError('diary_media_image');
  }
  return { width, height, body: concat(parts) };
}

function readPng(bytes: Uint8Array): { width: number; height: number; body: Uint8Array } {
  const parts: Uint8Array[] = [bytes.subarray(0, 8)];
  let width = 0;
  let height = 0;
  let offset = 8;
  while (offset + 12 <= bytes.length) {
    const length = readUint32(bytes, offset);
    const type = ascii(bytes, offset + 4, 4);
    const next = offset + 12 + length;
    if (next > bytes.length) {
      throw new DiaryImageError('diary_media_image');
    }
    if (type === 'IHDR' && length >= 8) {
      width = readUint32(bytes, offset + 8);
      height = readUint32(bytes, offset + 12);
    }
    if (type !== 'eXIf') {
      parts.push(bytes.subarray(offset, next));
    }
    if (type === 'IEND') {
      break;
    }
    offset = next;
  }
  if (!width || !height) {
    throw new DiaryImageError('diary_media_image');
  }
  return { width, height, body: concat(parts) };
}

function readWebp(bytes: Uint8Array): { width: number; height: number; body: Uint8Array } {
  const chunks: Uint8Array[] = [];
  let width = 0;
  let height = 0;
  let offset = 12;
  while (offset + 8 <= bytes.length) {
    const type = ascii(bytes, offset, 4);
    const size = readUint32Le(bytes, offset + 4);
    const next = offset + 8 + size + (size % 2);
    if (next > bytes.length) {
      throw new DiaryImageError('diary_media_image');
    }
    if (type === 'VP8X' && size >= 10) {
      width = 1 + bytes[offset + 12]! + (bytes[offset + 13]! << 8) + (bytes[offset + 14]! << 16);
      height = 1 + bytes[offset + 15]! + (bytes[offset + 16]! << 8) + (bytes[offset + 17]! << 16);
    }
    if (type !== 'EXIF') {
      chunks.push(bytes.subarray(offset, next));
    }
    offset = next;
  }
  if (!width || !height) {
    throw new DiaryImageError('diary_media_image');
  }
  const payload = concat(chunks);
  const body = new Uint8Array(12 + payload.length);
  body.set(asciiBytes('RIFF'), 0);
  writeUint32Le(body, 4, 4 + payload.length);
  body.set(asciiBytes('WEBP'), 8);
  body.set(payload, 12);
  return { width, height, body };
}

function concat(parts: Uint8Array[]): Uint8Array {
  const body = new Uint8Array(parts.reduce((sum, part) => sum + part.length, 0));
  let offset = 0;
  for (const part of parts) {
    body.set(part, offset);
    offset += part.length;
  }
  return body;
}

function ascii(bytes: Uint8Array, offset: number, length: number): string {
  return String.fromCharCode(...bytes.subarray(offset, offset + length));
}

function asciiBytes(value: string): Uint8Array {
  return Uint8Array.from(value, (char) => char.charCodeAt(0));
}

function readUint16(bytes: Uint8Array, offset: number): number {
  return ((bytes[offset] ?? 0) << 8) | (bytes[offset + 1] ?? 0);
}

function readUint32(bytes: Uint8Array, offset: number): number {
  return ((bytes[offset] ?? 0) << 24) | ((bytes[offset + 1] ?? 0) << 16) | ((bytes[offset + 2] ?? 0) << 8) | (bytes[offset + 3] ?? 0);
}

function readUint32Le(bytes: Uint8Array, offset: number): number {
  return (bytes[offset] ?? 0) | ((bytes[offset + 1] ?? 0) << 8) | ((bytes[offset + 2] ?? 0) << 16) | ((bytes[offset + 3] ?? 0) << 24);
}

function writeUint32Le(bytes: Uint8Array, offset: number, value: number): void {
  bytes[offset] = value & 0xff;
  bytes[offset + 1] = (value >> 8) & 0xff;
  bytes[offset + 2] = (value >> 16) & 0xff;
  bytes[offset + 3] = (value >> 24) & 0xff;
}
