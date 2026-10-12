import { Injectable } from '@nestjs/common';
import { PRENATAL_CATALOG } from './prenatal.catalog.js';
import { isPrenatalKind, isPrenatalRecommendation } from '@yonababy/shared';
import { assertStaffPermission } from '../access/assert-staff.js';
import { ApiError } from '../common/api-error.js';
import { PrismaService } from '../prisma/prisma.service.js';
import type { SavePrenatalDefinitionDto } from './dto/prenatal.dto.js';

@Injectable()
export class PrenatalAdminService {
  constructor(private readonly prisma: PrismaService) {}

  async syncCatalog(actorId: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    return this.prisma.$transaction(async (tx) => {
      let added = 0;
      for (const item of PRENATAL_CATALOG) {
        const existing = await tx.prenatalTestDefinition.findUnique({ where: { code: item.code }, select: { id: true } });
        if (existing) continue;
        await tx.prenatalTestDefinition.create({ data: item });
        added++;
      }
      return { added, existing: PRENATAL_CATALOG.length - added, total: await tx.prenatalTestDefinition.count() };
    });
  }

  async catalog(actorId: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.view');
    const items = await this.prisma.prenatalTestDefinition.findMany({ orderBy: [{ sortOrder: 'asc' }, { code: 'asc' }] });
    return { items };
  }

  async save(actorId: string, dto: SavePrenatalDefinitionDto, id?: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    if (!isPrenatalKind(dto.testKind) || !isPrenatalRecommendation(dto.recommendationType)) {
      throw new ApiError(400, 'validation_error', 'Tür veya öneri geçersiz.');
    }
    if (dto.startDay != null && dto.endDay != null && dto.startDay > dto.endDay) {
      throw new ApiError(400, 'validation_error', 'Gün aralığı geçersiz.');
    }
    const data = {
      code: dto.code.trim(),
      titleTr: dto.titleTr.trim(),
      titleEn: dto.titleEn.trim(),
      descriptionTr: dto.descriptionTr?.trim() || null,
      descriptionEn: dto.descriptionEn?.trim() || null,
      startDay: dto.startDay ?? null,
      endDay: dto.endDay ?? null,
      category: dto.category.trim(),
      testKind: dto.testKind,
      recommendationType: dto.recommendationType,
      screeningGroup: dto.screeningGroup?.trim() || null,
      sourceName: dto.sourceName.trim(),
      sourceUrl: dto.sourceUrl.trim(),
      guidelineVersion: dto.guidelineVersion.trim(),
      sortOrder: dto.sortOrder,
      isActive: dto.isActive ?? true,
    };
    try {
      const saved = id
        ? await this.prisma.prenatalTestDefinition.update({ where: { id }, data })
        : await this.prisma.prenatalTestDefinition.create({ data });
      return saved;
    } catch (error) {
      if (isCode(error, 'P2002')) throw new ApiError(409, 'conflict', 'Bu kod kullanılıyor.');
      if (isCode(error, 'P2025')) throw new ApiError(404, 'prenatal_not_found', 'Tanım bulunamadı.');
      throw error;
    }
  }
}

function isCode(error: unknown, code: string): boolean {
  return typeof error === 'object' && error != null && 'code' in error && error.code === code;
}
