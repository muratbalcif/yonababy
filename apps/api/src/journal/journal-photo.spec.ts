import { createSign, generateKeyPairSync } from 'node:crypto';
import { describe, expect, it } from 'vitest';
import { ApiError } from '../common/api-error.js';
import { MemoryObjectStorage } from '../storage/object-storage.js';
import { MemoryPhotoBook } from './journal-photo-book.js';
import { admobPublicKey, readSsvQuery, verifyAdmobSignature } from './journal-photo-ssv.js';
import { JournalPhotoService, type JournalPhotoDirectory } from './journal-photo.service.js';
import { JournalMediaService, type JournalMediaRow, type JournalMediaStore } from './journal-media.service.js';

const userA = '11111111-1111-4111-8111-111111111111';
const userB = '22222222-2222-4222-8222-222222222222';
const entryA = '33333333-3333-4333-8333-333333333333';
const entryB = '44444444-4444-4444-8444-444444444444';
const evening = new Date('2026-10-10T20:30:00.000Z');
const afterMidnight = new Date('2026-10-10T21:30:00.000Z');

const jpeg = Uint8Array.from([
  0xff, 0xd8, 0xff, 0xc0, 0x00, 0x0b, 0x08, 0x00, 0x01, 0x00, 0x01, 0x01, 0x01, 0x11, 0x00, 0xff, 0xd9,
]);

class Store implements JournalMediaStore {
  constructor(readonly book = new MemoryPhotoBook()) {
    book.owners.set(entryA, userA);
    book.owners.set(entryB, userA);
  }

  entryOwner(entryId: string) {
    return Promise.resolve(this.book.entryOwner(entryId));
  }

  place(userId: string, entryId: string, row: JournalMediaRow, now: Date) {
    return this.book.place(userId, entryId, row, now);
  }

  listActive(entryId: string, userId: string) {
    return Promise.resolve(this.book.rows.filter((row) => row.entryId === entryId && row.userId === userId && row.deletedAt === null));
  }

  findOwned(mediaId: string, userId: string) {
    return Promise.resolve(this.book.rows.find((row) => row.id === mediaId && row.userId === userId) ?? null);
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

  listEntry(entryId: string, userId: string) {
    return Promise.resolve(this.book.rows.filter((row) => row.entryId === entryId && row.userId === userId));
  }
}

function directory(book: MemoryPhotoBook): JournalPhotoDirectory {
  return {
    get ssvEnabled() {
      return book.ssvEnabled;
    },
    snapshot: async (userId, entryId, now) => book.snapshot(userId, entryId, now),
    openChallenge: async (userId) => book.openChallenge(userId),
    grantVerified: async (userId, challengeId, transactionId) => book.grantVerified(userId, challengeId, transactionId),
  };
}

function harness(verify: (query: string) => Promise<boolean> = async () => true) {
  const store = new Store();
  const storage = new MemoryObjectStorage();
  return {
    store,
    storage,
    media: new JournalMediaService(store, storage, { enabled: true, maxBytes: 1024, urlTtlSeconds: 60 }),
    photos: new JournalPhotoService(directory(store.book), verify),
  };
}


describe('lifetime free photo enforcement', () => {
  it('accepts three free uploads across entries and requires a verified credit for the fourth', async () => {
    const { media, photos, store } = harness();
    await media.attach(userA, entryA, jpeg, 'image/jpeg', evening);
    await media.attach(userA, entryB, jpeg, 'image/jpeg', evening);
    await media.attach(userA, entryA, jpeg, 'image/jpeg', evening);
    const allowance = await photos.allowance(userA, entryB, evening);
    expect(allowance.freePhotoRemaining).toBe(0);
    expect(allowance.userTotalPhotoCount).toBe(3);
    await expect(media.attach(userA, entryB, jpeg, 'image/jpeg', evening))
      .rejects.toMatchObject({ status: 403, response: { code: 'diary_photo_reward_required' } });
    const challenge = await photos.challenge(userA);
    await photos.acceptSsv(query(userA, challenge.challengeId, 'tx-lifetime-4'));
    await media.attach(userA, entryB, jpeg, 'image/jpeg', evening);
    expect(store.book.rows).toHaveLength(4);
    await expect(media.attach(userA, entryA, jpeg, 'image/jpeg', evening))
      .rejects.toMatchObject({ status: 403, response: { code: 'diary_photo_reward_required' } });
  });

  it('does not restore free credits after deleting a photo or crossing midnight', async () => {
    const { media, photos, store } = harness();
    await media.attach(userA, entryA, jpeg, 'image/jpeg', evening);
    await media.attach(userA, entryA, jpeg, 'image/jpeg', evening);
    await media.attach(userA, entryB, jpeg, 'image/jpeg', evening);
    store.book.rows[0].deletedAt = evening.toISOString();
    const after = await photos.allowance(userA, entryA, afterMidnight);
    expect(after.freePhotoRemaining).toBe(0);
    await expect(media.attach(userA, entryA, jpeg, 'image/jpeg', afterMidnight))
      .rejects.toMatchObject({ status: 403, response: { code: 'diary_photo_reward_required' } });
  });
});

describe('journal photo allowance', () => {
  it('gives the first Istanbul-day photo for free and asks for a reward on the next one', async () => {
    const { media, photos } = harness();
    await media.attach(userA, entryA, jpeg, 'image/jpeg', evening);
    const used = await photos.allowance(userA, entryB, evening);
    expect(used.freeUsed).toBe(true);
    expect(used.freeAvailable).toBe(false);
    expect(used.rewardRequired).toBe(true);
    expect(used.date).toBe('2026-10-10');
    expect(used.resetsOn).toBe('2026-10-11');
    await expect(media.attach(userA, entryB, jpeg, 'image/jpeg', evening)).rejects.toMatchObject({
      status: 403,
      response: { code: 'diary_photo_reward_required' },
    });
    expect(used.entryPhotoCount).toBe(0);
  });

  it('keeps one reward for one photo and ignores a repeated transaction', async () => {
    const { media, photos, store } = harness();
    await media.attach(userA, entryA, jpeg, 'image/jpeg', evening);
    const first = await photos.challenge(userA);
    await photos.acceptSsv(query(userA, first.challengeId, 'tx-1'));
    await photos.acceptSsv(query(userA, first.challengeId, 'tx-1'));
    expect(store.book.rewards.filter((row) => row.status === 'available')).toHaveLength(1);
    await media.attach(userA, entryB, jpeg, 'image/jpeg', evening);
    await expect(media.attach(userA, entryA, jpeg, 'image/jpeg', evening)).rejects.toMatchObject({ status: 403 });
    expect(store.book.rows).toHaveLength(2);
  });

  it('does not grant a reward when the signature check fails', async () => {
    const { photos, store } = harness(async () => false);
    const challenge = await photos.challenge(userA);
    await expect(photos.acceptSsv(query(userA, challenge.challengeId, 'tx-2'))).rejects.toMatchObject({
      status: 400,
      response: { code: 'reward_not_verified' },
    });
    expect(store.book.rewards.every((row) => row.status === 'pending')).toBe(true);
  });

  it('does not reset the free photo when another entry is created', async () => {
    const { media, store } = harness();
    await media.attach(userA, entryA, jpeg, 'image/jpeg', evening);
    store.book.owners.set('55555555-5555-4555-8555-555555555555', userA);
    await expect(media.attach(userA, '55555555-5555-4555-8555-555555555555', jpeg, 'image/jpeg', evening)).rejects.toMatchObject({
      status: 403,
    });
  });

  it('shares one allowance for the same user from either client', async () => {
    const { media } = harness();
    await media.attach(userA, entryA, jpeg, 'image/jpeg', evening);
    await expect(media.attach(userA, entryB, jpeg, 'image/jpeg', evening)).rejects.toMatchObject({ status: 403 });
  });

  it('opens a new free photo after the Istanbul midnight', async () => {
    const { media, photos } = harness();
    await media.attach(userA, entryA, jpeg, 'image/jpeg', evening);
    const next = await photos.allowance(userA, entryA, afterMidnight);
    expect(next.date).toBe('2026-10-11');
    expect(next.freeAvailable).toBe(true);
    await media.attach(userA, entryA, jpeg, 'image/jpeg', afterMidnight);
    expect(next.entryPhotoLimit).toBe(3);
  });

  it('stops at three photos on one entry for both a photo and an ultrasound', async () => {
    const { media, photos, store } = harness();
    await media.attach(userA, entryA, jpeg, 'image/jpeg', evening);
    for (let index = 0; index < 2; index += 1) {
      const challenge = await photos.challenge(userA);
      await photos.acceptSsv(query(userA, challenge.challengeId, `ultra-${index}`));
      await media.attach(userA, entryA, jpeg, 'image/jpeg', evening);
    }
    const full = await photos.allowance(userA, entryA, evening);
    expect(full.entryPhotoCount).toBe(3);
    expect(full.entryPhotoRemaining).toBe(0);
    const extra = await photos.challenge(userA);
    await photos.acceptSsv(query(userA, extra.challengeId, 'ultra-extra'));
    await expect(media.attach(userA, entryA, jpeg, 'image/jpeg', evening)).rejects.toMatchObject({
      status: 409,
      response: { code: 'diary_photo_limit' },
    });
    expect(store.book.rewards.filter((row) => row.status === 'available')).toHaveLength(1);
  });

  it('lets only one of two concurrent uploads spend the free photo', async () => {
    const { media, storage } = harness();
    const results = await Promise.allSettled([
      media.attach(userA, entryA, jpeg, 'image/jpeg', evening),
      media.attach(userA, entryB, jpeg, 'image/jpeg', evening),
    ]);
    expect(results.filter((item) => item.status === 'fulfilled')).toHaveLength(1);
    expect(results.filter((item) => item.status === 'rejected')).toHaveLength(1);
    expect(storage.objects.size).toBe(1);
  });

  it('keeps the free photo when storage fails before the row is written', async () => {
    const { media, storage, photos } = harness();
    storage.put = async () => {
      throw new Error('disk');
    };
    await expect(media.attach(userA, entryA, jpeg, 'image/jpeg', evening)).rejects.toThrow('disk');
    const allowance = await photos.allowance(userA, entryA, evening);
    expect(allowance.freeAvailable).toBe(true);
    expect(storage.objects.size).toBe(0);
  });

  it('removes the object when the quota rejects the row', async () => {
    const { media, storage } = harness();
    await media.attach(userA, entryA, jpeg, 'image/jpeg', evening);
    await expect(media.attach(userA, entryB, jpeg, 'image/jpeg', evening)).rejects.toBeInstanceOf(ApiError);
    expect(storage.objects.size).toBe(1);
  });

  it('hides another user entry and does not spend their photo', async () => {
    const { media, photos } = harness();
    await expect(media.attach(userB, entryA, jpeg, 'image/jpeg', evening)).rejects.toMatchObject({ status: 404 });
    const allowance = await photos.allowance(userA, entryA, evening);
    expect(allowance.freeAvailable).toBe(true);
  });

  it('refuses a challenge when reward verification is off', async () => {
    const { photos, store } = harness();
    store.book.ssvEnabled = false;
    await expect(photos.challenge(userA)).rejects.toMatchObject({ status: 503, response: { code: 'reward_verification_unavailable' } });
    await expect(photos.acceptSsv(query(userA, entryA, 'tx-off'))).rejects.toMatchObject({ status: 404 });
  });
});

describe('admob reward signature', () => {
  it('accepts one signed callback and rejects a changed payload', () => {
    const { publicKey, privateKey } = generateKeyPairSync('ec', { namedCurve: 'prime256v1' });
    const payload = `custom_data=${entryA}&transaction_id=tx-sign&user_id=${userA}`;
    const signature = createSign('SHA256').update(payload).end().sign(privateKey).toString('base64url');
    const signed = `${payload}&signature=${signature}&key_id=7`;
    const parsed = readSsvQuery(signed);
    expect(parsed?.customData).toBe(entryA);
    expect(verifyAdmobSignature(parsed?.payload ?? '', parsed?.signature ?? '', admobPublicKey(publicKey.export({ type: 'spki', format: 'pem' }).toString()))).toBe(true);
    expect(verifyAdmobSignature(`${payload}&tampered=1`, parsed?.signature ?? '', admobPublicKey(publicKey.export({ type: 'spki', format: 'pem' }).toString()))).toBe(false);
  });
});

function query(userId: string, challengeId: string, transactionId: string): string {
  return `custom_data=${challengeId}&transaction_id=${transactionId}&user_id=${userId}&signature=test&key_id=1`;
}


// AdMob UI URL validation deliberately omits optional user_id / custom_data.
// The callback is acknowledged only after the cryptographic verifier succeeds.
describe('SSV URL verification callbacks', () => {
  it('parses the signed test payload without user_id and custom_data', () => {
    const { publicKey, privateKey } = generateKeyPairSync('ec', { namedCurve: 'prime256v1' });
    const payload = 'ad_unit=123&timestamp=1780000000000&transaction_id=test-no-user';
    const signature = createSign('SHA256').update(payload).end().sign(privateKey).toString('base64url');
    const parsed = readSsvQuery(`${payload}&signature=${signature}&key_id=7`);
    expect(parsed?.userId).toBeNull();
    expect(parsed?.customData).toBeNull();
    expect(verifyAdmobSignature(parsed!.payload, parsed!.signature, publicKey)).toBe(true);
  });

  it('does not issue a credit for a signed callback without user fields', async () => {
    const { photos, store } = harness();
    const before = store.book.rewards.length;
    // The fake verifier stands in for Google's verified signature.
    // The production verifier remains mandatory.
    const previous = process.env.ADMOB_JOURNAL_REWARDED_AD_UNIT_ID;
    process.env.ADMOB_JOURNAL_REWARDED_AD_UNIT_ID = '123';
    try {
      const payload = `ad_unit=123&timestamp=${Date.now()}&transaction_id=test-no-user`;
      await expect(photos.acceptSsv(`${payload}&signature=signature&key_id=7`)).resolves.toBeUndefined();
      expect(store.book.rewards).toHaveLength(before);
    } finally {
      if (previous === undefined) delete process.env.ADMOB_JOURNAL_REWARDED_AD_UNIT_ID;
      else process.env.ADMOB_JOURNAL_REWARDED_AD_UNIT_ID = previous;
    }
  });
});

describe('AdMob fixed URL validation probe', () => {
  const callback = (adUnit: string, transaction: string) =>
    `ad_network=5450213213286189855&ad_unit=${adUnit}&reward_amount=1&reward_item=Reward&timestamp=${Date.now()}&transaction_id=${transaction}&signature=sample&key_id=7`;

  it('acknowledges a verified AdMob URL probe without issuing photo credit', async () => {
    const { photos, store } = harness(async () => true);
    const before = store.book.rewards.length;
    await expect(photos.acceptSsv(callback('1234567890', '123456789'))).resolves.toBeUndefined();
    expect(store.book.rewards).toHaveLength(before);
  });

  it('rejects a forged URL probe', async () => {
    const { photos } = harness(async () => false);
    await expect(photos.acceptSsv(callback('1234567890', '123456789'))).rejects.toMatchObject({
      status: 400,
      response: { code: 'reward_not_verified' },
    });
  });

  it('rejects an unknown ad unit even with the test transaction id', async () => {
    const { photos } = harness(async () => true);
    await expect(photos.acceptSsv(callback('9876543210', '123456789'))).rejects.toMatchObject({ status: 400 });
  });
});
