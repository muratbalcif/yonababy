import { randomUUID } from 'node:crypto';
import { canEditStatus, isEditorialStatus } from '@yonababy/shared';
import type { PrismaService } from '../prisma/prisma.service.js';
import { guideJsonCategories, type GuideJsonArticle } from './guide.json-drafts.js';

export type GuideJsonSeedReport = {
  categoriesAdded: number;
  added: number;
  updated: number;
  skipped: number;
  errors: number;
};

const emptyReport = (): GuideJsonSeedReport => ({ categoriesAdded: 0, added: 0, updated: 0, skipped: 0, errors: 0 });

export async function seedGuideJsonArticles(prisma: PrismaService, articles: GuideJsonArticle[], parseErrors = 0): Promise<GuideJsonSeedReport> {
  if (process.env.NODE_ENV === 'production') {
    return emptyReport();
  }
  return prisma.$transaction(async (tx) => {
    const report = emptyReport();
    report.errors = parseErrors;
    for (const category of guideJsonCategories()) {
      const existing = await tx.blogCategory.findUnique({ where: { slug: category.slug }, select: { id: true } });
      if (!existing) {
        await tx.blogCategory.create({ data: { id: randomUUID(), ...category, isActive: true } });
        report.categoriesAdded += 1;
      }
    }
    const rows = await tx.blogCategory.findMany({ select: { id: true, slug: true } });
    const categoryId = new Map(rows.map((row) => [row.slug, row.id]));
    for (const article of articles) {
      const owner = categoryId.get(article.categorySlug);
      if (!owner) {
        report.errors += 1;
        continue;
      }
      const existing = await tx.blogArticle.findUnique({
        where: { slug: article.slug },
        include: { sources: true },
      });
      if (!existing) {
        await tx.blogArticle.create({
          data: {
            id: randomUUID(),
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
            sources: { create: [sourceData(article)] },
          },
        });
        report.added += 1;
        continue;
      }
      if (existing.status === 'published' || existing.publishedAt || !isEditorialStatus(existing.status) || !canEditStatus(existing.status)) {
        report.skipped += 1;
        continue;
      }
      if (sameDraft(existing, article, owner)) {
        report.skipped += 1;
        continue;
      }
      await tx.blogArticleRevision.create({
        data: {
          id: randomUUID(),
          articleId: existing.id,
          version: existing.version,
          titleTr: existing.titleTr,
          summaryTr: existing.summaryTr,
          bodyTr: existing.bodyTr,
          status: existing.status,
        },
      });
      await tx.blogArticleSource.deleteMany({ where: { articleId: existing.id } });
      await tx.blogArticle.update({
        where: { id: existing.id },
        data: {
          categoryId: owner,
          titleTr: article.titleTr,
          summaryTr: article.summaryTr,
          bodyTr: article.bodyTr,
          minPregnancyDay: article.minPregnancyDay,
          maxPregnancyDay: article.maxPregnancyDay,
          readingMinutes: article.readingMinutes,
          version: existing.version + 1,
          sources: { create: [sourceData(article)] },
        },
      });
      report.updated += 1;
    }
    return report;
  });
}

function sourceData(article: GuideJsonArticle) {
  return {
    id: randomUUID(),
    sourceTitle: article.sourceTitle,
    publisher: article.publisher,
    sourceUrl: article.sourceUrl,
    publicationYear: article.publicationYear,
    publicationNumber: article.publicationNumber,
    sourcePageStart: article.sourcePageStart,
    sourcePageEnd: article.sourcePageEnd,
    verifiedAt: new Date(`${article.verifiedAt}T00:00:00.000Z`),
  };
}

function sameDraft(
  existing: {
    categoryId: string;
    titleTr: string;
    summaryTr: string;
    bodyTr: string;
    minPregnancyDay: number | null;
    maxPregnancyDay: number | null;
    sources: Array<{ sourceUrl: string; publicationYear: number; sourcePageStart: number; sourcePageEnd: number; publicationNumber: string }>;
  },
  article: GuideJsonArticle,
  categoryId: string,
): boolean {
  const source = existing.sources[0];
  return existing.categoryId === categoryId
    && existing.titleTr === article.titleTr
    && existing.summaryTr === article.summaryTr
    && existing.bodyTr === article.bodyTr
    && existing.minPregnancyDay === article.minPregnancyDay
    && existing.maxPregnancyDay === article.maxPregnancyDay
    && existing.sources.length === 1
    && source?.sourceUrl === article.sourceUrl
    && source.publicationYear === article.publicationYear
    && source.publicationNumber === article.publicationNumber
    && source.sourcePageStart === article.sourcePageStart
    && source.sourcePageEnd === article.sourcePageEnd;
}
