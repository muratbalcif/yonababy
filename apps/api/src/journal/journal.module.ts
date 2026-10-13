import { Module } from '@nestjs/common';
import { IdentityModule } from '../identity/identity.module.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { OBJECT_STORAGE, UnconfiguredObjectStorage, type ObjectStorage } from '../storage/object-storage.js';
import { R2ObjectStorage, readR2Config } from '../storage/r2-object-storage.js';
import { admobPublicKey, readSsvQuery, verifyAdmobSignature } from './journal-photo-ssv.js';
import { JournalPhotoController, JournalPhotoSsvController } from './journal-photo.controller.js';
import { JournalPhotoService } from './journal-photo.service.js';
import { JournalController } from './journal.controller.js';
import { JournalMediaController } from './journal-media.controller.js';
import { JournalMediaService, readDiaryMediaConfig } from './journal-media.service.js';
import { PrismaJournalDb } from './prisma-journal.db.js';
import { PrismaJournalMediaStore } from './prisma-journal-media.db.js';
import { PrismaJournalPhotoDirectory } from './prisma-journal-photo.db.js';
import { JournalService } from './journal.service.js';

@Module({
  imports: [IdentityModule],
  controllers: [JournalPhotoController, JournalPhotoSsvController, JournalController, JournalMediaController],
  providers: [
    {
      provide: OBJECT_STORAGE,
      useFactory: () => {
        const config = readR2Config(process.env);
        return config ? new R2ObjectStorage(config) : new UnconfiguredObjectStorage();
      },
    },
    {
      provide: JournalMediaService,
      inject: [PrismaService, OBJECT_STORAGE],
      useFactory: (prisma: PrismaService, storage: ObjectStorage) =>
        new JournalMediaService(new PrismaJournalMediaStore(prisma), storage, readDiaryMediaConfig(process.env)),
    },
    {
      provide: JournalService,
      inject: [PrismaService, JournalMediaService],
      useFactory: (prisma: PrismaService, media: JournalMediaService) => new JournalService(new PrismaJournalDb(prisma), media),
    },
    {
      provide: JournalPhotoService,
      inject: [PrismaService],
      useFactory: (prisma: PrismaService) => {
        const enabled = process.env.ADMOB_SSV_ENABLED === 'true';
        const keysUrl = process.env.ADMOB_SSV_KEYS_URL || 'https://www.gstatic.com/admob/reward/verifier-keys.json';
        return new JournalPhotoService(new PrismaJournalPhotoDirectory(prisma, enabled), (query) => verifyConfiguredSsv(query, enabled, keysUrl));
      },
    },
  ],
  exports: [OBJECT_STORAGE],
})
export class JournalModule {}

const keyCache: { at: number; keys: Map<string, string> } = { at: 0, keys: new Map() };

async function verifyConfiguredSsv(query: string, enabled: boolean, keysUrl: string): Promise<boolean> {
  if (!enabled) {
    return false;
  }
  const parsed = readSsvQuery(query);
  if (!parsed) {
    return false;
  }
  const pem = await admobKey(parsed.keyId, keysUrl);
  if (!pem) {
    return false;
  }
  return verifyAdmobSignature(parsed.payload, parsed.signature, admobPublicKey(pem));
}

async function admobKey(keyId: string, keysUrl: string): Promise<string | null> {
  if (Date.now() - keyCache.at > 60 * 60 * 1000 || keyCache.keys.size === 0) {
    const response = await fetch(keysUrl);
    if (!response.ok) {
      return null;
    }
    const body = await response.json() as { keys?: Array<{ keyId?: number; pem?: string }> };
    const keys = new Map<string, string>();
    for (const key of body.keys ?? []) {
      if (key.keyId != null && key.pem) {
        keys.set(String(key.keyId), key.pem);
      }
    }
    keyCache.at = Date.now();
    keyCache.keys = keys;
  }
  return keyCache.keys.get(keyId) ?? null;
}
