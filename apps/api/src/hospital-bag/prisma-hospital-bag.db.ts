import type { PrismaService } from '../prisma/prisma.service.js';
import { planPackApply } from './hospital-bag.apply.js';
import { bagRowInScope } from './hospital-bag.assemble.js';
import type { HospitalBagDb } from './hospital-bag.db.js';
import type { BagCategoryRow, BagGuideRow, BagPackRow, BagTemplateRow, BagUserRow } from './hospital-bag.model.js';

export class PrismaHospitalBagDb implements HospitalBagDb {
  constructor(private readonly prisma: PrismaService) {}

  async categories(): Promise<BagCategoryRow[]> {
    const rows = await this.prisma.hospitalBagCategory.findMany({ orderBy: [{ sortOrder: 'asc' }, { code: 'asc' }] });
    return rows.map(stripCategory);
  }

  async templates(): Promise<BagTemplateRow[]> {
    const rows = await this.prisma.hospitalBagItem.findMany({ orderBy: [{ sortOrder: 'asc' }, { code: 'asc' }] });
    return rows.map(stripTemplate);
  }

  async packs(): Promise<BagPackRow[]> {
    const rows = await this.prisma.hospitalBagTemplate.findMany({
      orderBy: [{ sortOrder: 'asc' }, { code: 'asc' }],
      include: { items: { orderBy: { sortOrder: 'asc' } } },
    });
    return rows.map((row) => ({
      id: row.id,
      code: row.code,
      titleTr: row.titleTr,
      titleEn: row.titleEn,
      descriptionTr: row.descriptionTr,
      descriptionEn: row.descriptionEn,
      sortOrder: row.sortOrder,
      isActive: row.isActive,
      items: row.items.map((item) => ({ itemId: item.itemId, sortOrder: item.sortOrder })),
    }));
  }

  async guides(): Promise<BagGuideRow[]> {
    const rows = await this.prisma.hospitalBagGuide.findMany({ orderBy: [{ sortOrder: 'asc' }, { code: 'asc' }] });
    return rows.map((row) => ({
      id: row.id,
      code: row.code,
      titleTr: row.titleTr,
      titleEn: row.titleEn,
      bodyTr: row.bodyTr,
      bodyEn: row.bodyEn,
      sortOrder: row.sortOrder,
      isActive: row.isActive,
    }));
  }

  async rows(userId: string): Promise<BagUserRow[]> {
    const rows = await this.prisma.userHospitalBagItem.findMany({ where: { userId }, orderBy: { createdAt: 'asc' } });
    return rows.map(stripUser);
  }

  async pregnancyId(userId: string): Promise<string | null> {
    const active = await this.prisma.pregnancy.findFirst({ where: { userId, status: 'active' }, select: { id: true } });
    if (active) return active.id;
    const born = await this.prisma.pregnancy.findFirst({
      where: { userId, status: 'born' },
      orderBy: [{ closedAt: 'desc' }, { id: 'desc' }],
      select: { id: true },
    });
    return born?.id ?? null;
  }

  async save(row: BagUserRow): Promise<BagUserRow> {
    const data = {
      userId: row.userId,
      pregnancyId: row.pregnancyId,
      templateItemId: row.templateItemId,
      categoryId: row.categoryId,
      customName: row.customName,
      customQuantity: row.customQuantity,
      status: row.status,
      note: row.note,
      removed: row.removed,
      createdAt: new Date(row.createdAt),
      updatedAt: new Date(row.updatedAt),
    };
    const saved = await this.prisma.userHospitalBagItem.upsert({
      where: { id: row.id },
      create: { id: row.id, ...data },
      update: data,
    });
    return stripUser(saved);
  }

  async commitPack(userId: string, pregnancyId: string | null, selected: BagTemplateRow[], now: string) {
    return this.prisma.$transaction(async (tx) => {
      const stored = await tx.userHospitalBagItem.findMany({ where: { userId }, orderBy: { createdAt: 'asc' } });
      const plan = planPackApply({ userId, pregnancyId, rows: stored.map(stripUser), selected, now });
      for (const row of plan.saves) {
        const data = userData(row);
        await tx.userHospitalBagItem.upsert({
          where: { id: row.id },
          create: { id: row.id, ...data },
          update: data,
        });
      }
      return { added: plan.added, alreadyPresent: plan.alreadyPresent };
    });
  }

  async remove(userId: string, id: string): Promise<boolean> {
    const result = await this.prisma.userHospitalBagItem.deleteMany({ where: { id, userId, templateItemId: null } });
    return result.count === 1;
  }

  async reset(userId: string, pregnancyId: string | null, now: string): Promise<void> {
    const rows = await this.rows(userId);
    const stamp = new Date(now);
    for (const row of rows) {
      if (!bagRowInScope(row, pregnancyId, rows)) continue;
      if (row.templateItemId == null) {
        await this.prisma.userHospitalBagItem.deleteMany({ where: { id: row.id, userId } });
        continue;
      }
      await this.prisma.userHospitalBagItem.update({
        where: { id: row.id },
        data: {
          pregnancyId: row.pregnancyId ?? pregnancyId,
          status: 'NOT_STARTED',
          note: null,
          customQuantity: null,
          removed: false,
          updatedAt: stamp,
        },
      });
    }
  }
}

function stripCategory(row: {
  id: string;
  code: string;
  nameTr: string;
  nameEn: string;
  descriptionTr: string | null;
  descriptionEn: string | null;
  icon: string | null;
  sortOrder: number;
  isActive: boolean;
}): BagCategoryRow {
  return row;
}

function stripTemplate(row: {
  id: string;
  categoryId: string;
  code: string;
  nameTr: string;
  nameEn: string;
  descriptionTr: string | null;
  descriptionEn: string | null;
  quantity: number;
  unit: string | null;
  priority: string;
  sortOrder: number;
  isActive: boolean;
}): BagTemplateRow {
  return row;
}

function userData(row: BagUserRow) {
  return {
    userId: row.userId,
    pregnancyId: row.pregnancyId,
    templateItemId: row.templateItemId,
    categoryId: row.categoryId,
    customName: row.customName,
    customQuantity: row.customQuantity,
    status: row.status,
    note: row.note,
    removed: row.removed,
    createdAt: new Date(row.createdAt),
    updatedAt: new Date(row.updatedAt),
  };
}

function stripUser(row: {
  id: string;
  userId: string;
  pregnancyId: string | null;
  templateItemId: string | null;
  categoryId: string;
  customName: string | null;
  customQuantity: number | null;
  status: string;
  note: string | null;
  removed: boolean;
  createdAt: Date;
  updatedAt: Date;
}): BagUserRow {
  return {
    ...row,
    createdAt: row.createdAt.toISOString(),
    updatedAt: row.updatedAt.toISOString(),
  };
}
