import { randomUUID } from 'node:crypto';
import { ApiError } from '../common/api-error.js';
import type { PrismaService } from '../prisma/prisma.service.js';
import { GUIDE_VERIFIED_ON } from './guide.copy.js';
import { guideJsonCategories, parseGuideJsonArticles, type GuideJsonArticle } from './guide.json-drafts.js';

export type GuideImportPreview = {
  total: number;
  newArticles: number;
  existingArticles: number;
  newCategories: number;
  errors: string[];
};

function parse(raw: string): GuideJsonArticle[] {
  if (raw.length > 2_000_000) throw new ApiError(413, 'file_too_large', 'JSON dosyası çok büyük (en fazla 2 MB).');
  let parsed: ReturnType<typeof parseGuideJsonArticles>;
  try {
    parsed = parseGuideJsonArticles(raw, GUIDE_VERIFIED_ON);
  } catch {
    throw new ApiError(400, 'invalid_json', 'JSON dosyası okunamadı veya yapısı geçersiz.');
  }
  if (parsed.errors.length) throw new ApiError(400, 'invalid_articles', `JSON doğrulama hatası: ${parsed.errors.slice(0, 8).join('; ')}`);
  if (parsed.articles.length === 0) throw new ApiError(400, 'empty_articles', 'JSON dosyasında geçerli makale yok.');
  const slugs = parsed.articles.map((article) => article.slug);
  if (new Set(slugs).size !== slugs.length) throw new ApiError(400, 'duplicate_slug', 'Dosyada tekrar eden makale kısa adı var.');
  return parsed.articles;
}

export async function previewGuideJsonImport(prisma: PrismaService, raw: string): Promise<GuideImportPreview> {
  const articles = parse(raw);
  const existing = await prisma.blogArticle.findMany({
    where: { slug: { in: articles.map((article) => article.slug) } },
    select: { slug: true },
  });
  const categories = await prisma.blogCategory.findMany({
    where: { slug: { in: guideJsonCategories().map((category) => category.slug) } },
    select: { slug: true },
  });
  return {
    total: articles.length,
    newArticles: articles.length - existing.length,
    existingArticles: existing.length,
    newCategories: guideJsonCategories().length - categories.length,
    errors: [],
  };
}

/** Only inserts missing drafts. Never edits an existing article or published content. */
export async function importGuideJsonDrafts(prisma: PrismaService, raw: string) {
  const articles = parse(raw);
  return prisma.$transaction(async (tx) => {
    let categoriesAdded = 0;
    let added = 0;
    let skipped = 0;
    for (const category of guideJsonCategories()) {
      const result = await tx.blogCategory.findUnique({ where: { slug: category.slug }, select: { id: true } });
      if (result) continue;
      await tx.blogCategory.create({ data: { id: randomUUID(), ...category, isActive: true } });
      categoriesAdded++;
    }
    const categoryIds = new Map((await tx.blogCategory.findMany({
      select: { id: true, slug: true },
    })).map((category) => [category.slug, category.id]));
    for (const article of articles) {
      const existing = await tx.blogArticle.findUnique({ where: { slug: article.slug }, select: { id: true } });
      if (existing) { skipped++; continue; }
      const categoryId = categoryIds.get(article.categorySlug);
      if (!categoryId) throw new ApiError(400, 'missing_category', 'Makale kategorisi bulunamadı.');
      await tx.blogArticle.create({
        data: {
          id: randomUUID(), slug: article.slug, categoryId,
          titleTr: article.titleTr, summaryTr: article.summaryTr, bodyTr: article.bodyTr,
          minPregnancyDay: article.minPregnancyDay, maxPregnancyDay: article.maxPregnancyDay,
          readingMinutes: article.readingMinutes, sortOrder: article.sortOrder,
          status: 'draft', version: 1,
          sources: { create: [{
            id: randomUUID(), sourceTitle: article.sourceTitle, publisher: article.publisher,
            sourceUrl: article.sourceUrl, publicationYear: article.publicationYear,
            publicationNumber: article.publicationNumber,
            sourcePageStart: article.sourcePageStart, sourcePageEnd: article.sourcePageEnd,
            verifiedAt: new Date(`${article.verifiedAt}T00:00:00.000Z`),
          }] },
        },
      });
      added++;
    }
    return { total: articles.length, categoriesAdded, added, skipped };
  });
}
