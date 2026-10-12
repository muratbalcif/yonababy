import { randomUUID } from 'node:crypto';
import { Injectable } from '@nestjs/common';
import {
  formatIsoDate,
  isPlainText,
  istanbulToday,
  parseIsoDate,
  refreshDailyIntention,
  selectDailyIntention,
  spiritRefreshExclude,
  type DailyIntentionCandidate,
  type SpiritItemView,
} from '@yonababy/shared';
import { assertStaffPermission } from '../access/assert-staff.js';
import { ApiError } from '../common/api-error.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { applyDailyIntentionSync } from './daily-intention-seed.js';
import type { SaveDailyIntentionDto } from './dto/daily-intention.dto.js';
import { daysBefore, utcDate } from './daily.service.js';

const uuidPattern = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

type IntentionRow = {
  id: string;
  title: string;
  text: string;
  publishDate: Date | null;
  status: string;
  priority: number;
  source: string | null;
  createdAt: Date;
  updatedAt: Date;
};

@Injectable()
export class DailyIntentionService {
  constructor(private readonly prisma: PrismaService) {}

  async today(userId: string, date = istanbulDate()): Promise<SpiritItemView | null> {
    const day = utcDate(date);
    const locked = await this.prisma.dailyIntentionAssignment.findUnique({
      where: { userId_localDate: { userId, localDate: day } },
    });
    if (locked) {
      const row = await this.prisma.dailyIntention.findUnique({ where: { id: locked.intentionId } });
      if (row && eligible(toCandidate(row), date)) {
        return toSpiritItem(row);
      }
    }
    const legacy = await this.prisma.spiritDailyAssignment.findFirst({
      where: { userId, localDate: day, role: 'intention' },
    });
    if (!locked && legacy) {
      const row = await this.prisma.dailyIntention.findUnique({ where: { id: legacy.contentId } });
      if (row && eligible(toCandidate(row), date)) {
        await this.store(userId, day, row.id);
        return toSpiritItem(row);
      }
    }
    const pool = await this.pool(date);
    const recent = await this.prisma.dailyIntentionAssignment.findMany({
      where: { userId, localDate: { gte: daysBefore(date, 7), lt: day } },
      select: { intentionId: true },
    });
    const picked = selectDailyIntention(
      pool,
      userId,
      date,
      recent.map((row) => row.intentionId),
    );
    if (!picked) {
      return null;
    }
    await this.store(userId, day, picked);
    const row = await this.prisma.dailyIntention.findUnique({ where: { id: picked } });
    return row ? toSpiritItem(row) : null;
  }

  async refresh(userId: string, excludeRaw: string | undefined, date = istanbulDate()): Promise<SpiritItemView> {
    const day = utcDate(date);
    const locked = await this.prisma.dailyIntentionAssignment.findUnique({
      where: { userId_localDate: { userId, localDate: day } },
    });
    const picked = refreshDailyIntention(await this.pool(date), userId, date, spiritRefreshExclude(excludeRaw, locked?.intentionId ?? null));
    if (!picked) {
      throw new ApiError(404, 'content_not_found', 'Yeni içerik alınamadı.');
    }
    await this.store(userId, day, picked);
    const row = await this.prisma.dailyIntention.findUnique({ where: { id: picked } });
    if (!row) {
      throw new ApiError(404, 'content_not_found', 'Yeni içerik alınamadı.');
    }
    return toSpiritItem(row);
  }

  async list(actorId: string, status?: string, publishDate?: string, query?: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.view');
    if (publishDate && publishDate !== 'none' && !parseIsoDate(publishDate)) {
      throw new ApiError(400, 'validation_error', 'Tarih YYYY-AA-GG olmalı.');
    }
    const needle = query?.trim();
    const rows = await this.prisma.dailyIntention.findMany({
      where: {
        ...(status ? { status } : {}),
        ...(publishDate === 'none' ? { publishDate: null } : {}),
        ...(publishDate && publishDate !== 'none' ? { publishDate: utcDate(publishDate) } : {}),
        ...(needle
          ? { OR: [{ title: { contains: needle, mode: 'insensitive' } }, { text: { contains: needle, mode: 'insensitive' } }] }
          : {}),
      },
      orderBy: [{ publishDate: 'desc' }, { priority: 'desc' }, { title: 'asc' }],
    });
    return { items: rows.map(toAdmin) };
  }

  async syncCatalog(actorId: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.publish');
    const report = await applyDailyIntentionSync(this.prisma);
    await this.prisma.auditLog.create({
      data: {
        actorId,
        action: 'intention.sync',
        targetType: 'daily_intention',
        note: `Hazır niyet aktarımı: ${report.added} eklendi, ${report.skipped} atlandı.`,
      },
    });
    return report;
  }

  async create(actorId: string, dto: SaveDailyIntentionDto) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    const fields = this.fields(dto);
    const row = await this.prisma.dailyIntention.create({
      data: { id: randomUUID(), ...fields, status: 'draft', createdById: actorId, updatedById: actorId },
    });
    await this.audit(actorId, row.id, 'intention.draft_created', 'Niyet taslağı oluşturuldu.');
    return toAdmin(row);
  }

  async update(actorId: string, id: string, dto: SaveDailyIntentionDto) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    const current = await this.row(id);
    if (current.status === 'archived') {
      throw new ApiError(409, 'content_locked', 'Arşivlenen niyet yerinde değişmez.');
    }
    const row = await this.prisma.dailyIntention.update({
      where: { id },
      data: { ...this.fields(dto), updatedById: actorId },
    });
    await this.audit(actorId, id, 'intention.draft_saved', 'Niyet kaydı güncellendi.');
    return toAdmin(row);
  }

  async publish(actorId: string, id: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.publish');
    const current = await this.row(id);
    if (current.status === 'archived') {
      throw new ApiError(409, 'invalid_transition', 'Arşivlenen niyet doğrudan yayımlanamaz.');
    }
    const row = await this.prisma.dailyIntention.update({
      where: { id },
      data: { status: 'published', updatedById: actorId },
    });
    await this.audit(actorId, id, 'intention.publish', 'Niyet yayımlandı.');
    return toAdmin(row);
  }

  async archive(actorId: string, id: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.archive');
    await this.row(id);
    const row = await this.prisma.dailyIntention.update({
      where: { id },
      data: { status: 'archived', updatedById: actorId },
    });
    await this.audit(actorId, id, 'intention.archive', 'Niyet yayından kaldırıldı.');
    return toAdmin(row);
  }

  async remove(actorId: string, id: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    const current = await this.row(id);
    if (current.status !== 'draft') {
      throw new ApiError(409, 'content_locked', 'Yalnız taslak niyet silinir. Yayımlanmış kayıt arşivlenir.');
    }
    await this.prisma.dailyIntention.delete({ where: { id } });
    await this.audit(actorId, id, 'intention.deleted', 'Taslak niyet silindi.');
    return { deleted: true };
  }

  private async pool(date: string): Promise<DailyIntentionCandidate[]> {
    const rows = await this.prisma.dailyIntention.findMany({
      where: {
        status: 'published',
        OR: [{ publishDate: null }, { publishDate: utcDate(date) }],
      },
    });
    return rows.map(toCandidate).filter((item) => eligible(item, date));
  }

  private async store(userId: string, day: Date, intentionId: string): Promise<void> {
    try {
      await this.prisma.dailyIntentionAssignment.upsert({
        where: { userId_localDate: { userId, localDate: day } },
        create: { id: randomUUID(), userId, localDate: day, intentionId },
        update: { intentionId },
      });
    } catch (error) {
      if (!isUniqueViolation(error)) {
        throw error;
      }
    }
  }

  private fields(dto: SaveDailyIntentionDto) {
    const title = dto.title?.trim() ?? '';
    const text = dto.text?.trim() ?? '';
    if (!title || !text || !isPlainText(title) || !isPlainText(text)) {
      throw new ApiError(400, 'validation_error', 'Başlık ve metin düz yazı olmalı.');
    }
    if (dto.source && !isPlainText(dto.source)) {
      throw new ApiError(400, 'validation_error', 'Kaynak düz yazı olmalı.');
    }
    if (dto.publishDate && !parseIsoDate(dto.publishDate)) {
      throw new ApiError(400, 'validation_error', 'Yayın günü YYYY-AA-GG olmalı.');
    }
    return {
      title,
      text,
      source: dto.source?.trim() || null,
      publishDate: dto.publishDate ? utcDate(dto.publishDate) : null,
      priority: dto.priority ?? 0,
    };
  }

  private async row(id: string): Promise<IntentionRow> {
    if (!uuidPattern.test(id)) {
      throw new ApiError(404, 'content_not_found', 'Niyet yok.');
    }
    const row = await this.prisma.dailyIntention.findUnique({ where: { id } });
    if (!row) {
      throw new ApiError(404, 'content_not_found', 'Niyet yok.');
    }
    return row;
  }

  private audit(actorId: string, targetId: string, action: string, note: string) {
    return this.prisma.auditLog.create({ data: { actorId, action, targetType: 'daily_intention', targetId, note } });
  }
}

function istanbulDate(now = new Date()): string {
  return formatIsoDate(istanbulToday(now));
}

function toCandidate(row: IntentionRow): DailyIntentionCandidate {
  return {
    id: row.id,
    title: row.title,
    text: row.text,
    publishDate: isoDay(row.publishDate),
    status: row.status,
    priority: row.priority,
  };
}

function eligible(item: DailyIntentionCandidate, date: string): boolean {
  if (item.status !== 'published' || !item.title.trim() || !item.text.trim()) {
    return false;
  }
  return !item.publishDate || item.publishDate === date;
}

function toSpiritItem(row: IntentionRow): SpiritItemView {
  const source = row.source?.trim() || '';
  return {
    id: row.id,
    type: 'editorial',
    title: row.title,
    summary: '',
    body: row.text,
    arabicText: '',
    turkishText: '',
    transliteration: '',
    mealSource: '',
    surahName: '',
    surahNumber: null,
    ayahNumber: null,
    theme: '',
    weekStart: null,
    weekEnd: null,
    purpose: 'intention',
    priority: row.priority,
    sources: source ? [{ title: source, url: null, organization: null }] : [],
    quranVerse: null,
  };
}

function toAdmin(row: IntentionRow) {
  return {
    id: row.id,
    title: row.title,
    text: row.text,
    publishDate: isoDay(row.publishDate),
    status: row.status,
    priority: row.priority,
    source: row.source,
    createdAt: row.createdAt.toISOString(),
    updatedAt: row.updatedAt.toISOString(),
  };
}

function isoDay(value: Date | null): string | null {
  if (!value) {
    return null;
  }
  return value.toISOString().slice(0, 10);
}

function isUniqueViolation(error: unknown): boolean {
  return typeof error === 'object' && error !== null && 'code' in error && error.code === 'P2002';
}
