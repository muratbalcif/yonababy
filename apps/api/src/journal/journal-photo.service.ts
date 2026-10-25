import { ApiError } from '../common/api-error.js';
import { readSsvQuery } from './journal-photo-ssv.js';
import type { PhotoAllowance } from './journal-photo.js';
import type { PhotoGrantResult } from './prisma-journal-photo.db.js';

export interface JournalPhotoDirectory {
  readonly ssvEnabled: boolean;
  snapshot(userId: string, entryId: string, now: Date): Promise<PhotoAllowance>;
  openChallenge(userId: string): Promise<{ challengeId: string }>;
  grantVerified(userId: string, challengeId: string, transactionId: string): Promise<PhotoGrantResult>;
}

export class JournalPhotoService {
  constructor(
    private readonly directory: JournalPhotoDirectory,
    private readonly verify: (query: string) => Promise<boolean>,
  ) {}

  allowance(userId: string, entryId: string, now = new Date()): Promise<PhotoAllowance> {
    return this.directory.snapshot(userId, entryId, now);
  }

  challenge(userId: string): Promise<{ challengeId: string; customData: string }> {
    return this.directory.openChallenge(userId).then((row) => ({ challengeId: row.challengeId, customData: row.challengeId }));
  }

  async acceptSsv(query: string): Promise<void> {
    if (!this.directory.ssvEnabled) {
      throw new ApiError(404, 'journal_not_found', 'Anı bulunamadı.');
    }
    const parsed = readSsvQuery(query);
    const expectedAdUnit = process.env.ADMOB_JOURNAL_REWARDED_AD_UNIT_ID;
    const fresh = parsed?.timestamp != null && Math.abs(Date.now() - parsed.timestamp) < 10 * 60 * 1000;
    // AdMob's URL verification uses fixed sample identifiers rather than
    // the production ad unit. Only a cryptographically verified probe is accepted.
    const isGoogleUrlProbe = parsed?.adUnit === '1234567890'
      && parsed.transactionId === '123456789'
      && parsed.userId == null
      && parsed.customData == null;
    const trusted = parsed !== null
      && fresh
      && (isGoogleUrlProbe || (Boolean(expectedAdUnit) && parsed.adUnit === expectedAdUnit))
      && await this.verify(query);
    if (!trusted) {
      throw new ApiError(400, 'reward_not_verified', 'Reklam ödülü doğrulanamadı.');
    }
    if (isGoogleUrlProbe) return; // Never grant rewards to URL-verification probes.
    if (!parsed.userId && !parsed.customData) {
      throw new ApiError(400, 'reward_not_verified', 'Reklam ödülü doğrulanamadı.');
    }
    if (!parsed.userId || !parsed.customData) {
      throw new ApiError(400, 'reward_not_verified', 'Reklam ödülü doğrulanamadı.');
    }
    const result = await this.directory.grantVerified(parsed.userId, parsed.customData, parsed.transactionId);
    if (result === 'rejected') {
      throw new ApiError(400, 'reward_not_verified', 'Reklam ödülü doğrulanamadı.');
    }
  }
}
