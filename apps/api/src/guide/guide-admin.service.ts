import { Injectable } from '@nestjs/common';
import { SPIRIT_TRANSITIONS, canEditStatus, isEditorialStatus, isHttpUrl, isPlainText, isSuperAdmin, spiritActorBlock, type EditorialStatus } from '@yonababy/shared';
import { assertStaffPermission } from '../access/assert-staff.js';
import { ApiError } from '../common/api-error.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { guideCitation } from './guide.copy.js';
import { importGuideJsonDrafts, previewGuideJsonImport } from './import-guide-json.js';
import type { SaveGuideArticleDto, SaveGuideCategoryDto, SaveGuideSourceDto } from './dto/guide.dto.js';

const slugPattern = /^[a-z0-9-]{2,80}$/;

@Injectable()
export class GuideAdminService {
  constructor(private readonly prisma: PrismaService) {}

  async previewJsonImport(actorId: string, content: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    return previewGuideJsonImport(this.prisma, content);
  }

  async importJson(actorId: string, content: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    return importGuideJsonDrafts(this.prisma, content);
  }

  async catalog(actorId: string, status?: string, q?: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.view');
    const query = q?.trim();
    const articles = await this.prisma.blogArticle.findMany({
      where: {
        ...(status ? { status } : {}),
        ...(query ? { OR: [{ titleTr: { contains: query, mode: 'insensitive' } }, { slug: { contains: query, mode: 'insensitive' } }] } : {}),
      },
      include: { category: true, sources: true },
      orderBy: [{ sortOrder: 'asc' }, { titleTr: 'asc' }],
    });
    const categories = await this.prisma.blogCategory.findMany({ orderBy: { sortOrder: 'asc' } });
    return {
      categories,
      articles: articles.map((row) => ({
        id: row.id,
        slug: row.slug,
        categoryId: row.categoryId,
        categoryTitleTr: row.category.titleTr,
        titleTr: row.titleTr,
        summaryTr: row.summaryTr,
        bodyTr: row.bodyTr,
        coverImageKey: row.coverImageKey,
        minPregnancyDay: row.minPregnancyDay,
        maxPregnancyDay: row.maxPregnancyDay,
        readingMinutes: row.readingMinutes,
        status: row.status,
        version: row.version,
        publishedAt: row.publishedAt?.toISOString() ?? null,
        reviewedAt: row.reviewedAt?.toISOString() ?? null,
        sortOrder: row.sortOrder,
        sources: row.sources.map(sourceView),
      })),
    };
  }

  async saveCategory(actorId: string, dto: SaveGuideCategoryDto, id?: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    const slug = dto.slug.trim();
    if (!slugPattern.test(slug)) {
      throw new ApiError(400, 'validation_error', 'Kategori kısaltması küçük harf, rakam ve kısa çizgiden oluşur.');
    }
    const data = {
      slug,
      titleTr: dto.titleTr.trim(),
      titleEn: dto.titleEn.trim(),
      description: dto.description?.trim() || null,
      sortOrder: dto.sortOrder,
      isActive: dto.isActive ?? true,
    };
    if (!data.titleTr || !data.titleEn) {
      throw new ApiError(400, 'validation_error', 'Kategori başlığı eksik.');
    }
    const row = id
      ? await this.prisma.blogCategory.update({ where: { id }, data })
      : await this.prisma.blogCategory.create({ data });
    return { id: row.id };
  }

  async saveArticle(actorId: string, dto: SaveGuideArticleDto, id?: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    const slug = dto.slug.trim();
    if (!slugPattern.test(slug)) {
      throw new ApiError(400, 'validation_error', 'Yazı kısaltması küçük harf, rakam ve kısa çizgiden oluşur.');
    }
    const titleTr = dto.titleTr.trim();
    const summaryTr = dto.summaryTr.trim();
    const bodyTr = dto.bodyTr.trim();
    if (!titleTr || !summaryTr || !bodyTr || !isPlainText(titleTr) || !isPlainText(summaryTr) || !isPlainText(bodyTr)) {
      throw new ApiError(400, 'validation_error', 'Başlık, özet ve metin düz yazı olmalıdır.');
    }
    if (dto.coverImageKey && !isHttpUrl(dto.coverImageKey) && dto.coverImageKey.includes('/')) {
      throw new ApiError(400, 'validation_error', 'Kapak adresi https olmalıdır.');
    }
    const sources = dto.sources.map(checkSource);
    const current = id ? await this.prisma.blogArticle.findUnique({ where: { id } }) : null;
    if (id && !current) {
      throw new ApiError(404, 'not_found', 'Yazı bulunamadı.');
    }
    if (current && isEditorialStatus(current.status) && !canEditStatus(current.status)) {
      throw new ApiError(409, 'locked', 'İnceleme veya yayındaki metin doğrudan değişmez.');
    }
    const readingMinutes = Math.max(1, Math.round(bodyTr.split(/\s+/).filter(Boolean).length / 180));
    return this.prisma.$transaction(async (tx) => {
      if (current) {
        await tx.blogArticleRevision.create({
          data: {
            articleId: current.id,
            version: current.version,
            titleTr: current.titleTr,
            summaryTr: current.summaryTr,
            bodyTr: current.bodyTr,
            status: current.status,
          },
        });
        await tx.blogArticleSource.deleteMany({ where: { articleId: current.id } });
        const row = await tx.blogArticle.update({
          where: { id: current.id },
          data: {
            slug,
            categoryId: dto.categoryId,
            titleTr,
            summaryTr,
            bodyTr,
            coverImageKey: dto.coverImageKey?.trim() || null,
            minPregnancyDay: dto.minPregnancyDay ?? null,
            maxPregnancyDay: dto.maxPregnancyDay ?? null,
            readingMinutes,
            sortOrder: dto.sortOrder,
            version: current.version + 1,
            authorId: current.authorId ?? actorId,
            sources: { create: sources },
          },
        });
        return { id: row.id, version: row.version };
      }
      const row = await tx.blogArticle.create({
        data: {
          slug,
          categoryId: dto.categoryId,
          titleTr,
          summaryTr,
          bodyTr,
          coverImageKey: dto.coverImageKey?.trim() || null,
          minPregnancyDay: dto.minPregnancyDay ?? null,
          maxPregnancyDay: dto.maxPregnancyDay ?? null,
          readingMinutes,
          status: 'draft',
          sortOrder: dto.sortOrder,
          authorId: actorId,
          sources: { create: sources },
        },
      });
      return { id: row.id, version: row.version };
    });
  }

  async transition(actorId: string, id: string, action: string) {
    const rule = SPIRIT_TRANSITIONS[action];
    if (!rule) {
      throw new ApiError(400, 'validation_error', 'Bu yayın adımı yok.');
    }
    const access = await assertStaffPermission(this.prisma, actorId, rule.permission);
    const current = await this.prisma.blogArticle.findUnique({ where: { id }, include: { sources: true } });
    if (!current || !isEditorialStatus(current.status) || !rule.from.includes(current.status as EditorialStatus)) {
      throw new ApiError(409, 'invalid_transition', 'Yazı bu adıma geçemez.');
    }
    const block = spiritActorBlock(action, actorId, current.authorId, current.reviewedById, isSuperAdmin(access.roleKeys));
    if (block) {
      throw new ApiError(403, 'forbidden', block);
    }
    if ((action === 'approve' || action === 'publish') && current.sources.length < 1) {
      throw new ApiError(400, 'validation_error', 'Kaynaksız yazı onaylanamaz.');
    }
    const now = new Date();
    const row = await this.prisma.blogArticle.update({
      where: { id },
      data: {
        status: rule.to,
        reviewedAt: action === 'approve' ? now : current.reviewedAt,
        reviewedById: action === 'approve' ? actorId : current.reviewedById,
        publishedAt: action === 'publish' ? current.publishedAt ?? now : current.publishedAt,
      },
    });
    return { id: row.id, status: row.status };
  }
}

function checkSource(dto: SaveGuideSourceDto) {
  if (!isHttpUrl(dto.sourceUrl) || dto.sourcePageStart < 1 || dto.sourcePageEnd < dto.sourcePageStart) {
    throw new ApiError(400, 'validation_error', 'Kaynak adresi ve sayfa aralığı geçersiz.');
  }
  if (!dto.sourceTitle.trim() || !dto.publisher.trim() || !dto.publicationNumber.trim()) {
    throw new ApiError(400, 'validation_error', 'Kaynak künyesi eksik.');
  }
  return {
    sourceTitle: dto.sourceTitle.trim(),
    publisher: dto.publisher.trim(),
    sourceUrl: dto.sourceUrl.trim(),
    publicationYear: dto.publicationYear,
    publicationNumber: dto.publicationNumber.trim(),
    sourcePageStart: dto.sourcePageStart,
    sourcePageEnd: dto.sourcePageEnd,
    verifiedAt: new Date(`${dto.verifiedAt}T00:00:00.000Z`),
  };
}

function sourceView(row: {
  id: string;
  sourceTitle: string;
  publisher: string;
  sourceUrl: string;
  publicationYear: number;
  publicationNumber: string;
  sourcePageStart: number;
  sourcePageEnd: number;
  verifiedAt: Date;
}) {
  return {
    id: row.id,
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
