import { Injectable } from '@nestjs/common';
import { adsSettingsProblem, defaultAdsSettings, sanitizeAdsSettings, type AdsSettings } from '@yonababy/shared';
import { assertStaffPermission } from '../access/assert-staff.js';
import { ApiError } from '../common/api-error.js';
import { PrismaService } from '../prisma/prisma.service.js';

const configId = 'default';

@Injectable()
export class AdsSettingsService {
  constructor(private readonly prisma: PrismaService) {}

  async current(): Promise<AdsSettings> {
    const row = await this.prisma.adPlacementConfig.findUnique({ where: { id: configId } });
    if (!row) {
      return { ...defaultAdsSettings };
    }
    return sanitizeAdsSettings(row);
  }

  async update(actorId: string, input: unknown): Promise<AdsSettings> {
    await assertStaffPermission(this.prisma, actorId, 'content.publish');
    const problem = adsSettingsProblem(input);
    if (problem) {
      throw new ApiError(400, 'validation_error', problem);
    }
    const next = sanitizeAdsSettings(input);
    await this.prisma.adPlacementConfig.upsert({
      where: { id: configId },
      create: { id: configId, ...next },
      update: next,
    });
    await this.prisma.auditLog.create({
      data: {
        actorId,
        action: 'ads.settings_updated',
        targetType: 'ad_placement_config',
        targetId: configId,
        note: 'Reklam yerleşimi güncellendi.',
      },
    });
    return next;
  }
}
