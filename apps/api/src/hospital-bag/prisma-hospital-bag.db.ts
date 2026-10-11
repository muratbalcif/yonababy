import type { PrismaService } from '../prisma/prisma.service.js';
import { bagRowInScope } from './hospital-bag.assemble.js';
import type { HospitalBagDb } from './hospital-bag.db.js';
import type { BagCategoryRow, BagTemplateRow, BagUserRow } from './hospital-bag.model.js';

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
