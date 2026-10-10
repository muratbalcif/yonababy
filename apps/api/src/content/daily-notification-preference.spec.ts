import { describe, expect, it } from 'vitest';
import type { PregnancyService } from '../pregnancy/pregnancy.service.js';
import type { PrismaService } from '../prisma/prisma.service.js';
import { DailyService } from './daily.service.js';

function service(row: { enabled: boolean; time: string | null } | null) {
  const prisma = {
    notificationPreference: {
      findUnique: async () => row,
    },
  };
  return new DailyService(prisma as unknown as PrismaService, {} as PregnancyService);
}

describe('daily notification preference', () => {
  it('keeps the daily notice on when the user has no preference row', async () => {
    await expect(service(null).readNotification('user-1')).resolves.toEqual({ enabled: true, time: null });
  });

  it('stays off after the user turns the daily notice off', async () => {
    await expect(service({ enabled: false, time: null }).readNotification('user-1')).resolves.toEqual({
      enabled: false,
      time: null,
    });
  });
});
