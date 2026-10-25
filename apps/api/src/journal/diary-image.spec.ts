import { describe, expect, it } from 'vitest';
import { DiaryImageError, readDiaryImage } from './diary-image.js';

const png = Uint8Array.from([
  0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a,
  0x00, 0x00, 0x00, 0x0d, 0x49, 0x48, 0x44, 0x52,
  0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01,
  0x08, 0x06, 0x00, 0x00, 0x00, 0x1f, 0x15, 0xc4, 0x89,
  0x00, 0x00, 0x00, 0x0a, 0x49, 0x44, 0x41, 0x54,
  0x78, 0x9c, 0x63, 0x00, 0x01, 0x00, 0x00, 0x05, 0x00, 0x01, 0x0d, 0x0a, 0x2d, 0xb4,
  0x00, 0x00, 0x00, 0x00, 0x49, 0x45, 0x4e, 0x44, 0xae, 0x42, 0x60, 0x82,
]);

describe('diary image', () => {
  it('reads a png and drops an exif chunk', () => {
    const withExif = insertPngExif(png);
    const image = readDiaryImage(withExif, 'image/png', 1024);
    expect(image).toMatchObject({ mimeType: 'image/png', width: 1, height: 1 });
    expect(Buffer.from(image.body).includes(Buffer.from('GPS'))).toBe(false);
  });

  it('reads a jpeg and drops the exif segment', () => {
    const image = readDiaryImage(tinyJpeg(true), 'image/jpeg', 1024);
    expect(image).toMatchObject({ mimeType: 'image/jpeg', width: 1, height: 1 });
    expect(Buffer.from(image.body).includes(Buffer.from('GPS'))).toBe(false);
  });

  it('reads a webp and drops the exif chunk', () => {
    const image = readDiaryImage(tinyWebp(true), 'image/webp', 1024);
    expect(image).toMatchObject({ mimeType: 'image/webp', width: 1, height: 1 });
    expect(Buffer.from(image.body).includes(Buffer.from('GPS'))).toBe(false);
  });

  it('rejects a mismatched type, heic, and an oversized file', () => {
    expect(() => readDiaryImage(png, 'image/jpeg', 1024)).toThrow(DiaryImageError);
    expect(() => readDiaryImage(Uint8Array.from([0, 0, 0, 0x18, 0x66, 0x74, 0x79, 0x70, 0x68, 0x65, 0x69, 0x63]), 'image/heic', 1024)).toThrow(DiaryImageError);
    expect(() => readDiaryImage(png, 'image/png', png.length - 1)).toThrow(DiaryImageError);
  });
});

function insertPngExif(source: Uint8Array): Uint8Array {
  const iend = source.length - 12;
  const chunk = new Uint8Array(12 + 4);
  chunk.set([0, 0, 0, 4], 0);
  chunk.set([0x65, 0x58, 0x49, 0x66], 4);
  chunk.set([0x47, 0x50, 0x53, 0], 8);
  const body = new Uint8Array(iend + chunk.length + 12);
  body.set(source.subarray(0, iend), 0);
  body.set(chunk, iend);
  body.set(source.subarray(iend), iend + chunk.length);
  return body;
}

function tinyJpeg(exif: boolean): Uint8Array {
  const app1 = exif
    ? Uint8Array.from([0xff, 0xe1, 0x00, 0x08, 0x47, 0x50, 0x53, 0x00, 0x00, 0x00])
    : new Uint8Array();
  const sof = Uint8Array.from([0xff, 0xc0, 0x00, 0x0b, 0x08, 0x00, 0x01, 0x00, 0x01, 0x01, 0x01, 0x11, 0x00]);
  const end = Uint8Array.from([0xff, 0xd9]);
  const body = new Uint8Array(2 + app1.length + sof.length + end.length);
  body.set([0xff, 0xd8], 0);
  body.set(app1, 2);
  body.set(sof, 2 + app1.length);
  body.set(end, 2 + app1.length + sof.length);
  return body;
}

function tinyWebp(exif: boolean): Uint8Array {
  const vp8x = new Uint8Array(18);
  vp8x.set([0x56, 0x50, 0x38, 0x58, 10, 0, 0, 0], 0);
  const chunks = [vp8x];
  if (exif) {
    const extra = new Uint8Array(12);
    extra.set([0x45, 0x58, 0x49, 0x46, 4, 0, 0, 0, 0x47, 0x50, 0x53, 0], 0);
    chunks.push(extra);
  }
  const payload = chunks.reduce((sum, chunk) => sum + chunk.length, 0);
  const body = new Uint8Array(12 + payload);
  body.set([0x52, 0x49, 0x46, 0x46], 0);
  body[4] = (4 + payload) & 0xff;
  body.set([0x57, 0x45, 0x42, 0x50], 8);
  let offset = 12;
  for (const chunk of chunks) {
    body.set(chunk, offset);
    offset += chunk.length;
  }
  return body;
}
