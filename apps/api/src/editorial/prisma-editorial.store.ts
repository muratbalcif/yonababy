import { Injectable } from '@nestjs/common';
import {
  isSourceType,
  type EditorialContent,
  type EditorialSource,
  type EditorialStatus,
} from '@yonababy/shared';
import { loadAccess } from '../access/prisma-access.store.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { editorialContentType, type AuditEntry, type EditorialStore } from './editorial.store.js';

@Injectable()
export class PrismaEditorialStore implements EditorialStore {
  constructor(private readonly prisma: PrismaService) {}

  async permissions(userId: string): Promise<string[]> {
    const rows = await this.prisma.staffPermission.findMany({ where: { userId } });
    return rows.map((row) => row.permission);
  }

  access(userId: string) {
    return loadAccess(this.prisma, userId);
  }

  async grant(userId: string, permissions: string[]): Promise<void> {
    await this.prisma.staffPermission.createMany({
      data: permissions.map((permission) => ({ userId, permission })),
      skipDuplicates: true,
    });
  }

  async listContent(): Promise<EditorialContent[]> {
    const rows = await this.prisma.content.findMany({
      where: { type: editorialContentType, week: { not: null } },
      include: { sources: true },
    });
    return rows.flatMap((row) => {
      if (row.week === null || !isEditorialStatusValue(row.status)) {
        return [];
      }
      return [toContent(row, row.week, row.status)];
    });
  }

  async save(content: EditorialContent): Promise<void> {
    await this.prisma.$transaction(async (tx) => {
      const data = contentData(content);
      await tx.content.upsert({
        where: { id: content.id },
        create: { id: content.id, ...data },
        update: data,
      });
      const ids = content.sources.map((source) => source.id);
      await tx.contentSource.deleteMany({
        where: { contentId: content.id, id: { notIn: ids } },
      });
      for (const source of content.sources) {
        const data = sourceData(content.id, source);
        await tx.contentSource.upsert({
          where: { id: source.id },
          create: { id: source.id, ...data },
          update: data,
        });
      }
    });
  }

  async setStatus(id: string, status: EditorialStatus): Promise<void> {
    await this.prisma.content.update({ where: { id }, data: { status } });
  }

  async record(entry: Omit<AuditEntry, 'id' | 'createdAt'>): Promise<AuditEntry> {
    const saved = await this.prisma.auditLog.create({
      data: {
        actorId: entry.actorId,
        action: entry.action,
        targetType: 'content',
        targetId: entry.targetId,
        note: entry.note,
      },
    });
    return {
      id: saved.id,
      actorId: saved.actorId,
      action: saved.action,
      targetId: saved.targetId ?? entry.targetId,
      note: saved.note,
      createdAt: saved.createdAt.toISOString(),
    };
  }

  async events(targetIds: string[]): Promise<AuditEntry[]> {
    if (targetIds.length === 0) {
      return [];
    }
    const rows = await this.prisma.auditLog.findMany({
      where: { targetType: 'content', targetId: { in: targetIds } },
      orderBy: { createdAt: 'asc' },
    });
    return rows.map((row) => ({
      id: row.id,
      actorId: row.actorId,
      action: row.action,
      targetId: row.targetId ?? '',
      note: row.note,
      createdAt: row.createdAt.toISOString(),
    }));
  }
}

function contentData(content: EditorialContent) {
  return {
    title: content.title,
    body: content.notes,
    type: editorialContentType,
    status: content.status,
    version: content.version,
    week: content.week,
    summary: content.summary,
    babyDevelopment: content.babyDevelopment,
    motherChanges: content.motherChanges,
    reviewedAt: content.reviewedAt ? new Date(content.reviewedAt) : null,
    authorId: nullableUuid(content.authorId),
    approvedById: nullableUuid(content.approvedById),
    publishedAt: content.publishedAt ? new Date(content.publishedAt) : null,
  };
}

function sourceData(contentId: string, source: EditorialSource) {
  return {
    contentId,
    sourceType: source.sourceType,
    reference: source.note,
    title: source.title,
    url: source.url,
    organization: source.organization,
    publishedOn: source.publishedOn ? utcDate(source.publishedOn) : null,
    accessedOn: utcDate(source.accessedOn),
  };
}

function toContent(
  row: {
    id: string;
    title: string;
    body: string;
    version: number;
    summary: string | null;
    babyDevelopment: string | null;
    motherChanges: string | null;
    reviewedAt: Date | null;
    authorId: string | null;
    approvedById: string | null;
    publishedAt: Date | null;
    updatedAt: Date;
    sources: Array<{
      id: string;
      sourceType: string;
      reference: string;
      title: string | null;
      url: string | null;
      organization: string | null;
      publishedOn: Date | null;
      accessedOn: Date | null;
    }>;
  },
  week: number,
  status: EditorialStatus,
): EditorialContent {
  return {
    id: row.id,
    week,
    title: row.title,
    summary: row.summary ?? '',
    babyDevelopment: row.babyDevelopment ?? '',
    motherChanges: row.motherChanges ?? '',
    notes: row.body,
    status,
    version: row.version,
    authorId: row.authorId ?? '',
    approvedById: row.approvedById,
    publishedAt: row.publishedAt?.toISOString() ?? null,
    reviewedAt: row.reviewedAt?.toISOString() ?? null,
    updatedAt: row.updatedAt.toISOString(),
    sources: row.sources.map((source) => ({
      id: source.id,
      title: source.title ?? '',
      organization: source.organization ?? '',
      url: source.url ?? '',
      publishedOn: source.publishedOn ? isoDate(source.publishedOn) : null,
      accessedOn: source.accessedOn ? isoDate(source.accessedOn) : '',
      sourceType: isSourceType(source.sourceType) ? source.sourceType : 'other',
      note: source.reference,
    })),
  };
}

export function nullableUuid(value: string | null | undefined): string | null {
  const trimmed = value?.trim() ?? '';
  return trimmed === '' ? null : trimmed;
}

function isEditorialStatusValue(value: string): value is EditorialStatus {
  return [
    'draft',
    'review_requested',
    'in_review',
    'revision_requested',
    'approved',
    'published',
    'archived',
  ].includes(value);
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
