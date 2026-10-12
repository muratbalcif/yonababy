import { Injectable } from '@nestjs/common';
import { PregnancyService } from '../pregnancy/pregnancy.service.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { guideCitation } from './guide.copy.js';
import { rankForPregnancyDay } from './guide.rank.js';

const PAGE = 20;
const SUGGESTION_NOTICE = 'Bu liste kişiye özel tıbbi tavsiye değildir. Gebelik gününe uyan genel yazılar öne alınır. Diğer dönemlerin yazıları da aranabilir.';

type ArticleRow = {
  id: string;
  slug: string;
  titleTr: string;
  summaryTr: string;
  bodyTr?: string;
  coverImageKey: string | null;
  minPregnancyDay: number | null;
  maxPregnancyDay: number | null;
  readingMinutes: number;
  publishedAt: Date | null;
  updatedAt: Date;
  sortOrder: number;
  category: { slug: string; titleTr: string };
  sources?: SourceRow[];
};

type SourceRow = {
  sourceTitle: string;
  publisher: string;
  sourceUrl: string;
  publicationYear: number;
  publicationNumber: string;
  sourcePageStart: number;
  sourcePageEnd: number;
  verifiedAt: Date;
};

@Injectable()
export class GuideService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly pregnancy: PregnancyService,
  ) {}

  categories() {
    return this.prisma.blogCategory.findMany({
      where: { isActive: true },
      orderBy: { sortOrder: 'asc' },
      select: { slug: true, titleTr: true, titleEn: true, description: true, sortOrder: true },
    });
  }

  async page(userId: string, input: { category?: string; q?: string; saved?: boolean; offset: number }) {
    const query = input.q?.trim();
    if (query && query.length < 2) {
      return { items: [], nextOffset: null };
    }
    const savedIds = await this.savedIds(userId);
    const rows = await this.prisma.blogArticle.findMany({
      where: {
        status: 'published',
        ...(input.category ? { category: { slug: input.category, isActive: true } } : {}),
        ...(query ? { OR: [{ titleTr: { contains: query, mode: 'insensitive' } }, { summaryTr: { contains: query, mode: 'insensitive' } }] } : {}),
        ...(input.saved ? { bookmarks: { some: { userId } } } : {}),
      },
      include: { category: true },
      orderBy: [{ publishedAt: 'desc' }, { sortOrder: 'asc' }],
      skip: input.offset,
      take: PAGE + 1,
    });
    const page = rows.slice(0, PAGE).map((row) => card(row, savedIds));
    return { items: page, nextOffset: rows.length > PAGE ? input.offset + PAGE : null };
  }

  async suggested(userId: string) {
    const profile = await this.pregnancy.read(userId);
    const day = profile?.totalDays ?? null;
    const rows = await this.prisma.blogArticle.findMany({
      where: { status: 'published' },
      include: { category: true },
    });
    const savedIds = await this.savedIds(userId);
    const ranked = rankForPregnancyDay(day, rows);
    return {
      gestationalDay: day,
      week: profile?.week ?? null,
      noticeTr: SUGGESTION_NOTICE,
      items: ranked.flatMap((item) => {
        const row = rows.find((candidate) => candidate.slug === item.slug);
        return row ? [{ ...card(row, savedIds), forYourWeek: item.forYourWeek }] : [];
      }),
    };
  }

  async detail(userId: string, slug: string) {
    const row = await this.prisma.blogArticle.findFirst({
      where: { slug, status: 'published' },
      include: { category: true, sources: { orderBy: { sourcePageStart: 'asc' } } },
    });
    if (!row) {
      return null;
    }
    const savedIds = await this.savedIds(userId);
    return {
      ...card(row, savedIds),
      bodyTr: row.bodyTr,
      updatedAt: row.updatedAt.toISOString(),
      noticeTr: SUGGESTION_NOTICE,
      sources: row.sources.map(sourceView),
    };
  }

  async setSaved(userId: string, slug: string, saved: boolean) {
    const row = await this.prisma.blogArticle.findFirst({ where: { slug, status: 'published' }, select: { id: true } });
    if (!row) {
      return null;
    }
    if (saved) {
      await this.prisma.blogBookmark.upsert({
        where: { userId_articleId: { userId, articleId: row.id } },
        create: { userId, articleId: row.id },
        update: {},
      });
    } else {
      await this.prisma.blogBookmark.deleteMany({ where: { userId, articleId: row.id } });
    }
    return this.detail(userId, slug);
  }

  private async savedIds(userId: string): Promise<Set<string>> {
    const rows = await this.prisma.blogBookmark.findMany({ where: { userId }, select: { articleId: true } });
    return new Set(rows.map((row) => row.articleId));
  }
}

function card(row: ArticleRow, savedIds: Set<string>) {
  const cover = row.coverImageKey?.startsWith('https://') ? row.coverImageKey : null;
  return {
    slug: row.slug,
    titleTr: row.titleTr,
    summaryTr: row.summaryTr,
    categorySlug: row.category.slug,
    categoryTitleTr: row.category.titleTr,
    readingMinutes: row.readingMinutes,
    publishedAt: row.publishedAt?.toISOString() ?? null,
    minPregnancyDay: row.minPregnancyDay,
    maxPregnancyDay: row.maxPregnancyDay,
    coverImageKey: cover,
    saved: savedIds.has(row.id),
  };
}

function sourceView(row: SourceRow) {
  return {
    sourceTitle: row.sourceTitle,
    publisher: row.publisher,
    sourceUrl: row.sourceUrl,
    publicationYear: row.publicationYear,
    publicationNumber: row.publicationNumber,
    sourcePageStart: row.sourcePageStart,
    sourcePageEnd: row.sourcePageEnd,
    verifiedAt: row.verifiedAt.toISOString().slice(0, 10),
    citation: guideCitation(row.sourcePageStart, row.sourcePageEnd),
  };
}
