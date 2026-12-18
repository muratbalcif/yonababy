import { Injectable } from '@nestjs/common';
import {
  BABY_NAME_PAGE_SIZE,
  babyNameCallout,
  babyNameTraitName,
  babyNameTraits,
  pageBabyNames,
  rankBabyNames,
  type BabyNameCandidate,
  type BabyNameGender,
} from '@yonababy/shared';
import { ApiError } from '../common/api-error.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { reviewedMeaning } from './reviewed-meaning.js';

const genders = new Set<BabyNameGender>(['female', 'male', 'unisex', 'unknown']);

@Injectable()
export class BabyNameService {
  constructor(private readonly prisma: PrismaService) {}

  traits() {
    return babyNameTraits.map((trait) => ({ key: trait.key, name: trait.name }));
  }

  async page(userId: string, query: { limit?: string; cursor?: string; gender?: string; traits?: string; search?: string; seed?: string; favorites?: string }) {
    const selected = parseTraits(query.traits);
    const gender = parseGender(query.gender);
    const seed = query.seed?.trim() || 'yonababy';
    const limit = query.limit ? Number(query.limit) : BABY_NAME_PAGE_SIZE;
    const rows = await this.prisma.babyName.findMany({
      where: {
        isActive: true,
        ...(gender ? { gender } : {}),
        ...(query.search?.trim()
          ? { normalizedName: { contains: query.search.normalize('NFC').trim().toLocaleLowerCase('tr') } }
          : {}),
        ...(query.favorites === 'true' ? { favorites: { some: { userId } } } : {}),
      },
      include: {
        sources: { select: { sourceName: true, sourceMeaning: true } },
        traits: { include: { trait: true } },
        favorites: { where: { userId }, select: { userId: true } },
      },
    });
    const candidates: BabyNameCandidate[] = rows.map((row) => {
      const traitKeys = row.traits.map((link) => link.trait.key);
      const traitNames = traitKeys.map((key) => babyNameTraitName(key)).filter((name): name is string => name != null);
      return {
        id: row.id,
        name: row.name,
        gender: genders.has(row.gender as BabyNameGender) ? (row.gender as BabyNameGender) : 'unknown',
        origin: row.origin,
        meaning: reviewedMeaning(row.meaning, row.sources),
        traitKeys,
        traitNames,
        favorited: row.favorites.length > 0,
      };
    });
    const ranked = rankBabyNames(candidates, selected, seed).filter((item) => selected.length === 0 || item.score > 0);
    const page = pageBabyNames(ranked, query.cursor ?? null, limit);
    if (!page) {
      throw new ApiError(400, 'validation_error', 'Sayfa imi geçersiz.');
    }
    return {
      items: page.items.map((item) => ({ ...item, callout: babyNameCallout(item.traitNames) })),
      nextCursor: page.nextCursor,
      hasMore: page.hasMore,
    };
  }

  async setFavorite(userId: string, babyNameId: string, favorite: boolean) {
    const name = await this.prisma.babyName.findFirst({ where: { id: babyNameId, isActive: true } });
    if (!name) {
      throw new ApiError(404, 'not_found', 'İsim bulunamadı.');
    }
    if (favorite) {
      await this.prisma.babyNameFavorite.upsert({
        where: { userId_babyNameId: { userId, babyNameId } },
        create: { userId, babyNameId },
        update: {},
      });
    } else {
      await this.prisma.babyNameFavorite.deleteMany({ where: { userId, babyNameId } });
    }
    return { id: babyNameId, favorited: favorite };
  }
}

function parseTraits(raw: string | undefined): string[] {
  if (!raw?.trim()) {
    return [];
  }
  const keys = raw.split(',').map((key) => key.trim()).filter(Boolean);
  if (keys.length > 3) {
    throw new ApiError(400, 'validation_error', 'En fazla 3 özellik seçilebilir.');
  }
  const known = new Set(babyNameTraits.map((trait) => trait.key));
  if (keys.some((key) => !known.has(key as (typeof babyNameTraits)[number]['key']))) {
    throw new ApiError(400, 'validation_error', 'Özellik tanınmıyor.');
  }
  return [...new Set(keys)];
}

function parseGender(raw: string | undefined): BabyNameGender | null {
  if (!raw) {
    return null;
  }
  if (!genders.has(raw as BabyNameGender)) {
    throw new ApiError(400, 'validation_error', 'Cinsiyet tanınmıyor.');
  }
  return raw as BabyNameGender;
}
