import { generateKeyPairSync } from 'node:crypto';
import { readdirSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { Logger } from '@nestjs/common';
import { getDocument } from 'pdfjs-dist';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from '../common/api-error.js';
import { StorageNotConfigured, UnconfiguredObjectStorage, type ObjectStorage } from '../storage/object-storage.js';
import { InMemoryStoryBookStore } from './in-memory-story-book.store.js';
import { readStoryBookConfig } from './story-book-config.js';
import type { StoryPhotoSource } from './story-book-photos.js';
import { fittedPhoto, renderStoryBookPdf, type StoryBookDocument } from './story-book-pdf.js';
import { storySections } from './story-book-order.js';
import { StoryBookService } from './story-book.service.js';
import type { StoryStoreVerifier, StoryVerifyInput, StoryVerifyResult } from './story-book-verifier.js';
import { createStoryStoreVerifier } from './story-book-verifier.js';
import type { StoryPhotoMeta, StoryStoreName } from './story-book.store.js';

function memory(id: string, userId: string, week: number | null, day: number | null, date: string, body: string, title: string | null = null) {
  return { id, userId, title, body, entryDate: date, pregnancyWeek: week, pregnancyDay: day, mood: 'grateful' as const };
}

function book() {
  const books = new InMemoryStoryBookStore();
  books.pregnancies.push({ id: 'preg-ada', userId: 'ada', babyName: 'Ada', birthDate: '2026-10-10' });
  books.pregnancies.push({ id: 'preg-ece', userId: 'ece', babyName: null, birthDate: '2026-09-01' });
  books.memories.push(
    memory('later', 'ada', 20, 2, '2026-09-01', 'İkinci metin', 'Sonraki başlık'),
    memory('earlier', 'ada', 8, 3, '2026-08-02', 'İlk metin Şükür'),
    memory('same', 'ada', 8, 1, '2026-08-01', 'Aynı hafta'),
    memory('ece', 'ece', 4, 1, '2026-05-01', 'Başka annenin cümlesi'),
  );
  return books;
}

class FakeVerifier implements StoryStoreVerifier {
  constructor(private readonly next: (input: StoryVerifyInput) => StoryVerifyResult) {}
  configured(store: StoryStoreName) {
    return store === 'app_store';
  }
  verify(input: StoryVerifyInput) {
    return Promise.resolve(this.next(input));
  }
}

function service(
  books: InMemoryStoryBookStore,
  verifier: StoryStoreVerifier,
  render = async (document: StoryBookDocument) => {
    captured.push(document);
    return Buffer.from('pdf');
  },
  photos: StoryPhotoSource = { read: async () => null },
) {
  return new StoryBookService(books, verifier, readStoryBookConfig({}, 'test'), render, photos);
}

const png = Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8/5+hHgAHggJ/PchI7wAAAABJRU5ErkJggg==', 'base64');
const jpeg = Buffer.from('ffd8ffe000104a46494600010100000100010000ffdb004300080606070605080707070909080a0c140d0c0b0b0c1912130f141d1a1f1e1d1a1c1c20242e2720222c231c1c2837292c30313434341f27393d38323c2e333432ffc0000b080001000101011100ffc4001f0000010501010101010100000000000000000102030405060708090a0bffc400b5100002010303020403050504040000017d01020300041105122131410613516107227114328191a1082342b1c11552d1f02433627282090a161718191a25262728292a3435363738393a434445464748494a535455565758595a636465666768696a737475767778797a838485868788898a92939495969798999aa2a3a4a5a6a7a8a9aab2b3b4b5b6b7b8b9bac2c3c4c5c6c7c8c9cad3d4d5d6d7d8d9dae1e2e3e4e5e6e7e8e9eaf1f2f3f4f5f6f7f8f9faffda000c03010002110311003f00fbfa28a28afd9', 'hex');

function photo(id: string, entryId: string, storageKey: string, createdAt: string): StoryPhotoMeta {
  return { id, entryId, mimeType: 'image/png', width: 1, height: 1, storageKey, createdAt };
}

const captured: StoryBookDocument[] = [];

afterEach(() => {
  vi.restoreAllMocks();
});

describe('story book', () => {
  it('orders the owner memories by week and keeps the original text', async () => {
    captured.length = 0;
    const books = book();
    const story = service(books, new FakeVerifier(() => ({ ok: true, transactionId: 'tx-1', productId: 'story.book' })));
    await story.verify('ada', { store: 'app_store', productId: 'story.book', transactionId: 'tx-1', receipt: 'signed' });
    const pdf = await story.pdf('ada', 'Benim kitabım');
    expect(pdf.toString()).toBe('pdf');
    expect(captured[0]?.title).toBe('Benim kitabım');
    expect(captured[0]?.sections.map((section) => section.week)).toEqual([8, 20]);
    expect(captured[0]?.sections[0]?.entries.map((entry) => entry.body)).toEqual(['Aynı hafta', 'İlk metin Şükür']);
    expect(JSON.stringify(captured[0])).not.toContain('Başka annenin cümlesi');
    expect(books.memories).toHaveLength(4);
  });

  it('refuses the full pdf until the store purchase is verified', async () => {
    const books = book();
    const { privateKey } = generateKeyPairSync('ec', { namedCurve: 'P-256' });
    const pem = privateKey.export({ type: 'pkcs8', format: 'pem' }).toString();
    const story = new StoryBookService(books, new FakeVerifier(() => ({ ok: false, reason: 'invalid' })), readStoryBookConfig({
      STORY_BOOK_IOS_PRODUCT_ID: 'story.book',
      APPLE_IAP_ISSUER_ID: 'issuer',
      APPLE_IAP_KEY_ID: 'key',
      APPLE_IAP_PRIVATE_KEY: pem,
      APPLE_IAP_BUNDLE_ID: 'com.yonababy.app',
    }, 'test'));
    await expect(story.pdf('ada', undefined)).rejects.toMatchObject({ status: 403, response: { code: 'story_book_locked' } });
    await expect(story.verify('ada', { store: 'app_store', productId: 'x', transactionId: 'nope', receipt: 'nope' })).rejects.toMatchObject({
      status: 400,
    });
    expect(books.purchases).toHaveLength(0);
  });

  it('builds the owner pdf while the store is not configured', async () => {
    captured.length = 0;
    const books = book();
    const story = service(books, new FakeVerifier(() => ({ ok: false, reason: 'not_configured' })));
    const pdf = await story.pdf('ada', undefined);
    expect(pdf.toString()).toBe('pdf');
    expect(captured[0]?.babyName).toBe('Ada');
    expect(JSON.stringify(captured[0])).not.toContain('Başka annenin cümlesi');
    expect(books.purchases).toHaveLength(0);
  });

  it('stores one row when the same transaction is verified again and restored', async () => {
    const books = book();
    const story = service(books, new FakeVerifier(() => ({ ok: true, transactionId: 'tx-1', productId: 'story.book' })));
    const input = { store: 'app_store' as const, productId: 'story.book', transactionId: 'tx-1', receipt: 'signed' };
    expect((await story.verify('ada', input)).entitled).toBe(true);
    expect((await story.verify('ada', input)).entitled).toBe(true);
    expect((await story.restore('ada', 'app_store', [input])).entitled).toBe(true);
    expect(books.purchases).toHaveLength(1);
    await expect(story.verify('ece', input)).rejects.toMatchObject({ status: 409 });
    expect(books.purchases).toHaveLength(1);
  });

  it('closes the stored right when the store reports a refund', async () => {
    const books = book();
    let refunded = false;
    const story = service(books, new FakeVerifier(() => (refunded
      ? { ok: false, reason: 'revoked' }
      : { ok: true, transactionId: 'tx-1', productId: 'story.book' })));
    await story.verify('ada', receipt('tx-1'));
    expect((await story.status('ada')).entitled).toBe(true);
    refunded = true;
    await expect(story.verify('ada', receipt('tx-1'))).rejects.toMatchObject({ status: 400 });
    expect((await story.status('ada')).entitled).toBe(false);
    expect(books.purchases.map((row) => row.status)).toEqual(['revoked']);
  });

  it('keeps the purchase when pdf rendering fails', async () => {
    const books = book();
    const story = service(books, new FakeVerifier(() => ({ ok: true, transactionId: 'tx-2', productId: 'story.book' })), async () => {
      throw new Error('font');
    });
    await story.verify('ada', { store: 'app_store', productId: 'story.book', transactionId: 'tx-2', receipt: 'signed' });
    await expect(story.pdf('ada', undefined)).rejects.toBeInstanceOf(ApiError);
    expect((await story.status('ada')).entitled).toBe(true);
    expect(books.memories.map((row) => row.body)).toContain('İlk metin Şükür');
  });

  it('does not grant access when the store is not configured or rejects the transaction', async () => {
    const books = book();
    const unconfigured = new StoryBookService(books, {
      configured: () => false,
      verify: async () => ({ ok: false, reason: 'not_configured' as const }),
    }, readStoryBookConfig({}, 'test'));
    await expect(unconfigured.verify('ada', { store: 'app_store', productId: 'x', transactionId: 'x', receipt: 'x' })).rejects.toMatchObject({
      status: 503,
      response: { code: 'story_book_not_configured' },
    });
    expect(books.purchases).toHaveLength(0);
    const { privateKey } = generateKeyPairSync('ec', { namedCurve: 'P-256' });
    const pem = privateKey.export({ type: 'pkcs8', format: 'pem' }).toString();
    const config = readStoryBookConfig({
      STORY_BOOK_IOS_PRODUCT_ID: 'story.book',
      APPLE_IAP_ISSUER_ID: 'issuer',
      APPLE_IAP_KEY_ID: 'key',
      APPLE_IAP_PRIVATE_KEY: pem,
      APPLE_IAP_BUNDLE_ID: 'com.yonababy.app',
      APPLE_IAP_ENVIRONMENT: 'sandbox',
    }, 'production');
    expect(config.apple?.host).toContain('sandbox');
    const rejected = createStoryStoreVerifier(config, async () => ({ status: 404, json: async () => ({}) }));
    const live = new StoryBookService(books, rejected, config);
    await expect(live.verify('ada', { store: 'app_store', productId: 'story.book', transactionId: 'missing', receipt: 'signed' })).rejects.toMatchObject({
      status: 400,
    });
    expect(books.purchases).toHaveLength(0);
  });

  it.each([401, 404])('verifies an App Review sandbox purchase when production answers %i', async (production) => {
    const { privateKey } = generateKeyPairSync('ec', { namedCurve: 'P-256' });
    const config = readStoryBookConfig({
      STORY_BOOK_IOS_PRODUCT_ID: 'story.book',
      APPLE_IAP_ISSUER_ID: 'issuer',
      APPLE_IAP_KEY_ID: 'key',
      APPLE_IAP_PRIVATE_KEY: privateKey.export({ type: 'pkcs8', format: 'pem' }).toString(),
      APPLE_IAP_BUNDLE_ID: 'com.yonababy.app',
    }, 'production');
    const input = { store: 'app_store' as const, productId: 'story.book', transactionId: '42', receipt: 'signed' };
    const info = Buffer.from(JSON.stringify({ bundleId: 'com.yonababy.app', productId: 'story.book', transactionId: '42' })).toString('base64url');
    const review = createStoryStoreVerifier(config, async (url) => (url.includes('sandbox')
      ? { status: 200, json: async () => ({ signedTransactionInfo: `h.${info}.s` }) }
      : { status: production, json: async () => ({}) }));
    await expect(review.verify(input)).resolves.toEqual({ ok: true, transactionId: '42', productId: 'story.book' });
    const badKey = createStoryStoreVerifier(config, async () => ({ status: 401, json: async () => ({}) }));
    await expect(badKey.verify(input)).resolves.toEqual({ ok: false, reason: 'invalid' });
  });

  it('writes Turkish characters and wraps a long memory across pages', async () => {
    const sections = storySections([
      memory('long', 'ada', 12, 1, '2026-08-20', `${'Şükür ve ışık. '.repeat(800)}`, 'Çağ başlığı'),
    ]);
    const pdf = await renderStoryBookPdf({
      title: 'Benim Hamilelik Hikâyem',
      babyName: 'Işık',
      birthDate: '2026-10-10',
      sections,
    });
    const text = await pdfText(pdf);
    expect(text).toContain('Şükür');
    expect(text).toContain('Işık');
    expect(text).toContain('Çağ başlığı');
    expect(text).toContain('Bu kitap burada kapanıyor.');
    expect(text).toContain('Sayfa 1');
    expect(await pdfPageCount(pdf)).toBeGreaterThan(2);
    const empty = await renderStoryBookPdf({ title: 'Benim Hamilelik Hikâyem', babyName: null, birthDate: null, sections: [] });
    expect(await pdfText(empty)).toContain('Henüz bir anın yok.');
  });

  it('places each photo under its own memory, including an ultrasound image', async () => {
    captured.length = 0;
    const books = book();
    books.photos.push(
      photo('scan', 'earlier', 'users/ada/journal/earlier/scan.png', '2026-08-02T00:00:00.000Z'),
      photo('ultra', 'later', 'users/ada/journal/later/ultra.png', '2026-09-01T00:00:00.000Z'),
    );
    const seen: string[] = [];
    const story = service(books, granted(), undefined, {
      read: async (key) => {
        seen.push(key);
        return png;
      },
    });
    await story.verify('ada', receipt('tx-photo'));
    const before = JSON.stringify({ memories: books.memories, photos: books.photos });
    await story.pdf('ada', undefined);
    const week8 = captured[0]?.sections[0]?.entries ?? [];
    expect(week8.map((entry) => entry.body)).toEqual(['Aynı hafta', 'İlk metin Şükür']);
    expect(week8[0]?.photos).toBeUndefined();
    expect(week8[1]?.photos?.map((item) => item.id)).toEqual(['scan']);
    expect(captured[0]?.sections[1]?.entries[0]?.title).toBe('Sonraki başlık');
    expect(captured[0]?.sections[1]?.entries[0]?.photos?.map((item) => item.id)).toEqual(['ultra']);
    expect(seen).toEqual(['users/ada/journal/earlier/scan.png', 'users/ada/journal/later/ultra.png']);
    expect(JSON.stringify(captured[0])).not.toContain('users/ada/journal');
    expect(before).toBe(JSON.stringify({ memories: books.memories, photos: books.photos }));
    expect(books.purchases).toHaveLength(1);
  });

  it('does not read another person photo and refuses the pdf without a purchase', async () => {
    const books = book();
    books.photos.push(photo('ece-photo', 'ece', 'users/ece/journal/ece/secret.png', '2026-05-01T00:00:00.000Z'));
    const seen: string[] = [];
    const story = service(books, granted(), undefined, {
      read: async (key) => {
        seen.push(key);
        return png;
      },
    });
    await story.pdf('ada', undefined);
    expect(seen).toEqual([]);
    expect(books.purchases).toHaveLength(0);
    await story.verify('ada', receipt('tx-ada'));
    captured.length = 0;
    await story.pdf('ada', undefined);
    expect(seen).toEqual([]);
    expect(JSON.stringify(captured[0])).not.toContain('secret.png');
    expect(JSON.stringify(captured[0])).not.toContain('Başka annenin cümlesi');
  });

  it('skips an unreadable image, keeps the purchase, and leaves the memories unchanged', async () => {
    captured.length = 0;
    const books = book();
    books.photos.push(
      photo('ok', 'same', 'users/ada/journal/same/ok.png', '2026-08-01T00:00:00.000Z'),
      photo('gone', 'earlier', 'users/ada/journal/earlier/gone.png', '2026-08-02T00:00:00.000Z'),
    );
    const logs: string[] = [];
    vi.spyOn(Logger.prototype, 'log').mockImplementation((message: unknown) => {
      logs.push(String(message));
    });
    const story = service(books, granted(), undefined, {
      read: async (key) => {
        if (key.endsWith('gone.png')) {
          throw new Error('unreadable');
        }
        return png;
      },
    });
    await story.verify('ada', receipt('tx-skip'));
    const before = JSON.stringify({ memories: books.memories, photos: books.photos, purchases: books.purchases });
    const pdf = await story.pdf('ada', undefined);
    expect(pdf.toString()).toBe('pdf');
    expect(captured[0]?.sections[0]?.entries[0]?.photos?.map((item) => item.id)).toEqual(['ok']);
    expect(captured[0]?.sections[0]?.entries[1]?.photos).toBeUndefined();
    expect(logs.filter((line) => line.startsWith('story_book_photo_skipped'))).toEqual(['story_book_photo_skipped count=1']);
    expect(logs.join('\n')).not.toContain('gone.png');
    expect(logs.join('\n')).not.toContain('users/ada');
    expect(before).toBe(JSON.stringify({ memories: books.memories, photos: books.photos, purchases: books.purchases }));
    expect((await story.status('ada')).entitled).toBe(true);
  });

  it('keeps the page layout when a large image or a broken image is embedded', async () => {
    const box = fittedPhoto(8000, 6000, 480, 280);
    expect(box).toEqual({ width: 373, height: 280 });
    expect(box.width / box.height).toBeCloseTo(8000 / 6000, 2);
    expect(fittedPhoto(10, 20, 480, 280)).toEqual({ width: 10, height: 20 });
    const sections = storySections([
      {
        ...memory('long', 'ada', 12, 1, '2026-08-20', `${'Şükür ve ışık. '.repeat(400)}`, 'Uzun anı'),
        photos: [
          { id: 'large', mimeType: 'image/png', width: 8000, height: 6000, bytes: png },
          { id: 'ultra', mimeType: 'image/jpeg', width: 1600, height: 900, bytes: jpeg },
          { id: 'broken', mimeType: 'image/png', width: 4000, height: 3000, bytes: Uint8Array.from([1, 2, 3, 4]) },
        ],
      },
      memory('plain', 'ada', 13, 1, '2026-08-21', 'Fotoğrafsız anı Çağ'),
    ]);
    const before = storyTemps();
    const pdf = await renderStoryBookPdf({
      title: 'Benim Hamilelik Hikâyem',
      babyName: 'Işık',
      birthDate: '2026-10-10',
      sections,
    });
    expect(storyTemps()).toEqual(before);
    const text = await pdfText(pdf);
    expect(text).toContain('Uzun anı');
    expect(text).toContain('Fotoğrafsız anı Çağ');
    expect(text).toContain('Şükür');
    expect(text).toContain('Sayfa 1');
    const pages = await pdfPageCount(pdf);
    expect(pages).toBeGreaterThan(2);
    expect(text).toContain(`Sayfa ${pages}`);
    expect(embeddedImages(pdf)).toBe(2);
  });

  it('does not invent a public media url when object storage is unconfigured', async () => {
    const storage: ObjectStorage = new UnconfiguredObjectStorage();
    await expect(storage.read('users/ada/journal/earlier/scan.png')).resolves.toBeNull();
    await expect(storage.createSignedUrl('users/ada/journal/earlier/scan.png', 30)).rejects.toBeInstanceOf(StorageNotConfigured);
  });
});

function granted(): StoryStoreVerifier {
  return new FakeVerifier(() => ({ ok: true, transactionId: 'tx-1', productId: 'story.book' }));
}

function receipt(transactionId: string) {
  return { store: 'app_store' as const, productId: 'story.book', transactionId, receipt: 'signed' };
}

function storyTemps(): string[] {
  return readdirSync(tmpdir()).filter((name) => name.startsWith('yonababy-story'));
}

function embeddedImages(file: Buffer): number {
  const text = file.toString('latin1');
  return (text.split('/Subtype /Image').length - 1) - (text.split('/SMask').length - 1);
}

async function pdfText(file: Buffer): Promise<string> {
  const doc = await getDocument({ data: new Uint8Array(file), isEvalSupported: false, disableWorker: true } as never).promise;
  const pages: string[] = [];
  for (let number = 1; number <= doc.numPages; number += 1) {
    const page = await doc.getPage(number);
    const content = await page.getTextContent();
    pages.push(content.items.map((item) => ('str' in item ? item.str : '')).join(' '));
  }
  return pages.join('\n');
}

async function pdfPageCount(file: Buffer): Promise<number> {
  const doc = await getDocument({ data: new Uint8Array(file), isEvalSupported: false, disableWorker: true } as never).promise;
  return doc.numPages;
}
