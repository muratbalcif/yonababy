import { Injectable } from '@nestjs/common';
import {
  canEditStatus,
  isEditorialStatus,
  isGestationalWeek,
  isHttpUrl,
  isPlainText,
  isSuperAdmin,
  parseIsoDate,
  publicWeekSize,
  type EditorialStatus,
} from '@yonababy/shared';
import { assertStaffPermission } from '../access/assert-staff.js';
import { ApiError } from '../common/api-error.js';
import type { Prisma } from '../generated/prisma/client.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { weekSizeType } from './published-content.js';
import type { SaveWeekSizeDto } from './week-size.dto.js';
import { WEEK_SIZE_REFERENCE, WEEK_SIZE_REFERENCE_NAME, WEEK_SIZE_REFERENCE_URL } from './week-size-reference.js';

type SizeRow = Prisma.ContentGetPayload<{ include: { sources: true } }>;

const steps: Record<string, { from: EditorialStatus[]; to: EditorialStatus; permission: string; action: string; note: string }> = {
  submit: { from: ['draft', 'revision_requested'], to: 'review_requested', permission: 'content.edit', action: 'week_size.submitted', note: 'İncelemeye gönderildi.' },
  review: { from: ['review_requested'], to: 'in_review', permission: 'content.review', action: 'week_size.review_started', note: 'İnceleme başladı.' },
  revision: { from: ['in_review'], to: 'revision_requested', permission: 'content.review', action: 'week_size.revision_requested', note: '' },
  approve: { from: ['in_review'], to: 'approved', permission: 'content.approve', action: 'week_size.approved', note: 'Onaylandı.' },
  publish: { from: ['approved'], to: 'published', permission: 'content.publish', action: 'week_size.published', note: 'Yayımlandı.' },
  archive: {
    from: ['draft', 'review_requested', 'in_review', 'revision_requested', 'approved', 'published'],
    to: 'archived', permission: 'content.archive', action: 'week_size.archived', note: 'Arşivlendi.',
  },
};

/** Haftalık boyut kayıtları. Referans aktarımı yalnız taslak açar; yayın editoryal onay akışından geçer. */
@Injectable()
export class WeekSizeAdminService {
  constructor(private readonly prisma: PrismaService) {}

  async preview(actorId: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.view');
    const existing = await this.prisma.content.findMany({
      where: { type: 'week_size' },
      select: { week: true, status: true, lengthValue: true, weightValue: true },
    });
    const covered = new Set(existing.map((row) => row.week));
    return {
      referenceCount: WEEK_SIZE_REFERENCE.length,
      existingWeeks: covered.size,
      missingWeeks: WEEK_SIZE_REFERENCE.filter((item) => !covered.has(item.week)).map((item) => item.week),
      publishedWeeks: [...new Set(existing.filter((row) => row.status === 'published').map((row) => row.week))],
      requiresSourceVerification: true,
    };
  }

  async syncDrafts(actorId: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    return this.prisma.$transaction(async (tx) => {
      let created = 0;
      for (const item of WEEK_SIZE_REFERENCE) {
        const exists = await tx.content.findFirst({ where: { type: 'week_size', week: item.week }, select: { id: true } });
        if (exists) continue;
        await tx.content.create({
          data: {
            type: 'week_size', status: 'draft', week: item.week,
            title: `${item.week}. hafta ortalama boy ve ağırlık`,
            body: 'Kaynak ve klinik doğrulama bekliyor. Bu taslak otomatik yayımlanmaz.',
            comparisonName: null,
            lengthValue: item.lengthCm, lengthUnit: 'cm',
            lengthMeasurementType: item.measurementType,
            weightValue: item.weightGrams, weightUnit: 'g',
          },
        });
        created++;
      }
      await tx.auditLog.create({
        data: {
          actorId, action: 'week_size.reference_drafts_imported', targetType: 'week_size',
          note: `${created} doğrulama bekleyen hafta taslağı oluşturuldu. Yayın yapılmadı.`,
        },
      });
      return { created, skipped: WEEK_SIZE_REFERENCE.length - created, published: 0, requiresSourceVerification: true };
    });
  }

  async read(actorId: string, weekValue: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.view');
    const week = parseWeek(weekValue);
    const rows = await this.rows(this.prisma, week);
    const events = await this.prisma.auditLog.findMany({
      where: { targetType: 'content', targetId: { in: rows.map((row) => row.id) } },
      orderBy: { createdAt: 'asc' },
    });
    const current = rows[0] ?? null;
    const published = rows.find((row) => row.status === 'published') ?? null;
    return {
      week,
      current: current && view(current),
      published: published && view(published),
      events: events.map((event) => ({ id: event.id, note: event.note, createdAt: event.createdAt.toISOString() })),
      referenceSource: WEEK_SIZE_REFERENCE.some((item) => item.week === week)
        ? { name: WEEK_SIZE_REFERENCE_NAME, url: WEEK_SIZE_REFERENCE_URL }
        : null,
    };
  }

  async save(actorId: string, weekValue: string, dto: SaveWeekSizeDto) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    const week = parseWeek(weekValue);
    const sourceName = dto.sourceName.trim();
    const sourceUrl = dto.sourceUrl.trim();
    if (![dto.comparisonName, sourceName].every(isPlainText)) {
      throw new ApiError(400, 'validation_error', 'Metin düz yazı olmalı. HTML kabul edilmez.');
    }
    if (sourceUrl && !isHttpUrl(sourceUrl)) {
      throw new ApiError(400, 'validation_error', 'Kaynak adresi http veya https olmalı.');
    }
    if (dto.accessedOn && !parseIsoDate(dto.accessedOn)) {
      throw new ApiError(400, 'validation_error', 'Erişim tarihi geçersiz.');
    }
    const weightValue = dto.weightValue ?? null;
    const fields = {
      comparisonName: dto.comparisonName.trim() || null,
      lengthValue: dto.lengthValue ?? null,
      lengthUnit: 'cm',
      lengthMeasurementType: dto.lengthMeasurementType,
      weightValue,
      weightUnit: weightValue === null ? null : 'g',
    };
    const sources = sourceName || sourceUrl
      ? [{
          sourceType: 'academic', reference: '', title: sourceName, organization: sourceName, url: sourceUrl,
          accessedOn: dto.accessedOn ? new Date(`${dto.accessedOn}T00:00:00.000Z`) : null,
        }]
      : [];
    return this.prisma.$transaction(async (tx) => {
      const rows = await this.rows(tx, week);
      const current = rows[0];
      const editable = current && isEditorialStatus(current.status) && canEditStatus(current.status);
      if (current && !editable && current.status !== 'published') {
        throw new ApiError(409, 'invalid_transition', 'İncelemedeki ölçü yerinde değişmez.');
      }
      let id: string;
      if (editable) {
        id = current.id;
        await this.claim(tx, current, { ...fields, authorId: current.authorId ?? actorId });
        await tx.contentSource.deleteMany({ where: { contentId: id } });
        await tx.contentSource.createMany({ data: sources.map((source) => ({ ...source, contentId: id })) });
      } else {
        const created = await tx.content.create({
          data: {
            type: weekSizeType, status: 'draft', week, version: (current?.version ?? 0) + 1,
            title: `${week}. hafta ortalama boy ve ağırlık`, body: '', authorId: actorId, ...fields,
            imageKey: current?.imageKey ?? null,
            sources: { create: sources },
          },
        });
        id = created.id;
      }
      await audit(tx, actorId, id, 'week_size.draft_saved', 'Boy ve ağırlık taslağı kaydedildi. Yayındaki ölçü değişmedi.');
      return { id, status: editable ? current.status : 'draft' };
    });
  }

  async move(actorId: string, weekValue: string, action: string, noteValue = '') {
    const step = Object.hasOwn(steps, action) ? steps[action] : undefined;
    if (!step) {
      throw new ApiError(404, 'not_found', 'İşlem bulunamadı.');
    }
    const access = await assertStaffPermission(this.prisma, actorId, step.permission);
    const week = parseWeek(weekValue);
    const note = step.note || noteValue.trim();
    if (!note || !isPlainText(note)) {
      throw new ApiError(400, 'validation_error', 'Açıklama düz metin olmalı.');
    }
    return this.prisma.$transaction(async (tx) => {
      const rows = await this.rows(tx, week);
      const current = rows[0];
      if (!current || !(step.from as string[]).includes(current.status)) {
        throw new ApiError(409, 'invalid_transition', 'Bu durum değişikliği yapılamaz.');
      }
      if (['submit', 'approve', 'publish'].includes(action)) {
        const gaps = sizeGaps(current);
        if (gaps.length > 0) {
          throw new ApiError(400, 'validation_error', gaps.join(' '));
        }
      }
      const superAdmin = isSuperAdmin(access.roleKeys);
      if (!superAdmin && action === 'approve' && actorId === current.authorId) {
        throw new ApiError(403, 'forbidden', 'İçeriği yazan kişi onaylayamaz.');
      }
      if (!superAdmin && action === 'publish' && (!current.approvedById || actorId === current.approvedById)) {
        throw new ApiError(403, 'forbidden', 'Onaylayan kişi yayımlayamaz.');
      }
      const now = new Date();
      await this.claim(tx, current, {
        status: step.to,
        ...(action === 'review' ? { reviewedAt: now } : {}),
        ...(action === 'approve' ? { approvedById: actorId } : {}),
        ...(action === 'publish' ? { publishedAt: now } : {}),
      });
      if (action === 'publish') {
        await tx.content.updateMany({
          where: { type: weekSizeType, week, status: 'published', id: { not: current.id } },
          data: { status: 'archived' },
        });
      }
      await audit(tx, actorId, current.id, step.action, note);
      return { id: current.id, status: step.to };
    });
  }

  private rows(tx: Prisma.TransactionClient, week: number): Promise<SizeRow[]> {
    return tx.content.findMany({
      where: { type: weekSizeType, week, status: { not: 'archived' } },
      include: { sources: true },
      orderBy: { version: 'desc' },
    });
  }

  /** Okunduktan sonra başka biri kaydı değiştirdiyse üzerine yazmaz. */
  private async claim(tx: Prisma.TransactionClient, row: SizeRow, data: Prisma.ContentUncheckedUpdateManyInput) {
    const { count } = await tx.content.updateMany({
      where: { id: row.id, status: row.status, updatedAt: row.updatedAt },
      data,
    });
    if (count !== 1) {
      throw new ApiError(409, 'invalid_transition', 'Kayıt bu sırada değişti. Sayfayı yenile.');
    }
  }
}

function parseWeek(value: string): number {
  if (!isGestationalWeek(Number(value)) || String(Number(value)) !== value) {
    throw new ApiError(400, 'validation_error', 'Hafta 0 ile 41 arasında olmalı.');
  }
  return Number(value);
}

function view(row: SizeRow) {
  const source = row.sources[0];
  const length = row.lengthValue === null ? null : Number(row.lengthValue);
  const weight = row.weightValue === null ? null : Number(row.weightValue);
  return {
    status: row.status,
    version: row.version,
    comparisonName: row.comparisonName ?? '',
    lengthValue: length !== null && row.lengthUnit === 'mm' ? length / 10 : length,
    lengthMeasurementType: row.lengthMeasurementType,
    weightValue: weight !== null && row.weightUnit === 'kg' ? weight * 1000 : weight,
    sourceName: source?.title ?? '',
    sourceUrl: source?.url ?? '',
    accessedOn: source?.accessedOn?.toISOString().slice(0, 10) ?? null,
  };
}

/** Mobil yanıtın aradığı her alan burada da aranır; yayımlanan ölçü `size: null` olarak kalmaz. */
function sizeGaps(row: SizeRow): string[] {
  const size = view(row);
  const gaps: string[] = [];
  if (!size.comparisonName) gaps.push('Benzetme gerekli.');
  if (size.lengthValue === null) gaps.push('Boy gerekli.');
  if (!size.sourceName || !size.sourceUrl) gaps.push('Kaynak adı ve adresi gerekli.');
  if (!size.accessedOn) gaps.push('Kaynağı kontrol ettiğin tarih gerekli.');
  if (gaps.length === 0 && !publicWeekSize({
    ...size, week: row.week ?? -1, status: 'published', lengthUnit: 'cm',
    weightUnit: size.weightValue === null ? null : 'g', imageKey: null, reviewedAt: new Date().toISOString(),
  }, row.week ?? -1)) {
    gaps.push('Ölçü alanları geçersiz.');
  }
  return gaps;
}

function audit(tx: Prisma.TransactionClient, actorId: string, targetId: string, action: string, note: string) {
  return tx.auditLog.create({ data: { actorId, action, targetType: 'content', targetId, note } });
}
