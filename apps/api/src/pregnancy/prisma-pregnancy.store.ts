import { Injectable } from '@nestjs/common';
import type { ContentPreferences } from '@yonababy/shared';
import { PrismaService } from '../prisma/prisma.service.js';
import type { PregnancyStore, StoredPregnancy } from './pregnancy.store.js';

const preferenceKeys = ['growth', 'spirit', 'care', 'journal'] as const;

@Injectable()
export class PrismaPregnancyStore implements PregnancyStore {
  constructor(private readonly prisma: PrismaService) {}

  async findActive(userId: string): Promise<StoredPregnancy | null> {
    const row = await this.prisma.pregnancy.findFirst({
      where: { userId, status: 'active' },
      orderBy: { id: 'asc' },
    });
    if (!row) {
      return null;
    }
    return {
      userId: row.userId,
      startDate: isoDate(row.startDate),
      dueDate: isoDate(row.dueDate),
    };
  }

  async saveActive(row: StoredPregnancy): Promise<void> {
    const existing = await this.prisma.pregnancy.findFirst({
      where: { userId: row.userId, status: 'active' },
      orderBy: { id: 'asc' },
    });
    const data = {
      startDate: utcDate(row.startDate),
      dueDate: utcDate(row.dueDate),
      status: 'active',
    };
    if (existing) {
      await this.prisma.pregnancy.update({ where: { id: existing.id }, data });
      return;
    }
    await this.prisma.pregnancy.create({
      data: { userId: row.userId, ...data },
    });
  }

  async readPreferences(userId: string): Promise<ContentPreferences | null> {
    const rows = await this.prisma.userPreference.findMany({ where: { userId } });
    if (rows.length === 0) {
      return null;
    }
    const enabled = new Map(rows.map((row) => [row.key, row.enabled]));
    if (!preferenceKeys.every((key) => enabled.has(key))) {
      return null;
    }
    return {
      growth: enabled.get('growth') === true,
      spirit: enabled.get('spirit') === true,
      care: enabled.get('care') === true,
      journal: enabled.get('journal') === true,
    };
  }

  async savePreferences(userId: string, preferences: ContentPreferences): Promise<void> {
    await this.prisma.$transaction(
      preferenceKeys.map((key) =>
        this.prisma.userPreference.upsert({
          where: { userId_key: { userId, key } },
          create: { userId, key, enabled: preferences[key] },
          update: { enabled: preferences[key] },
        }),
      ),
    );
  }
}

function utcDate(iso: string): Date {
  const [year, month, day] = iso.split('-').map(Number);
  return new Date(Date.UTC(year, month - 1, day));
}

function isoDate(value: Date): string {
  const year = value.getUTCFullYear();
  const month = String(value.getUTCMonth() + 1).padStart(2, '0');
  const day = String(value.getUTCDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}
