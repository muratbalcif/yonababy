import { randomUUID } from 'node:crypto';
import type { PrismaService } from '../prisma/prisma.service.js';
import { hospitalBagCategories, hospitalBagItems } from './hospital-bag.catalog.js';
import { hospitalBagGuides, hospitalBagPacks, packItemCodes } from './hospital-bag.library.js';

export type HospitalBagSyncResult = {
  added: { categories: number; items: number; lists: number; guides: number; listItems: number };
  total: { categories: number; items: number; lists: number; guides: number };
};

/**
 * Production-safe, additive catalog import.
 *
 * Never updates an existing admin-managed row or existing list membership.
 * Never touches userHospitalBagItem or pregnancy data.
 * Run inside one transaction so a missing catalog dependency rolls everything back.
 */
export async function syncHospitalBagCatalog(prisma: PrismaService): Promise<HospitalBagSyncResult> {
  return prisma.$transaction(async (tx) => {
    const added = { categories: 0, items: 0, lists: 0, guides: 0, listItems: 0 };

    const currentCategories = new Set((await tx.hospitalBagCategory.findMany({ select: { code: true } })).map((row) => row.code));
    for (const category of hospitalBagCategories) {
      await tx.hospitalBagCategory.upsert({
        where: { code: category.code },
        create: category,
        update: {},
      });
      if (!currentCategories.has(category.code)) added.categories++;
    }
    const categoryIds = new Map((await tx.hospitalBagCategory.findMany({
      select: { id: true, code: true },
    })).map((row) => [row.code, row.id]));

    const currentItems = new Set((await tx.hospitalBagItem.findMany({ select: { code: true } })).map((row) => row.code));
    for (const item of hospitalBagItems) {
      const categoryId = categoryIds.get(item.categoryCode);
      if (!categoryId) throw new Error(`hospital_bag_category_missing:${item.categoryCode}`);
      await tx.hospitalBagItem.upsert({
        where: { code: item.code },
        create: {
          categoryId, code: item.code, nameTr: item.nameTr, nameEn: item.nameEn,
          descriptionTr: item.descriptionTr, descriptionEn: item.descriptionEn,
          quantity: item.quantity, unit: item.unit, priority: item.priority, sortOrder: item.sortOrder,
        },
        update: {},
      });
      if (!currentItems.has(item.code)) added.items++;
    }
    const itemIds = new Map((await tx.hospitalBagItem.findMany({
      select: { id: true, code: true },
    })).map((row) => [row.code, row.id]));

    const currentLists = new Set((await tx.hospitalBagTemplate.findMany({ select: { code: true } })).map((row) => row.code));
    for (const pack of hospitalBagPacks) {
      const list = await tx.hospitalBagTemplate.upsert({
        where: { code: pack.code },
        create: {
          id: randomUUID(), code: pack.code, titleTr: pack.titleTr, titleEn: pack.titleEn,
          descriptionTr: pack.descriptionTr, descriptionEn: pack.descriptionEn, sortOrder: pack.sortOrder,
        },
        update: {},
      });
      // An existing list may have been curated or intentionally emptied in admin.
      // Do not recreate deleted links or change ordering in such lists.
      if (currentLists.has(pack.code)) continue;
      added.lists++;
      const codes = packItemCodes(pack.categories);
      for (const [index, code] of codes.entries()) {
        const itemId = itemIds.get(code);
        if (!itemId) throw new Error(`hospital_bag_item_missing:${code}`);
        await tx.hospitalBagTemplateItem.upsert({
          where: { templateId_itemId: { templateId: list.id, itemId } },
          create: { id: randomUUID(), templateId: list.id, itemId, sortOrder: (index + 1) * 10 },
          update: {},
        });
        added.listItems++;
      }
    }

    const currentGuides = new Set((await tx.hospitalBagGuide.findMany({ select: { code: true } })).map((row) => row.code));
    for (const guide of hospitalBagGuides) {
      await tx.hospitalBagGuide.upsert({
        where: { code: guide.code },
        create: { id: randomUUID(), ...guide },
        update: {},
      });
      if (!currentGuides.has(guide.code)) added.guides++;
    }

    const [categories, items, lists, guides] = await Promise.all([
      tx.hospitalBagCategory.count(),
      tx.hospitalBagItem.count(),
      tx.hospitalBagTemplate.count(),
      tx.hospitalBagGuide.count(),
    ]);
    return { added, total: { categories, items, lists, guides } };
  });
}
