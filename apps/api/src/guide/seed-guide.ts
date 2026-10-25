import { randomUUID } from 'node:crypto';
import type { PrismaService } from '../prisma/prisma.service.js';
import { GUIDE_CATEGORIES, GUIDE_DRAFTS } from './guide.drafts.js';

export async function seedPregnancyGuide(prisma: PrismaService): Promise<{ categories: number; articles: number }> {
  if (process.env.NODE_ENV === 'production') {
    return { categories: 0, articles: 0 };
  }
  return prisma.$transaction(async (tx) => {
    let categories = 0;
    let articles = 0;
    for (const category of GUIDE_CATEGORIES) {
      const existing = await tx.blogCategory.findUnique({ where: { slug: category.slug }, select: { id: true } });
      if (!existing) {
        await tx.blogCategory.create({ data: { id: randomUUID(), ...category, isActive: true } });
        categories += 1;
      }
    }
    const rows = await tx.blogCategory.findMany({ select: { id: true, slug: true } });
    const categoryId = new Map(rows.map((row) => [row.slug, row.id]));
    for (const article of GUIDE_DRAFTS) {
      const owner = categoryId.get(article.categorySlug);
      if (!owner) {
        throw new Error(`guide_category_missing:${article.categorySlug}`);
      }
      const existing = await tx.blogArticle.findUnique({ where: { slug: article.slug }, select: { id: true } });
      if (existing) {
        continue;
      }
      const id = randomUUID();
      await tx.blogArticle.create({
        data: {
          id,
          slug: article.slug,
          categoryId: owner,
          titleTr: article.titleTr,
          summaryTr: article.summaryTr,
          bodyTr: article.bodyTr,
          minPregnancyDay: article.minPregnancyDay,
          maxPregnancyDay: article.maxPregnancyDay,
          readingMinutes: article.readingMinutes,
          status: 'draft',
          version: 1,
          sortOrder: article.sortOrder,
          sources: {
            create: article.sources.map((item) => ({
              id: randomUUID(),
              sourceTitle: item.sourceTitle,
              publisher: item.publisher,
              sourceUrl: item.sourceUrl,
              publicationYear: item.publicationYear,
              publicationNumber: item.publicationNumber,
              sourcePageStart: item.sourcePageStart,
              sourcePageEnd: item.sourcePageEnd,
              verifiedAt: new Date(`${item.verifiedAt}T00:00:00.000Z`),
            })),
          },
        },
      });
      articles += 1;
    }
    return { categories, articles };
  });
}
