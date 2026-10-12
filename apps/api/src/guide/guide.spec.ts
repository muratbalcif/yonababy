import { describe, expect, it } from 'vitest';
import { GUIDE_CATEGORIES, GUIDE_DRAFTS } from './guide.drafts.js';
import { rankForPregnancyDay } from './guide.rank.js';
import { prenatalGuideSlug } from './guide.links.js';
import { wordCount } from './guide.copy.js';
import { seedPregnancyGuide } from './seed-guide.js';
import type { PrismaService } from '../prisma/prisma.service.js';

const banned = [
  'İzlem için 30 dakika zaman ayırınız',
  'Kendini tanıtma',
  'Sağlık Bakanlığı tarafından onaylanmış',
  'NIPT önerilir',
  'NIPT yaptırın',
];

describe('pregnancy guide drafts', () => {
  it('keeps twenty sourced Turkish drafts inside the editorial range', () => {
    expect(GUIDE_CATEGORIES).toHaveLength(6);
    expect(GUIDE_DRAFTS).toHaveLength(20);
    expect(new Set(GUIDE_DRAFTS.map((item) => item.slug)).size).toBe(20);
    const problems: string[] = [];
    for (const article of GUIDE_DRAFTS) {
      const summary = wordCount(article.summaryTr);
      const body = wordCount(article.bodyTr);
      if (summary < 40 || summary > 70 || body < 350 || body > 600) {
        problems.push(`${article.slug} summary=${summary} body=${body}`);
      }
      expect(GUIDE_CATEGORIES.some((category) => category.slug === article.categorySlug)).toBe(true);
      expect(article.sources.length).toBeGreaterThan(0);
      for (const source of article.sources) {
        expect(source.publicationNumber).toBe('1402');
        expect(source.publicationYear).toBe(2026);
        expect(source.sourcePageStart).toBeGreaterThan(0);
        expect(source.sourcePageEnd).toBeGreaterThanOrEqual(source.sourcePageStart);
        expect(source.verifiedAt).toBe('2026-10-12');
      }
      expect(article.bodyTr).toContain('Doktoruna sorabileceğin sorular');
      expect(article.bodyTr).toContain('genel bilgilendirmedir');
      for (const phrase of banned) {
        expect(article.bodyTr.includes(phrase)).toBe(false);
        expect(article.summaryTr.includes(phrase)).toBe(false);
      }
    }
    expect(problems).toEqual([]);
  });

  it('puts the third-trimester visit ahead of wider articles at week 31', () => {
    const day = 31 * 7;
    const ranked = rankForPregnancyDay(day, GUIDE_DRAFTS);
    expect(ranked[0]?.slug).toBe('ucuncu-gebelik-izlemi');
    expect(ranked[0]?.forYourWeek).toBe(true);
    expect(ranked.some((item) => item.slug === 'gebelikte-dikkat-belirtileri' && item.forYourWeek === false)).toBe(true);
    expect(ranked.some((item) => item.slug === 'gebelikte-ilk-izlem')).toBe(false);
  });

  it('does not link NIPT to a ministry article', () => {
    expect(prenatalGuideSlug('NIPT')).toBeNull();
    expect(prenatalGuideSlug('CBC')).toBe('gebelikte-tam-kan-sayimi');
  });

  it('does not seed production and does not rewrite an existing article', async () => {
    const previous = process.env.NODE_ENV;
    process.env.NODE_ENV = 'production';
    await expect(seedPregnancyGuide({ $transaction: () => { throw new Error('opened'); } } as unknown as PrismaService)).resolves.toEqual({ categories: 0, articles: 0 });
    process.env.NODE_ENV = 'test';
    const slugs: string[] = [];
    const prisma = {
      $transaction: async (run: (tx: unknown) => Promise<unknown>) => run({
        blogCategory: {
          findUnique: async () => null,
          create: async () => ({ id: 'cat' }),
          findMany: async () => GUIDE_CATEGORIES.map((item) => ({ id: item.slug, slug: item.slug })),
        },
        blogArticle: {
          findUnique: async ({ where }: { where: { slug: string } }) => (where.slug === 'gebelikte-ilk-izlem' ? { id: 'kept' } : null),
          create: async ({ data }: { data: { slug: string; status: string } }) => {
            slugs.push(data.slug);
            expect(data.status).toBe('draft');
            return { id: data.slug };
          },
        },
      }),
    };
    const first = await seedPregnancyGuide(prisma as unknown as PrismaService);
    expect(first.articles).toBe(19);
    expect(slugs.includes('gebelikte-ilk-izlem')).toBe(false);
    process.env.NODE_ENV = previous;
  });
});
