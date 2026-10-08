import { describe, expect, it } from 'vitest';
import { HadithService } from './hadith.service.js';
import { ApiError } from '../common/api-error.js';
import type { PrismaService } from '../prisma/prisma.service.js';

describe('hadith bulk publication', () => {
  it('publishes only approved, verified hadiths that already have a source', async () => {
    const updates: Array<{ where: Record<string, unknown>; data: Record<string, unknown> }> = [];
    const service = new HadithService({
      staffPermission: { findMany: async () => [{ permission: 'content.publish' }] },
      userRole: { findMany: async () => [] },
      content: {
        updateMany: async (input: { where: Record<string, unknown>; data: Record<string, unknown> }) => {
          updates.push(input);
          return { count: 3 };
        },
      },
    } as unknown as PrismaService);
    await expect(service.publishAll('00000000-0000-4000-8000-000000000001')).resolves.toEqual({ published: 3 });
    expect(updates[0]?.where).toEqual({
      type: 'hadis',
      status: 'approved',
      sources: { some: {} },
      spiritMeta: { is: { turkishTranslationStatus: 'APPROVED', verifiedAt: { not: null } } },
    });
    expect(updates[0]?.data.status).toBe('published');
    expect(updates[0]?.data.publishedAt).toBeInstanceOf(Date);
  });

  it('rejects a caller without content.publish', async () => {
    const service = new HadithService({
      staffPermission: { findMany: async () => [] },
      userRole: { findMany: async () => [] },
      content: { updateMany: async () => ({ count: 9 }) },
    } as unknown as PrismaService);
    await expect(service.publishAll('00000000-0000-4000-8000-000000000001')).rejects.toBeInstanceOf(ApiError);
  });
});
