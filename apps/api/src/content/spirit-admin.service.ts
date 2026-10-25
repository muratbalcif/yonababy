import { randomUUID } from 'node:crypto';
import { Injectable } from '@nestjs/common';
import {
  SPIRIT_TRANSITIONS,
  SPIRIT_TYPES,
  isEditorialStatus,
  isPlainText,
  isSuperAdmin,
  parseIsoDate,
  spiritActorBlock,
  spiritContentGaps,
  type SpiritDraft,
} from '@yonababy/shared';
import { assertStaffPermission } from '../access/assert-staff.js';
import { ApiError } from '../common/api-error.js';
import { PrismaService } from '../prisma/prisma.service.js';
import type { SaveSpiritDto, SaveSpiritThemeDto } from './dto/spirit.dto.js';
import { spiritInclude } from './spirit-row.js';

const viewLimit = 30;

@Injectable()
export class SpiritAdminService {
  constructor(private readonly prisma: PrismaService) {}

  async list(actorId: string, type?: string, status?: string) {
    await this.require(actorId, 'content.view');
    const rows = await this.prisma.content.findMany({
      where: {
        type: { in: type ? [type] : [...SPIRIT_TYPES] },
        ...(status ? { status } : {}),
      },
      include: spiritInclude,
      orderBy: [{ updatedAt: 'desc' }, { id: 'asc' }],
      take: 200,
    });
    return { items: rows.map((row) => this.summary(row)) };
  }

  async read(actorId: string, id: string) {
    await this.require(actorId, 'content.view');
    const row = await this.row(id);
    const lineageId = row.spiritMeta?.lineageId ?? row.id;
    const [versions, events] = await Promise.all([
      this.prisma.spiritMeta.findMany({
        where: { lineageId },
        include: { content: true },
        orderBy: { content: { version: 'desc' } },
      }),
      this.prisma.auditLog.findMany({
        where: { targetType: 'content', targetId: id },
        orderBy: { createdAt: 'desc' },
        take: viewLimit,
      }),
    ]);
    return {
      ...this.summary(row),
      sources: row.sources,
      versions: versions.map((version) => ({
        id: version.contentId,
        status: version.content.status,
        version: version.content.version,
      })),
      events: events.map((event) => ({
        action: event.action,
        note: event.note,
        createdAt: event.createdAt.toISOString(),
      })),
    };
  }

  async create(actorId: string, dto: SaveSpiritDto) {
    await this.require(actorId, 'content.edit');
    this.assertEditable(dto);
    await this.themeExists(dto.themeId);
    await this.verseExists(dto);
    const id = randomUUID();
    const row = await this.prisma.content.create({
      data: {
        id,
        ...this.contentData(dto, actorId),
        status: 'draft',
        version: 1,
        sources: { create: this.sources(dto) },
        spiritMeta: { create: { ...this.metaData(dto), lineageId: id } },
      },
      include: spiritInclude,
    });
    await this.audit(actorId, id, 'spirit.draft_created', 'Taslak oluşturuldu.');
    return this.summary(row);
  }

  async update(actorId: string, id: string, dto: SaveSpiritDto) {
    await this.require(actorId, 'content.edit');
    this.assertEditable(dto);
    await this.themeExists(dto.themeId);
    await this.verseExists(dto);
    const current = await this.row(id);
    if (current.status === 'published') {
      return this.fork(actorId, current, dto);
    }
    if (current.status !== 'draft' && current.status !== 'revision_requested') {
      throw new ApiError(409, 'content_locked', 'İncelemedeki içerik yerinde değişmez.');
    }
    await this.prisma.contentSource.deleteMany({ where: { contentId: id } });
    const row = await this.prisma.content.update({
      where: { id },
      data: {
        ...this.contentData(dto, current.authorId ?? actorId),
        sources: { create: this.sources(dto) },
        spiritMeta: { update: this.metaData(dto) },
      },
      include: spiritInclude,
    });
    await this.audit(actorId, id, 'spirit.draft_saved', 'Taslak güncellendi. Yayımlanmış sürüm değişmedi.');
    return this.summary(row);
  }

  async transition(actorId: string, id: string, action: string, note: string) {
    const step = SPIRIT_TRANSITIONS[action];
    if (!step || !isPlainText(note)) {
      throw new ApiError(400, 'validation_error', 'Durum değişikliği geçersiz.');
    }
    const snapshot = await this.require(actorId, step.permission);
    if (action === 'revise' && !note.trim()) {
      throw new ApiError(400, 'validation_error', 'Geri gönderme notu gerekli.');
    }
    const current = await this.row(id);
    if (!isEditorialStatus(current.status) || !step.from.includes(current.status)) {
      throw new ApiError(409, 'invalid_transition', 'Bu durum değişikliği yapılamaz.');
    }
    const block = spiritActorBlock(
      action,
      actorId,
      current.authorId,
      current.approvedById,
      isSuperAdmin(snapshot.roleKeys),
    );
    if (block) {
      throw new ApiError(403, 'forbidden', block);
    }
    if (action === 'submit' || action === 'approve' || action === 'publish') {
      const gaps = spiritContentGaps(this.draft(current));
      if (gaps.length > 0) {
        throw new ApiError(400, 'validation_error', gaps.join(' '));
      }
    }
    const now = new Date();
    const row = await this.prisma.content.update({
      where: { id },
      data: {
        status: step.to,
        reviewedAt: action === 'review' ? now : current.reviewedAt,
        approvedById: action === 'approve' ? actorId : current.approvedById,
        publishedAt: action === 'publish' ? now : current.publishedAt,
      },
      include: spiritInclude,
    });
    await this.audit(actorId, id, `spirit.${action}`, note.trim() || step.to);
    return this.summary(row);
  }

  async themes(actorId: string) {
    await this.require(actorId, 'content.view');
    return { items: await this.prisma.spiritTheme.findMany({ orderBy: { label: 'asc' } }) };
  }

  async saveTheme(actorId: string, dto: SaveSpiritThemeDto) {
    await this.require(actorId, 'content.edit');
    if (!/^[a-z0-9-]{2,40}$/.test(dto.slug) || !isPlainText(dto.label) || !dto.label.trim()) {
      throw new ApiError(400, 'validation_error', 'Kategori kısa adı ve etiketi geçersiz.');
    }
    const row = await this.prisma.spiritTheme.upsert({
      where: { slug: dto.slug },
      create: { slug: dto.slug, label: dto.label.trim(), kind: dto.kind, active: dto.active ?? true },
      update: { label: dto.label.trim(), kind: dto.kind, active: dto.active ?? true },
    });
    await this.audit(actorId, row.id, 'spirit.theme_saved', dto.slug);
    return row;
  }

  private async fork(actorId: string, current: Awaited<ReturnType<SpiritAdminService['row']>>, dto: SaveSpiritDto) {
    const id = randomUUID();
    const lineageId = current.spiritMeta?.lineageId ?? current.id;
    const row = await this.prisma.content.create({
      data: {
        id,
        ...this.contentData(dto, actorId),
        status: 'draft',
        version: current.version + 1,
        sources: { create: this.sources(dto) },
        spiritMeta: { create: { ...this.metaData(dto), lineageId } },
      },
      include: spiritInclude,
    });
    await this.audit(actorId, id, 'spirit.draft_created', 'Yayımlanmış metin duruyor. Yeni taslak açıldı.');
    return this.summary(row);
  }

  private contentData(dto: SaveSpiritDto, authorId: string) {
    return {
      type: dto.type,
      title: dto.title.trim(),
      body: dto.body.trim(),
      summary: dto.summary?.trim() || null,
      authorId,
    };
  }

  private metaData(dto: SaveSpiritDto) {
    return {
      arabicText: dto.arabicText?.trim() || null,
      transliteration: dto.transliteration?.trim() || null,
      mealSource: dto.mealSource?.trim() || null,
      surahName: dto.surahName?.trim() || null,
      surahNumber: dto.surahNumber ?? null,
      ayahNumber: dto.ayahNumber ?? null,
      weekStart: dto.weekStart ?? null,
      weekEnd: dto.weekEnd ?? null,
      purpose: dto.purpose ?? null,
      priority: dto.priority ?? 0,
      ...(dto.publishDate !== undefined ? { publishDate: dto.publishDate ? utcDay(dto.publishDate) : null } : {}),
      themeId: dto.themeId ?? null,
      quranVerseId: dto.type === 'ayet' ? dto.quranVerseId ?? null : null,
    };
  }

  private sources(dto: SaveSpiritDto) {
    return (dto.sources ?? []).filter((source) => source.title.trim() || source.reference.trim()).map((source) => ({
      id: randomUUID(),
      title: source.title.trim() || null,
      url: source.url?.trim() || null,
      organization: source.organization?.trim() || null,
      reference: source.reference.trim() || source.title.trim(),
      sourceType: source.sourceType,
    }));
  }

  private draft(row: Awaited<ReturnType<SpiritAdminService['row']>>): SpiritDraft {
    const verse = row.spiritMeta?.quranVerse;
    return {
      type: row.type,
      title: row.title,
      body: row.body,
      summary: row.summary ?? '',
      arabicText: row.spiritMeta?.arabicText || verse?.arabicText || '',
      mealSource: row.spiritMeta?.mealSource || verse?.translationName || '',
      surahName: row.spiritMeta?.surahName || verse?.chapterName || '',
      surahNumber: row.spiritMeta?.surahNumber ?? verse?.chapterNumber ?? null,
      ayahNumber: row.spiritMeta?.ayahNumber ?? verse?.verseNumber ?? null,
      sources: row.sources.map((source) => ({
        title: source.title ?? '',
        reference: source.reference,
        url: source.url ?? '',
      })),
    };
  }

  private summary(row: Awaited<ReturnType<SpiritAdminService['row']>>) {
    return {
      id: row.id,
      type: row.type,
      status: row.status,
      version: row.version,
      title: row.title,
      summary: row.summary,
      body: row.body,
      authorId: row.authorId,
      approvedById: row.approvedById,
      publishedAt: row.publishedAt?.toISOString() ?? null,
      updatedAt: row.updatedAt.toISOString(),
      arabicText: row.spiritMeta?.arabicText ?? '',
      transliteration: row.spiritMeta?.transliteration ?? '',
      mealSource: row.spiritMeta?.mealSource ?? '',
      surahName: row.spiritMeta?.surahName ?? '',
      surahNumber: row.spiritMeta?.surahNumber ?? null,
      ayahNumber: row.spiritMeta?.ayahNumber ?? null,
      weekStart: row.spiritMeta?.weekStart ?? null,
      weekEnd: row.spiritMeta?.weekEnd ?? null,
      purpose: row.spiritMeta?.purpose ?? '',
      priority: row.spiritMeta?.priority ?? 0,
      publishDate: isoDay(row.spiritMeta?.publishDate),
      themeId: row.spiritMeta?.themeId ?? null,
      theme: row.spiritMeta?.theme?.label ?? '',
      quranVerseId: row.spiritMeta?.quranVerseId ?? null,
      quranVerse: row.spiritMeta?.quranVerse
        ? {
            verseKey: row.spiritMeta.quranVerse.verseKey,
            chapterName: row.spiritMeta.quranVerse.chapterName,
            arabicText: row.spiritMeta.quranVerse.arabicText,
            translationText: row.spiritMeta.quranVerse.translationText,
          }
        : null,
      createdAt: row.spiritMeta?.createdAt.toISOString() ?? null,
    };
  }

  private async row(id: string) {
    const row = await this.prisma.content.findUnique({ where: { id }, include: spiritInclude });
    if (!row || !SPIRIT_TYPES.includes(row.type as (typeof SPIRIT_TYPES)[number])) {
      throw new ApiError(404, 'content_not_found', 'İçerik yok.');
    }
    return row;
  }

  private assertEditable(dto: SaveSpiritDto): void {
    if (!isPlainText(dto.title) || !isPlainText(dto.body) || !dto.title.trim() || !dto.body.trim()) {
      throw new ApiError(400, 'validation_error', 'Başlık ve metin düz yazı olmalı.');
    }
    if ((dto.weekStart === undefined) !== (dto.weekEnd === undefined) || (dto.weekStart !== undefined && dto.weekStart > dto.weekEnd!)) {
      throw new ApiError(400, 'validation_error', 'Hafta aralığı birlikte ve küçükten büyüğe yazılmalı.');
    }
    if (dto.publishDate && !parseIsoDate(dto.publishDate)) {
      throw new ApiError(400, 'validation_error', 'Yayın günü YYYY-AA-GG olmalı.');
    }
  }

  private async verseExists(dto: SaveSpiritDto): Promise<void> {
    if (!dto.quranVerseId) {
      return;
    }
    if (dto.type !== 'ayet') {
      throw new ApiError(400, 'validation_error', 'Kur’an ayeti yalnız ayet türüne bağlanır.');
    }
    const verse = await this.prisma.quranVerse.findUnique({ where: { id: dto.quranVerseId }, select: { id: true } });
    if (!verse) {
      throw new ApiError(400, 'validation_error', 'Ayet kaydı yok. Önce Kur’an eşitlemesi gerekir.');
    }
  }

  private async themeExists(themeId: string | undefined): Promise<void> {
    if (!themeId) {
      return;
    }
    const theme = await this.prisma.spiritTheme.findUnique({ where: { id: themeId } });
    if (!theme || !theme.active) {
      throw new ApiError(400, 'validation_error', 'Kategori yok veya kapalı.');
    }
  }

  private require(actorId: string, permission: string) {
    return assertStaffPermission(this.prisma, actorId, permission);
  }

  private audit(actorId: string, targetId: string, action: string, note: string) {
    return this.prisma.auditLog.create({ data: { actorId, action, targetType: 'content', targetId, note } });
  }
}

function utcDay(iso: string): Date {
  return new Date(`${iso}T00:00:00.000Z`);
}

function isoDay(value: Date | null | undefined): string | null {
  if (!value) {
    return null;
  }
  return value.toISOString().slice(0, 10);
}
