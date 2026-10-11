import { randomUUID } from 'node:crypto';
import type { PrismaService } from '../prisma/prisma.service.js';
import { hospitalBagCategories, hospitalBagItems } from './hospital-bag.catalog.js';
import { hospitalBagGuides, hospitalBagPacks, packItemCodes } from './hospital-bag.library.js';

export async function seedHospitalBag(prisma: PrismaService): Promise<{ categories: number; items: number; lists: number; guides: number }> {
  if (process.env.NODE_ENV === 'production') {
    return { categories: 0, items: 0, lists: 0, guides: 0 };
  }
  return prisma.$transaction(async (tx) => {
    for (const category of hospitalBagCategories) {
      await tx.hospitalBagCategory.upsert({
        where: { code: category.code },
        create: category,
        update: {},
      });
    }
    const categories = await tx.hospitalBagCategory.findMany({ select: { id: true, code: true } });
    const categoryId = new Map(categories.map((row) => [row.code, row.id]));
    for (const item of hospitalBagItems) {
      const owner = categoryId.get(item.categoryCode);
      if (!owner) {
        throw new Error(`hospital_bag_category_missing:${item.categoryCode}`);
      }
      await tx.hospitalBagItem.upsert({
        where: { code: item.code },
        create: {
          categoryId: owner,
          code: item.code,
          nameTr: item.nameTr,
          nameEn: item.nameEn,
          descriptionTr: item.descriptionTr,
          descriptionEn: item.descriptionEn,
          quantity: item.quantity,
          unit: item.unit,
          priority: item.priority,
          sortOrder: item.sortOrder,
        },
        update: {},
      });
    }
    const items = await tx.hospitalBagItem.findMany({ select: { id: true, code: true } });
    const itemId = new Map(items.map((row) => [row.code, row.id]));
    for (const pack of hospitalBagPacks) {
      const saved = await tx.hospitalBagTemplate.upsert({
        where: { code: pack.code },
        create: {
          id: randomUUID(),
          code: pack.code,
          titleTr: pack.titleTr,
          titleEn: pack.titleEn,
          descriptionTr: pack.descriptionTr,
          descriptionEn: pack.descriptionEn,
          sortOrder: pack.sortOrder,
        },
        update: {},
      });
      const codes = packItemCodes(pack.categories);
      for (const [index, code] of codes.entries()) {
        const owner = itemId.get(code);
        if (!owner) throw new Error(`hospital_bag_item_missing:${code}`);
        await tx.hospitalBagTemplateItem.upsert({
          where: { templateId_itemId: { templateId: saved.id, itemId: owner } },
          create: { id: randomUUID(), templateId: saved.id, itemId: owner, sortOrder: (index + 1) * 10 },
          update: {},
        });
      }
    }
    for (const guide of hospitalBagGuides) {
      await tx.hospitalBagGuide.upsert({
        where: { code: guide.code },
        create: { id: randomUUID(), ...guide },
        update: {},
      });
    }
    return {
      categories: hospitalBagCategories.length,
      items: hospitalBagItems.length,
      lists: hospitalBagPacks.length,
      guides: hospitalBagGuides.length,
    };
  });
}
