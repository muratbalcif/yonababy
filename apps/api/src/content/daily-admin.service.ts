import { Injectable } from '@nestjs/common';
import {
  dailyCategoryNeedsSource,
  dailySlotsConflict,
  isPlainText,
  type DailyCandidate,
} from '@yonababy/shared';
import { ApiError } from '../common/api-error.js';
import { PrismaService } from '../prisma/prisma.service.js';
import type { SaveDailyDto } from './dto/daily.dto.js';
import { toDailyCandidate } from './daily-row.js';
import { utcDate } from './daily.service.js';

const dailyInclude = { content: { include: { sources: true } } } as const;

@Injectable()
export class DailyAdminService {
  constructor(private readonly prisma: PrismaService) {}

  async list(actorId: string, publishDate?: string, category?: string, status?: string) {
    await this.require(actorId, 'content.view');
    if (publishDate && !/^\d{4}-\d{2}-\d{2}$/.test(publishDate)) {
      throw new ApiError(400, 'validation_error', 'Tarih YYYY-AA-GG olmalı.');
    }
    const rows = await this.prisma.dailyContent.findMany({
      where: {
        ...(publishDate ? { publishDate: utcDate(publishDate) } : {}),
        ...(category ? { category } : {}),
        OR: [
          { content: { type: 'daily', ...(status ? { status } : {}) } },
          { category: 'spirit', content: { type: { in: ['ayet', 'hadis', 'dua', 'editorial', 'zikir'] }, ...(status ? { status } : {}) } },
        ],
      },
      include: dailyInclude,
      orderBy: [{ publishDate: 'desc' }, { priority: 'desc' }],
    });
    return { items: rows.map((row) => ({ ...toDailyCandidate(row), contentId: row.contentId })) };
  }

  async create(actorId: string, dto: SaveDailyDto) {
    await this.require(actorId, 'content.edit');
    if (dto.linkedContentId) {
      return this.linkSpirit(actorId, dto);
    }
    this.assertFields(dto);
    const content = await this.prisma.content.create({
      data: {
        type: 'daily',
        status: 'draft',
        title: dto.title!.trim(),
        body: dto.body!.trim(),
        summary: dto.summary?.trim() || null,
        imageKey: this.imageKey(dto.imageKey),
        authorId: actorId,
        sources: { create: this.sources(dto) },
      },
    });
    const slot = await this.prisma.dailyContent.create({
      data: this.slotData(content.id, dto),
      include: dailyInclude,
    });
    await this.audit(actorId, content.id, 'daily_draft', dto.category);
    return toDailyCandidate(slot);
  }

  async update(actorId: string, id: string, dto: SaveDailyDto) {
    await this.require(actorId, 'content.edit');
    this.assertFields(dto);
    const current = await this.slot(id);
    if (current.content.type !== 'daily') {
      throw new ApiError(409, 'content_locked', 'Manevi kayıt bu ekrandan değişmez. Günlük bağ ayrı satırdır.');
    }
    if (current.content.status !== 'draft' && current.content.status !== 'revision_requested') {
      throw new ApiError(409, 'content_locked', 'Yayımlanmış günlük içerik yerinde değişmez.');
    }
    await this.prisma.contentSource.deleteMany({ where: { contentId: current.contentId } });
    await this.prisma.content.update({
      where: { id: current.contentId },
      data: {
        title: dto.title!.trim(),
        body: dto.body!.trim(),
        summary: dto.summary?.trim() || null,
        imageKey: this.imageKey(dto.imageKey),
        sources: { create: this.sources(dto) },
      },
    });
    const slot = await this.prisma.dailyContent.update({
      where: { id },
      data: this.slotData(current.contentId, dto),
      include: dailyInclude,
    });
    return toDailyCandidate(slot);
  }

  async publish(actorId: string, id: string) {
    await this.require(actorId, 'content.publish');
    const current = await this.slot(id);
    if (current.content.type !== 'daily') {
      return toDailyCandidate(current);
    }
    if (current.content.authorId === actorId) {
      throw new ApiError(403, 'forbidden', 'Yazan kişi aynı içeriği yayımlayamaz.');
    }
    const candidate = toDailyCandidate(current);
    if (dailyCategoryNeedsSource(candidate.category) && candidate.sourceCount < 1) {
      throw new ApiError(400, 'validation_error', 'Bu kategori yayımlanmadan önce kaynak ister.');
    }
    await this.assertNoConflict(candidate);
    await this.prisma.content.update({
      where: { id: current.contentId },
      data: { status: 'published', publishedAt: new Date() },
    });
    await this.audit(actorId, current.contentId, 'daily_publish', candidate.category);
    return toDailyCandidate({ ...current, content: { ...current.content, status: 'published' } });
  }

  async archive(actorId: string, id: string) {
    await this.require(actorId, 'content.archive');
    const current = await this.slot(id);
    if (current.content.type !== 'daily') {
      const assigned = await this.prisma.dailyAssignment.count({ where: { slotId: current.id } });
      if (assigned > 0) {
        throw new ApiError(409, 'content_locked', 'Atanmış günlük bağ silinmez. Manevi kayıt durur.');
      }
      await this.prisma.dailyContent.delete({ where: { id: current.id } });
      return toDailyCandidate(current);
    }
    await this.prisma.content.update({ where: { id: current.contentId }, data: { status: 'archived' } });
    await this.audit(actorId, current.contentId, 'daily_archive', current.category);
    return toDailyCandidate({ ...current, content: { ...current.content, status: 'archived' } });
  }

  private async linkSpirit(actorId: string, dto: SaveDailyDto) {
    if (dto.category !== 'spirit' || !dto.linkedContentId) {
      throw new ApiError(400, 'validation_error', 'Bağlantı yalnız manevi günlük kategorisinde kullanılır.');
    }
    const content = await this.prisma.content.findUnique({ where: { id: dto.linkedContentId }, include: { sources: true } });
    if (!content || content.status !== 'published' || !['ayet', 'hadis', 'dua', 'editorial', 'zikir'].includes(content.type)) {
      throw new ApiError(404, 'content_not_found', 'Yayımlanmış manevi içerik yok.');
    }
    const slot = await this.prisma.dailyContent.create({
      data: this.slotData(content.id, { ...dto, title: content.title, body: content.body }),
      include: dailyInclude,
    });
    await this.audit(actorId, content.id, 'daily_spirit_link', 'Günlük atama yayımlanmış manevi kaydı kullanır.');
    return toDailyCandidate(slot);
  }

  private async assertNoConflict(candidate: DailyCandidate): Promise<void> {
    const rows = await this.prisma.dailyContent.findMany({
      where: {
        id: { not: candidate.id },
        category: candidate.category,
        publishDate: utcDate(candidate.publishDate),
        content: { type: 'daily', status: 'published' },
      },
      include: dailyInclude,
    });
    const conflict = rows.map((row) => toDailyCandidate(row)).find((row) => dailySlotsConflict(candidate, row));
    if (conflict) {
      throw new ApiError(409, 'daily_conflict', 'Aynı gün ve kategoride çakışan yayımlanmış içerik var.');
    }
  }

  private async slot(id: string) {
    const row = await this.prisma.dailyContent.findUnique({ where: { id }, include: dailyInclude });
    if (!row || (row.content.type !== 'daily' && row.category !== 'spirit')) {
      throw new ApiError(404, 'content_not_found', 'İçerik yok.');
    }
    return row;
  }

  private assertFields(dto: SaveDailyDto): void {
    if (!dto.title || !dto.body || !isPlainText(dto.title) || !isPlainText(dto.body) || !dto.title.trim() || !dto.body.trim()) {
      throw new ApiError(400, 'validation_error', 'Başlık ve metin düz yazı olmalı.');
    }
    if ((dto.weekStart === undefined) !== (dto.weekEnd === undefined) || (dto.weekStart !== undefined && dto.weekStart > dto.weekEnd!)) {
      throw new ApiError(400, 'validation_error', 'Hafta aralığı birlikte ve küçükten büyüğe yazılmalı.');
    }
    if ((dto.dayStart === undefined) !== (dto.dayEnd === undefined) || (dto.dayStart !== undefined && dto.dayStart > dto.dayEnd!)) {
      throw new ApiError(400, 'validation_error', 'Gün aralığı birlikte ve küçükten büyüğe yazılmalı.');
    }
  }

  private imageKey(value: string | undefined): string | null {
    const key = value?.trim() || null;
    if (key?.includes('://')) {
      throw new ApiError(400, 'validation_error', 'Görsel anahtarı adres olamaz.');
    }
    return key;
  }

  private sources(dto: SaveDailyDto) {
    return (dto.sources ?? []).filter((source) => source.title.trim() || source.reference.trim()).map((source) => ({
      title: source.title.trim() || null,
      url: source.url?.trim() || null,
      organization: source.organization?.trim() || null,
      reference: source.reference.trim() || source.title.trim(),
      sourceType: source.sourceType,
    }));
  }

  private slotData(contentId: string, dto: SaveDailyDto) {
    return {
      contentId,
      publishDate: utcDate(dto.publishDate),
      category: dto.category,
      weekStart: dto.weekStart ?? null,
      weekEnd: dto.weekEnd ?? null,
      dayStart: dto.dayStart ?? null,
      dayEnd: dto.dayEnd ?? null,
      priority: dto.priority,
    };
  }

  private async require(actorId: string, permission: string): Promise<void> {
    const row = await this.prisma.staffPermission.findUnique({ where: { userId_permission: { userId: actorId, permission } } });
    if (!row) {
      throw new ApiError(403, 'forbidden', 'İçerik yetkisi yok. Sahte inceleyen kimliği açılmaz.');
    }
  }

  private audit(actorId: string, targetId: string, action: string, note: string) {
    return this.prisma.auditLog.create({ data: { actorId, action, targetType: 'content', targetId, note } });
  }
}
