import { Injectable } from '@nestjs/common';
import {
  publicSpiritItem,
  SPIRIT_TYPES,
  type SpiritItemView,
} from '@yonababy/shared';
import { ApiError } from '../common/api-error.js';
import { PregnancyService } from '../pregnancy/pregnancy.service.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { DailyService } from './daily.service.js';
import { spiritInclude, toSpiritCatalogRow } from './spirit-row.js';

const uuidPattern = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

@Injectable()
export class ContentService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly pregnancy: PregnancyService,
    private readonly daily: DailyService,
  ) {}

  async list(
    userId: string,
    type?: string,
    theme?: string,
    offset = 0,
  ): Promise<{ items: SpiritItemView[]; daily: SpiritItemView | null; nextOffset: number | null }> {
    if (!(await this.spiritOpen(userId))) {
      return { items: [], daily: null, nextOffset: null };
    }
    const take = 20;
    const rows = await this.prisma.content.findMany({
      where: {
        status: 'published',
        type: { in: type ? [type] : [...SPIRIT_TYPES] },
        ...(theme ? { spiritMeta: { theme: { slug: theme, active: true } } } : {}),
      },
      include: spiritInclude,
      orderBy: [{ publishedAt: 'desc' }, { id: 'asc' }],
      skip: offset,
      take: take + 1,
    });
    const page = rows.slice(0, take).flatMap((row) => {
      const item = publicSpiritItem(toSpiritCatalogRow(row));
      return item ? [item] : [];
    });
    return {
      items: page,
      daily: await this.dailySpirit(userId),
      nextOffset: rows.length > take ? offset + take : null,
    };
  }

  async read(userId: string, id: string): Promise<SpiritItemView> {
    const item = await this.visible(userId, id);
    await this.remember(userId, id);
    return item;
  }

  async themes(): Promise<{ items: Array<{ slug: string; label: string; kind: string }> }> {
    const rows = await this.prisma.spiritTheme.findMany({ where: { active: true }, orderBy: { label: 'asc' } });
    return { items: rows.map((row) => ({ slug: row.slug, label: row.label, kind: row.kind })) };
  }

  async favorites(userId: string): Promise<{ items: SpiritItemView[] }> {
    if (!(await this.spiritOpen(userId))) {
      return { items: [] };
    }
    const rows = await this.prisma.favorite.findMany({
      where: { userId },
      include: { content: { include: spiritInclude } },
      orderBy: { id: 'asc' },
    });
    return {
      items: rows.flatMap((row) => {
        const item = publicSpiritItem(toSpiritCatalogRow(row.content));
        return item ? [item] : [];
      }),
    };
  }

  async addFavorite(userId: string, id: string): Promise<{ saved: true }> {
    await this.visible(userId, id);
    await this.prisma.favorite.upsert({
      where: { userId_contentId: { userId, contentId: id } },
      create: { userId, contentId: id },
      update: {},
    });
    return { saved: true };
  }

  async removeFavorite(userId: string, id: string): Promise<{ saved: false }> {
    if (!uuidPattern.test(id)) {
      throw new ApiError(404, 'content_not_found', 'İçerik yok.');
    }
    await this.prisma.favorite.deleteMany({ where: { userId, contentId: id } });
    return { saved: false };
  }

  async history(userId: string): Promise<{ items: SpiritItemView[] }> {
    if (!(await this.spiritOpen(userId))) {
      return { items: [] };
    }
    const rows = await this.prisma.contentView.findMany({
      where: { userId },
      include: { content: { include: spiritInclude } },
      orderBy: { seenAt: 'desc' },
      take: 30,
    });
    return {
      items: rows.flatMap((row) => {
        const item = publicSpiritItem(toSpiritCatalogRow(row.content));
        return item ? [item] : [];
      }),
    };
  }

  private async spiritOpen(userId: string): Promise<boolean> {
    const preferences = await this.pregnancy.readPreferences(userId);
    return preferences.spirit;
  }

  private async visible(userId: string, id: string): Promise<SpiritItemView> {
    if (!uuidPattern.test(id) || !(await this.spiritOpen(userId))) {
      throw new ApiError(404, 'content_not_found', 'İçerik yok.');
    }
    const row = await this.prisma.content.findUnique({ where: { id }, include: spiritInclude });
    const item = row ? publicSpiritItem(toSpiritCatalogRow(row)) : null;
    if (!item) {
      throw new ApiError(404, 'content_not_found', 'İçerik yok.');
    }
    return item;
  }

  private async dailySpirit(userId: string): Promise<SpiritItemView | null> {
    const page = await this.daily.today(userId);
    if (!page.item) {
      return null;
    }
    const assignment = await this.prisma.dailyAssignment.findFirst({
      where: { userId, purpose: 'home', slotId: page.item.id },
      include: { slot: { include: { content: { include: spiritInclude } } } },
    });
    return assignment ? publicSpiritItem(toSpiritCatalogRow(assignment.slot.content)) : null;
  }

  private async remember(userId: string, contentId: string): Promise<void> {
    await this.prisma.contentView.upsert({
      where: { userId_contentId: { userId, contentId } },
      create: { userId, contentId },
      update: { seenAt: new Date() },
    });
    const stale = await this.prisma.contentView.findMany({
      where: { userId },
      orderBy: { seenAt: 'desc' },
      skip: 30,
      select: { contentId: true },
    });
    if (stale.length > 0) {
      await this.prisma.contentView.deleteMany({
        where: { userId, contentId: { in: stale.map((row) => row.contentId) } },
      });
    }
  }
}
