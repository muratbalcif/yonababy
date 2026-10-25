import { Injectable } from '@nestjs/common';
import { assertStaffPermission } from '../access/assert-staff.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { WEEK_SIZE_REFERENCE } from './week-size-reference.js';

/** Non-destructive draft import. No published record is modified or created. */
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
}
