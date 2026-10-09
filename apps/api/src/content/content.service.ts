import { randomUUID } from 'node:crypto';
import { Injectable } from '@nestjs/common';
import {
  formatIsoDate,
  istanbulToday,
  publicSpiritItem,
  BIRTH_PREPARATION_THEME,
  selectBirthPreparation,
  refreshSpiritRole,
  selectSpiritJourney,
  spiritRefreshExclude,
  SPIRIT_TYPES,
  type SpiritItemView,
  type SpiritJourneyCandidate,
  type SpiritJourneyRoles,
} from '@yonababy/shared';
import { ApiError } from '../common/api-error.js';
import { PregnancyService } from '../pregnancy/pregnancy.service.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { DailyService, utcDate } from './daily.service.js';
import { spiritInclude, toSpiritCatalogRow } from './spirit-row.js';

const uuidPattern = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

type RelatedHadith = { id: string; title: string; collection: string; hadithNumber: string };

@Injectable()
export class ContentService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly pregnancy: PregnancyService,
    private readonly daily: DailyService,
  ) {}

  async list(
    userId: string,
    type?: string,
    theme?: string,
    offset = 0,
  ): Promise<{ items: SpiritItemView[]; daily: SpiritItemView | null; nextOffset: number | null }> {
    if (!(await this.spiritOpen(userId))) {
      return { items: [], daily: null, nextOffset: null };
    }
    const take = 20;
    const rows = await this.prisma.content.findMany({
      where: {
        status: 'published',
        type: { in: type ? [type] : [...SPIRIT_TYPES] },
        ...(theme ? { spiritMeta: { theme: { slug: theme, active: true } } } : {}),
      },
      include: spiritInclude,
      orderBy: [{ publishedAt: 'desc' }, { id: 'asc' }],
      skip: offset,
      take: take + 1,
    });
    const page = rows.slice(0, take).flatMap((row) => {
      const item = publicSpiritItem(toSpiritCatalogRow(row));
      return item ? [item] : [];
    });
    return {
      items: page,
      daily: await this.dailySpirit(userId),
      nextOffset: rows.length > take ? offset + take : null,
    };
  }

  async journey(userId: string): Promise<{
    date: string;
    week: number | null;
    intention: SpiritItemView | null;
    prayer: SpiritItemView | null;
    reading: SpiritItemView | null;
    reflection: SpiritItemView | null;
    dhikr: SpiritItemView | null;
    babyPrompt: SpiritItemView | null;
    babyNote: string | null;
  }> {
    const date = formatIsoDate(istanbulToday(new Date()));
    const empty = {
      date,
      week: null,
      intention: null,
      prayer: null,
      reading: null,
      reflection: null,
      dhikr: null,
      babyPrompt: null,
      babyNote: null,
    };
    if (!(await this.spiritOpen(userId))) {
      return empty;
    }
    const profile = await this.pregnancy.read(userId);
    const roles = await this.lockJourney(userId, date, profile?.week ?? null);
    const ids = Object.values(roles).filter((id): id is string => id !== null);
    const rows = ids.length === 0
      ? []
      : await this.prisma.content.findMany({ where: { id: { in: ids } }, include: spiritInclude });
    const byId = new Map(
      rows.flatMap((row) => {
        const item = publicSpiritItem(toSpiritCatalogRow(row));
        return item ? [[item.id, item] as const] : [];
      }),
    );
    for (const id of byId.keys()) {
      await this.remember(userId, id);
    }
    const note = await this.prisma.journalEntry.findFirst({
      where: { userId, entryType: 'letter', title: 'Bebeğime Not', entryDate: utcDate(date) },
      orderBy: { createdAt: 'desc' },
    });
    return {
      date,
      week: profile?.week ?? null,
      intention: roles.intention ? byId.get(roles.intention) ?? null : null,
      prayer: roles.prayer ? byId.get(roles.prayer) ?? null : null,
      reading: roles.reading ? byId.get(roles.reading) ?? null : null,
      reflection: roles.reflection ? byId.get(roles.reflection) ?? null : null,
      dhikr: roles.dhikr ? byId.get(roles.dhikr) ?? null : null,
      babyPrompt: roles.babyPrompt ? byId.get(roles.babyPrompt) ?? null : null,
      babyNote: note?.body ?? null,
    };
  }

  async spiritNotificationAnchor(userId: string): Promise<{ date: string; contentId: string } | null> {
    if (!(await this.spiritOpen(userId))) {
      return null;
    }
    const date = formatIsoDate(istanbulToday(new Date()));
    const profile = await this.pregnancy.read(userId);
    const roles = await this.lockJourney(userId, date, profile?.week ?? null);
    const contentId = roles.intention ?? roles.prayer ?? roles.reading ?? roles.reflection ?? roles.dhikr;
    return contentId ? { date, contentId } : null;
  }

  async refreshJourney(userId: string, role: 'intention' | 'prayer' | 'reading' | 'reflection', excludeRaw?: string) {
    if (!(await this.spiritOpen(userId))) {
      throw new ApiError(404, 'content_not_found', 'İçerik yok.');
    }
    const date = formatIsoDate(istanbulToday(new Date()));
    const profile = await this.pregnancy.read(userId);
    const preferences = await this.pregnancy.readPreferences(userId);
    const existing = await this.prisma.spiritDailyAssignment.findMany({
      where: { userId, localDate: utcDate(date) },
    });
    const current = existing.find((row) => row.role === role)?.contentId ?? null;
    const picked = refreshSpiritRole({
      items: await this.spiritCandidates(),
      userId,
      date,
      week: profile?.week ?? null,
      themeSlug: preferences.spiritTheme ?? null,
      recentIds: [],
      role: role === 'reading' ? 'verse' : role,
      excludeIds: spiritRefreshExclude(excludeRaw, current),
      reservedIds: existing.filter((row) => row.role !== role).map((row) => row.contentId),
    });
    if (!picked) {
      throw new ApiError(404, 'content_not_found', 'Yeni içerik alınamadı.');
    }
    const row = await this.prisma.content.findUnique({ where: { id: picked }, include: spiritInclude });
    const item = row ? publicSpiritItem(toSpiritCatalogRow(row)) : null;
    if (!item) {
      throw new ApiError(404, 'content_not_found', 'Yeni içerik alınamadı.');
    }
    return { item };
  }

  async birthPreparation(userId: string): Promise<{
    date: string;
    week: number | null;
    intention: SpiritItemView | null;
    prayer: SpiritItemView | null;
    reading: SpiritItemView | null;
    reflection: SpiritItemView | null;
    dhikr: SpiritItemView | null;
    babyPrompt: SpiritItemView | null;
    babyNote: string | null;
  }> {
    const date = formatIsoDate(istanbulToday(new Date()));
    const empty = {
      date,
      week: null,
      intention: null,
      prayer: null,
      reading: null,
      reflection: null,
      dhikr: null,
      babyPrompt: null,
      babyNote: null,
    };
    if (!(await this.spiritOpen(userId))) {
      return empty;
    }
    const profile = await this.pregnancy.read(userId);
    const day = utcDate(date);
    const [rows, seen] = await Promise.all([
      this.prisma.content.findMany({
        where: {
          status: 'published',
          type: { in: [...SPIRIT_TYPES] },
          spiritMeta: { theme: { slug: BIRTH_PREPARATION_THEME, active: true } },
        },
        include: spiritInclude,
      }),
      this.prisma.contentView.findMany({
        where: { userId, seenAt: { lt: day } },
        orderBy: { seenAt: 'desc' },
        take: 40,
        select: { contentId: true },
      }),
    ]);
    const candidates = rows.flatMap((row) => {
      const item = publicSpiritItem(toSpiritCatalogRow(row));
      if (!item) {
        return [];
      }
      return [spiritCandidate(row, item)];
    });
    const selected = selectBirthPreparation({
      items: candidates,
      userId,
      date,
      week: profile?.week ?? null,
      themeSlug: BIRTH_PREPARATION_THEME,
      recentIds: seen.map((entry) => entry.contentId),
    });
    const ids = [selected.intention, selected.prayer, selected.reading, selected.dhikr].filter((id): id is string => id !== null);
    const chosen = ids.length === 0
      ? []
      : await this.prisma.content.findMany({ where: { id: { in: ids } }, include: spiritInclude });
    const byId = new Map(
      chosen.flatMap((row) => {
        const item = publicSpiritItem(toSpiritCatalogRow(row));
        return item ? [[item.id, item] as const] : [];
      }),
    );
    return {
      date,
      week: profile?.week ?? null,
      intention: selected.intention ? byId.get(selected.intention) ?? null : null,
      prayer: selected.prayer ? byId.get(selected.prayer) ?? null : null,
      reading: selected.reading ? byId.get(selected.reading) ?? null : null,
      reflection: null,
      dhikr: selected.dhikr ? byId.get(selected.dhikr) ?? null : null,
      babyPrompt: null,
      babyNote: null,
    };
  }

  async read(userId: string, id: string): Promise<SpiritItemView & { relatedHadiths: RelatedHadith[] }> {
    const item = await this.visible(userId, id);
    await this.remember(userId, id);
    return { ...item, relatedHadiths: await this.relatedHadiths(item) };
  }

  async themes(): Promise<{ items: Array<{ slug: string; label: string; kind: string }> }> {
    const rows = await this.prisma.spiritTheme.findMany({ where: { active: true }, orderBy: { label: 'asc' } });
    return { items: rows.map((row) => ({ slug: row.slug, label: row.label, kind: row.kind })) };
  }

  async favorites(userId: string): Promise<{ items: SpiritItemView[] }> {
    if (!(await this.spiritOpen(userId))) {
      return { items: [] };
    }
    const rows = await this.prisma.favorite.findMany({
      where: { userId },
      include: { content: { include: spiritInclude } },
      orderBy: { id: 'asc' },
    });
    return {
      items: rows.flatMap((row) => {
        const item = publicSpiritItem(toSpiritCatalogRow(row.content));
        return item ? [item] : [];
      }),
    };
  }

  async addFavorite(userId: string, id: string): Promise<{ saved: true }> {
    await this.visible(userId, id);
    await this.prisma.favorite.upsert({
      where: { userId_contentId: { userId, contentId: id } },
      create: { userId, contentId: id },
      update: {},
    });
    return { saved: true };
  }

  async removeFavorite(userId: string, id: string): Promise<{ saved: false }> {
    if (!uuidPattern.test(id)) {
      throw new ApiError(404, 'content_not_found', 'İçerik yok.');
    }
    await this.prisma.favorite.deleteMany({ where: { userId, contentId: id } });
    return { saved: false };
  }

  async history(userId: string): Promise<{ items: SpiritItemView[] }> {
    if (!(await this.spiritOpen(userId))) {
      return { items: [] };
    }
    const rows = await this.prisma.contentView.findMany({
      where: { userId },
      include: { content: { include: spiritInclude } },
      orderBy: { seenAt: 'desc' },
      take: 30,
    });
    return {
      items: rows.flatMap((row) => {
        const item = publicSpiritItem(toSpiritCatalogRow(row.content));
        return item ? [item] : [];
      }),
    };
  }

  private async spiritCandidates(): Promise<SpiritJourneyCandidate[]> {
    const rows = await this.prisma.content.findMany({
      where: { status: 'published', type: { in: [...SPIRIT_TYPES] } },
      include: spiritInclude,
    });
    return rows.flatMap((row) => {
      const item = publicSpiritItem(toSpiritCatalogRow(row));
      if (!item) {
        return [];
      }
      return [spiritCandidate(row, item)];
    });
  }

  private async spiritOpen(userId: string): Promise<boolean> {
    const preferences = await this.pregnancy.readPreferences(userId);
    return preferences.spirit;
  }

  private async visible(userId: string, id: string): Promise<SpiritItemView> {
    if (!uuidPattern.test(id) || !(await this.spiritOpen(userId))) {
      throw new ApiError(404, 'content_not_found', 'İçerik yok.');
    }
    const row = await this.prisma.content.findUnique({ where: { id }, include: spiritInclude });
    const item = row ? publicSpiritItem(toSpiritCatalogRow(row)) : null;
    if (!item) {
      throw new ApiError(404, 'content_not_found', 'İçerik yok.');
    }
    return item;
  }

  private async relatedHadiths(item: SpiritItemView): Promise<RelatedHadith[]> {
    if (item.type !== 'ayet' || item.surahNumber === null || item.ayahNumber === null) {
      return [];
    }
    const rows = await this.prisma.content.findMany({
      where: {
        type: 'hadis',
        status: 'published',
        spiritMeta: { is: { surahNumber: item.surahNumber, ayahNumber: item.ayahNumber } },
      },
      include: spiritInclude,
      orderBy: [{ title: 'asc' }, { id: 'asc' }],
      take: 20,
    });
    return rows.flatMap((row) => {
      const linked = publicSpiritItem(toSpiritCatalogRow(row));
      if (!linked) {
        return [];
      }
      return [{
        id: linked.id,
        title: linked.title,
        collection: row.spiritMeta?.collection ?? '',
        hadithNumber: row.spiritMeta?.hadithNumber ?? '',
      }];
    });
  }

  private async dailySpirit(userId: string): Promise<SpiritItemView | null> {
    const page = await this.daily.today(userId);
    if (!page.item) {
      return null;
    }
    const assignment = await this.prisma.dailyAssignment.findFirst({
      where: { userId, purpose: 'home', slotId: page.item.id },
      include: { slot: { include: { content: { include: spiritInclude } } } },
    });
    return assignment ? publicSpiritItem(toSpiritCatalogRow(assignment.slot.content)) : null;
  }

  private async lockJourney(userId: string, date: string, week: number | null): Promise<SpiritJourneyRoles> {
    const day = utcDate(date);
    const existing = await this.prisma.spiritDailyAssignment.findMany({ where: { userId, localDate: day } });
    const needsSelection = existing.length === 0 || !existing.some((row) => row.role === 'intention');
    const preferences = needsSelection ? await this.pregnancy.readPreferences(userId) : null;
    let candidates: SpiritJourneyCandidate[] = [];
    let history: Array<{ contentId: string }> = [];
    if (needsSelection) {
      [candidates, history] = await Promise.all([
        this.spiritCandidates(),
        this.prisma.spiritDailyAssignment.findMany({
          where: { userId, localDate: { lt: day } },
          orderBy: { localDate: 'desc' },
          take: 40,
        }),
      ]);
    }
    if (existing.length > 0) {
      const locked = rolesFrom(existing);
      if (locked.intention || candidates.length === 0) {
        return locked;
      }
      const selected = selectSpiritJourney({
        items: candidates,
        userId,
        date,
        week,
        themeSlug: preferences?.spiritTheme ?? null,
        recentIds: history.map((entry) => entry.contentId),
      });
      if (!selected.intention) {
        return locked;
      }
      await this.storeIntention(userId, day, selected.intention);
      const filled = await this.prisma.spiritDailyAssignment.findMany({ where: { userId, localDate: day } });
      return rolesFrom(filled);
    }
    const selected = selectSpiritJourney({
      items: candidates,
      userId,
      date,
      week,
      themeSlug: preferences?.spiritTheme ?? null,
      recentIds: history.map((entry) => entry.contentId),
    });
    const writes = Object.entries(selected).flatMap(([role, contentId]) =>
      contentId
        ? [{ id: randomUUID(), userId, localDate: day, role: role === 'babyPrompt' ? 'baby_note_prompt' : role, contentId }]
        : [],
    );
    if (writes.length > 0) {
      try {
        await this.prisma.spiritDailyAssignment.createMany({ data: writes });
      } catch (error) {
        if (!isUniqueViolation(error)) {
          throw error;
        }
      }
    }
    const locked = await this.prisma.spiritDailyAssignment.findMany({ where: { userId, localDate: day } });
    return locked.length > 0 ? rolesFrom(locked) : selected;
  }

  private async storeIntention(userId: string, day: Date, contentId: string): Promise<void> {
    try {
      await this.prisma.spiritDailyAssignment.create({
        data: { id: randomUUID(), userId, localDate: day, role: 'intention', contentId },
      });
    } catch (error) {
      if (!isUniqueViolation(error)) {
        throw error;
      }
    }
  }

  private async remember(userId: string, contentId: string): Promise<void> {
    await this.prisma.contentView.upsert({
      where: { userId_contentId: { userId, contentId } },
      create: { userId, contentId },
      update: { seenAt: new Date() },
    });
    const stale = await this.prisma.contentView.findMany({
      where: { userId },
      orderBy: { seenAt: 'desc' },
      skip: 30,
      select: { contentId: true },
    });
    if (stale.length > 0) {
      await this.prisma.contentView.deleteMany({
        where: { userId, contentId: { in: stale.map((row) => row.contentId) } },
      });
    }
  }
}

function rolesFrom(rows: Array<{ role: string; contentId: string }>): SpiritJourneyRoles {
  const byRole = new Map(rows.map((row) => [row.role, row.contentId]));
  return {
    intention: byRole.get('intention') ?? null,
    prayer: byRole.get('prayer') ?? null,
    reading: byRole.get('reading') ?? null,
    reflection: byRole.get('reflection') ?? null,
    dhikr: byRole.get('dhikr') ?? null,
    babyPrompt: byRole.get('baby_note_prompt') ?? null,
  };
}

function isUniqueViolation(error: unknown): boolean {
  return typeof error === 'object' && error !== null && 'code' in error && error.code === 'P2002';
}

function spiritCandidate(
  row: {
    spiritMeta: {
      purpose: string | null;
      priority: number;
      publishDate: Date | null;
      theme: { slug: string } | null;
    } | null;
  },
  item: SpiritItemView,
): SpiritJourneyCandidate {
  return {
    id: item.id,
    type: item.type,
    status: 'published',
    purpose: row.spiritMeta?.purpose ?? null,
    themeSlug: row.spiritMeta?.theme?.slug ?? null,
    weekStart: item.weekStart,
    weekEnd: item.weekEnd,
    priority: row.spiritMeta?.priority ?? 0,
    sourceCount: item.sources.length,
    publishDate: isoDay(row.spiritMeta?.publishDate),
  };
}

function isoDay(value: Date | null | undefined): string | null {
  if (!value) {
    return null;
  }
  return value.toISOString().slice(0, 10);
}
