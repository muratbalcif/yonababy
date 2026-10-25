import type { PrismaService } from '../prisma/prisma.service.js';
import type { PrenatalDb, PrenatalReminderRow } from './prenatal.db.js';
import type { PrenatalAttachment, PrenatalDefinition, PrenatalPregnancy, PrenatalUserRow } from './prenatal.model.js';

export class PrismaPrenatalDb implements PrenatalDb {
  constructor(private readonly prisma: PrismaService) {}

  async definitions(): Promise<PrenatalDefinition[]> {
    const rows = await this.prisma.prenatalTestDefinition.findMany({ orderBy: [{ sortOrder: 'asc' }, { code: 'asc' }] });
    return rows.map((row) => ({
      id: row.id,
      code: row.code,
      titleTr: row.titleTr,
      titleEn: row.titleEn,
      descriptionTr: row.descriptionTr,
      descriptionEn: row.descriptionEn,
      startDay: row.startDay,
      endDay: row.endDay,
      category: row.category,
      testKind: row.testKind,
      recommendationType: row.recommendationType,
      screeningGroup: row.screeningGroup,
      sourceName: row.sourceName,
      sourceUrl: row.sourceUrl,
      guidelineVersion: row.guidelineVersion,
      isActive: row.isActive,
      sortOrder: row.sortOrder,
    }));
  }

  async rows(userId: string): Promise<PrenatalUserRow[]> {
    const rows = await this.prisma.userPrenatalTest.findMany({
      where: { userId },
      include: { attachments: true },
      orderBy: { createdAt: 'asc' },
    });
    return rows.map(stripUser);
  }

  async pregnancy(userId: string): Promise<PrenatalPregnancy | null> {
    const active = await this.prisma.pregnancy.findFirst({ where: { userId, status: 'active' } });
    const row = active ?? await this.prisma.pregnancy.findFirst({
      where: { userId, status: 'born' },
      orderBy: [{ closedAt: 'desc' }, { id: 'desc' }],
    });
    if (!row) return null;
    return { id: row.id, startDate: isoDate(row.startDate), status: row.status };
  }

  async save(row: PrenatalUserRow): Promise<void> {
    const data = {
      userId: row.userId,
      pregnancyId: row.pregnancyId,
      definitionId: row.definitionId,
      customTitle: row.customTitle,
      status: row.status,
      appointmentAt: row.appointmentAt ? new Date(row.appointmentAt) : null,
      completedAt: row.completedAt ? new Date(row.completedAt) : null,
      doctorName: row.doctorName,
      hospitalName: row.hospitalName,
      notes: row.notes,
      reminderEnabled: row.reminderEnabled,
      reminderAt: row.reminderAt ? new Date(row.reminderAt) : null,
      reminderSentAt: row.reminderSentAt ? new Date(row.reminderSentAt) : null,
      createdAt: new Date(row.createdAt),
      updatedAt: new Date(row.updatedAt),
    };
    await this.prisma.userPrenatalTest.upsert({
      where: { id: row.id },
      create: { id: row.id, ...data },
      update: data,
    });
  }

  async removeCustom(userId: string, id: string): Promise<boolean> {
    const result = await this.prisma.userPrenatalTest.deleteMany({ where: { id, userId, definitionId: null } });
    return result.count === 1;
  }

  async addAttachment(row: PrenatalAttachment): Promise<void> {
    await this.prisma.prenatalTestAttachment.create({
      data: {
        id: row.id,
        userTestId: row.userTestId,
        storageKey: row.storageKey,
        originalFileName: row.originalFileName,
        mimeType: row.mimeType,
        size: row.size,
        createdAt: new Date(row.createdAt),
      },
    });
  }

  async findAttachment(userId: string, id: string): Promise<(PrenatalAttachment & { userId: string }) | null> {
    const row = await this.prisma.prenatalTestAttachment.findFirst({
      where: { id, userTest: { userId } },
      include: { userTest: { select: { userId: true } } },
    });
    if (!row) return null;
    return { ...stripAttachment(row), userId: row.userTest.userId };
  }

  async removeAttachment(userId: string, id: string): Promise<boolean> {
    const owned = await this.findAttachment(userId, id);
    if (!owned) return false;
    const result = await this.prisma.prenatalTestAttachment.deleteMany({ where: { id, userTest: { userId } } });
    return result.count === 1;
  }

  async dueReminders(now: Date): Promise<PrenatalReminderRow[]> {
    const from = new Date(now.getTime() - 15 * 60_000);
    const rows = await this.prisma.userPrenatalTest.findMany({
      where: {
        reminderEnabled: true,
        reminderSentAt: null,
        appointmentAt: { not: null },
        reminderAt: { gte: from, lte: now },
      },
      select: { id: true, userId: true, reminderAt: true },
    });
    return rows.flatMap((row) => (row.reminderAt ? [{ id: row.id, userId: row.userId, reminderAt: row.reminderAt.toISOString() }] : []));
  }

  async markReminderSent(id: string, sentAt: Date): Promise<void> {
    await this.prisma.userPrenatalTest.update({ where: { id }, data: { reminderSentAt: sentAt } });
  }
}

function stripUser(row: {
  id: string;
  userId: string;
  pregnancyId: string | null;
  definitionId: string | null;
  customTitle: string | null;
  status: string;
  appointmentAt: Date | null;
  completedAt: Date | null;
  doctorName: string | null;
  hospitalName: string | null;
  notes: string | null;
  reminderEnabled: boolean;
  reminderAt: Date | null;
  reminderSentAt: Date | null;
  createdAt: Date;
  updatedAt: Date;
  attachments: Array<{ id: string; userTestId: string; storageKey: string; originalFileName: string; mimeType: string; size: number; createdAt: Date }>;
}): PrenatalUserRow {
  return {
    id: row.id,
    userId: row.userId,
    pregnancyId: row.pregnancyId,
    definitionId: row.definitionId,
    customTitle: row.customTitle,
    status: row.status,
    appointmentAt: row.appointmentAt?.toISOString() ?? null,
    completedAt: row.completedAt?.toISOString() ?? null,
    doctorName: row.doctorName,
    hospitalName: row.hospitalName,
    notes: row.notes,
    reminderEnabled: row.reminderEnabled,
    reminderAt: row.reminderAt?.toISOString() ?? null,
    reminderSentAt: row.reminderSentAt?.toISOString() ?? null,
    createdAt: row.createdAt.toISOString(),
    updatedAt: row.updatedAt.toISOString(),
    attachments: row.attachments.map(stripAttachment),
  };
}

function stripAttachment(row: { id: string; userTestId: string; storageKey: string; originalFileName: string; mimeType: string; size: number; createdAt: Date }): PrenatalAttachment {
  return {
    id: row.id,
    userTestId: row.userTestId,
    storageKey: row.storageKey,
    originalFileName: row.originalFileName,
    mimeType: row.mimeType,
    size: row.size,
    createdAt: row.createdAt.toISOString(),
  };
}

function isoDate(value: Date): string {
  return value.toISOString().slice(0, 10);
}
