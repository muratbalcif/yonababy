import type { PrismaService } from '../prisma/prisma.service.js';
import { hospitalBagCategories, hospitalBagItems } from './hospital-bag.catalog.js';

export async function seedHospitalBag(prisma: PrismaService): Promise<{ categories: number; items: number }> {
  if (process.env.NODE_ENV === 'production') {
    return { categories: 0, items: 0 };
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
    return { categories: hospitalBagCategories.length, items: hospitalBagItems.length };
  });
}
