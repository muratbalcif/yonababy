import { Injectable } from '@nestjs/common';
import {
  isSourceType,
  mobileWeekView,
  type ContentPreferences,
  type StoredWeekSize,
  type WeekDevelopment,
} from '@yonababy/shared';
import { weekDevelopmentType, weekSizeType } from './published-content.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { PREGNANCY_STATUS } from './pregnancy-audit.js';
import { openingSpouseReminder } from './spouse-reminder-plan.js';
import {
  ActivePregnancyConflict,
  type PregnancyAuditWrite,
  type PregnancyStore,
  type StoredPregnancy,
} from './pregnancy.store.js';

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
    return toStored(row);
  }

  async findLatestBorn(userId: string): Promise<StoredPregnancy | null> {
    const row = await this.prisma.pregnancy.findFirst({
      where: { userId, status: PREGNANCY_STATUS.closed, birthDate: { not: null } },
      orderBy: { closedAt: 'desc' },
    });
    return row ? toStored(row) : null;
  }

  async findLatestClosed(userId: string): Promise<StoredPregnancy | null> {
    const row = await this.prisma.pregnancy.findFirst({
      where: { userId, status: PREGNANCY_STATUS.closed, birthDate: null },
      orderBy: { closedAt: 'desc' },
    });
    return row ? toStored(row) : null;
  }

  async createActive(
    row: Pick<StoredPregnancy, 'userId' | 'startDate' | 'dueDate'>,
    now?: Date,
  ): Promise<StoredPregnancy> {
    try {
      const prior = await this.prisma.pregnancy.findFirst({
        where: { userId: row.userId, setupCompletedAt: { not: null } },
        select: { id: true },
      });
      const config = await this.prisma.notificationSystemConfig.findUnique({
        where: { id: 'default' },
        select: { spouseInviteDelayHours: true },
      });
      const plan = openingSpouseReminder(Boolean(prior), now ?? null, config?.spouseInviteDelayHours ?? 24);
      const created = await this.prisma.pregnancy.create({
        data: {
          userId: row.userId,
          startDate: utcDate(row.startDate),
          dueDate: utcDate(row.dueDate),
          status: PREGNANCY_STATUS.active,
          ...(plan ?? {}),
        },
      });
      return toStored(created);
    } catch (error) {
      if (isUniqueViolation(error)) {
        throw new ActivePregnancyConflict();
      }
      throw error;
    }
  }

  async updateActiveDates(
    id: string,
    userId: string,
    dates: Pick<StoredPregnancy, 'startDate' | 'dueDate'>,
    audit: PregnancyAuditWrite,
  ): Promise<void> {
    await this.prisma.$transaction(async (tx) => {
      const updated = await tx.pregnancy.updateMany({
        where: { id, userId, status: PREGNANCY_STATUS.active },
        data: { startDate: utcDate(dates.startDate), dueDate: utcDate(dates.dueDate) },
      });
      if (updated.count !== 1) {
        throw new ActivePregnancyConflict();
      }
      await tx.auditLog.create({ data: auditData(audit) });
    });
  }

  async updateBabyName(id: string, userId: string, babyName: string | null): Promise<boolean> {
    const updated = await this.prisma.pregnancy.updateMany({
      where: { id, userId, status: 'active' },
      data: { babyName },
    });
    return updated.count === 1;
  }

  async recordBirth(
    id: string,
    userId: string,
    birthDate: string,
    babyName: string | null | undefined,
    audit: PregnancyAuditWrite,
  ): Promise<boolean> {
    return this.prisma.$transaction(async (tx) => {
      const updated = await tx.pregnancy.updateMany({
        where: { id, userId, birthDate: null },
        data: {
          status: PREGNANCY_STATUS.closed,
          closedAt: new Date(),
          birthDate: utcDate(birthDate),
          ...(babyName !== undefined ? { babyName } : {}),
        },
      });
      if (updated.count !== 1) {
        return false;
      }
      await tx.auditLog.create({ data: auditData(audit) });
      return true;
    });
  }

  async correctBirth(
    id: string,
    userId: string,
    birthDate: string,
    babyName: string | null | undefined,
    audit: PregnancyAuditWrite,
  ): Promise<boolean> {
    return this.prisma.$transaction(async (tx) => {
      const updated = await tx.pregnancy.updateMany({
        where: { id, userId, status: PREGNANCY_STATUS.closed, birthDate: { not: null } },
        data: {
          birthDate: utcDate(birthDate),
          ...(babyName !== undefined ? { babyName } : {}),
        },
      });
      if (updated.count !== 1) {
        return false;
      }
      await tx.auditLog.create({ data: auditData(audit) });
      return true;
    });
  }

  async undoBirth(id: string, userId: string, audit: PregnancyAuditWrite): Promise<boolean> {
    try {
      return await this.prisma.$transaction(async (tx) => {
        const updated = await tx.pregnancy.updateMany({
          where: { id, userId, status: PREGNANCY_STATUS.closed, birthDate: { not: null } },
          data: { status: PREGNANCY_STATUS.active, birthDate: null, closedAt: null },
        });
        if (updated.count !== 1) {
          return false;
        }
        await tx.auditLog.create({ data: auditData(audit) });
        return true;
      });
    } catch (error) {
      if (isUniqueViolation(error)) {
        throw new ActivePregnancyConflict();
      }
      throw error;
    }
  }

  async closeActive(id: string, userId: string, audit: PregnancyAuditWrite): Promise<boolean> {
    return this.prisma.$transaction(async (tx) => {
      const updated = await tx.pregnancy.updateMany({
        where: { id, userId, status: PREGNANCY_STATUS.active },
        data: { status: PREGNANCY_STATUS.closed, closedAt: new Date() },
      });
      if (updated.count !== 1) {
        return false;
      }
      await tx.auditLog.create({ data: auditData(audit) });
      return true;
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
      spiritTheme: rows.find((row) => row.key === 'spiritTheme')?.value ?? null,
    };
  }

  async findPublishedWeek(week: number): Promise<WeekDevelopment | null> {
    const row = await this.prisma.content.findFirst({
      where: { week, status: 'published', type: weekDevelopmentType },
      include: { sources: true },
      orderBy: { version: 'desc' },
    });
    if (!row || row.week === null) {
      return null;
    }
    return mobileWeekView({
      id: row.id,
      week: row.week,
      title: row.title,
      summary: row.summary ?? '',
      babyDevelopment: row.babyDevelopment ?? '',
      motherChanges: row.motherChanges ?? '',
      notes: row.body,
      status: 'published',
      version: row.version,
      authorId: row.authorId ?? '',
      approvedById: row.approvedById,
      publishedAt: row.publishedAt ? row.publishedAt.toISOString() : null,
      reviewedAt: row.reviewedAt ? row.reviewedAt.toISOString() : null,
      updatedAt: row.updatedAt.toISOString(),
      sources: row.sources.map((source) => ({
        id: source.id,
        title: source.title?.trim() || source.reference.trim(),
        organization: source.organization ?? '',
        url: source.url ?? '',
        publishedOn: null,
        accessedOn: source.accessedOn ? isoDate(source.accessedOn) : '1970-01-01',
        sourceType: isSourceType(source.sourceType) ? source.sourceType : 'other',
        note: source.reference,
      })),
    });
  }

  async findPublishedWeekSize(week: number): Promise<StoredWeekSize | null> {
    const row = await this.prisma.content.findFirst({
      where: { week, status: 'published', type: weekSizeType },
      include: { sources: true },
      orderBy: { version: 'desc' },
    });
    if (!row || row.week === null) {
      return null;
    }
    const source = publishedSource(row.sources);
    return {
      week: row.week,
      status: row.status,
      comparisonName: row.comparisonName,
      lengthValue: row.lengthValue === null ? null : Number(row.lengthValue),
      lengthUnit: row.lengthUnit,
      lengthMeasurementType: row.lengthMeasurementType,
      weightValue: row.weightValue === null ? null : Number(row.weightValue),
      weightUnit: row.weightUnit,
      imageKey: row.imageKey,
      reviewedAt: row.reviewedAt ? row.reviewedAt.toISOString() : null,
      sourceName: source.name,
      sourceUrl: source.url,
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
    if (preferences.spiritTheme === null) {
      await this.prisma.userPreference.deleteMany({ where: { userId, key: 'spiritTheme' } });
    } else if (typeof preferences.spiritTheme === 'string') {
      await this.prisma.userPreference.upsert({
        where: { userId_key: { userId, key: 'spiritTheme' } },
        create: { userId, key: 'spiritTheme', enabled: true, value: preferences.spiritTheme },
        update: { enabled: true, value: preferences.spiritTheme },
      });
    }
  }

  async hasActiveSpiritTheme(slug: string): Promise<boolean> {
    const theme = await this.prisma.spiritTheme.findUnique({ where: { slug } });
    return theme?.active === true;
  }
}

function toStored(row: {
  id: string;
  userId: string;
  startDate: Date;
  dueDate: Date;
  status: string;
  closedAt: Date | null;
  birthDate: Date | null;
  babyName: string | null;
}): StoredPregnancy {
  return {
    id: row.id,
    userId: row.userId,
    startDate: isoDate(row.startDate),
    dueDate: isoDate(row.dueDate),
    status: row.status === PREGNANCY_STATUS.closed ? PREGNANCY_STATUS.closed : PREGNANCY_STATUS.active,
    closedAt: row.closedAt ? row.closedAt.toISOString() : null,
    birthDate: row.birthDate ? isoDate(row.birthDate) : null,
    babyName: row.babyName?.trim() || null,
  };
}

function auditData(audit: PregnancyAuditWrite) {
  return {
    actorId: audit.actorId,
    action: audit.action,
    targetType: 'pregnancy',
    targetId: audit.targetId,
    note: audit.note,
  };
}

function isUniqueViolation(error: unknown): boolean {
  return typeof error === 'object' && error !== null && 'code' in error && error.code === 'P2002';
}

function utcDate(iso: string): Date {
  const [year, month, day] = iso.split('-').map(Number);
  return new Date(Date.UTC(year, month - 1, day));
}

function publishedSource(sources: Array<{
  title: string | null;
  url: string | null;
  organization: string | null;
  reference: string;
}>): { name: string | null; url: string | null } {
  const named = sources.map((source) => ({
    name: source.title?.trim() || source.organization?.trim() || source.reference.trim() || null,
    url: source.url?.trim() || null,
  }));
  return named.find((source) => source.name && source.url) ?? named[0] ?? { name: null, url: null };
}

function isoDate(value: Date): string {
  const year = value.getUTCFullYear();
  const month = String(value.getUTCMonth() + 1).padStart(2, '0');
  const day = String(value.getUTCDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}
