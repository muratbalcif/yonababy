import { Injectable } from '@nestjs/common';
import { babyNameTraitName, babyNameTraits, prepareAdminBabyName, type BabyNameTraitKey } from '@yonababy/shared';
import { assertStaffPermission } from '../access/assert-staff.js';
import { ApiError } from '../common/api-error.js';
import { PrismaService } from '../prisma/prisma.service.js';

const pageSize = 40;

type SaveInput = {
  name: string;
  gender: string;
  origin?: string | null;
  meaning?: string | null;
  traits?: string[];
};

@Injectable()
export class BabyNameAdminService {
  constructor(private readonly prisma: PrismaService) {}

  async list(actorId: string, query: { search?: string; active?: string; cursor?: string }) {
    await assertStaffPermission(this.prisma, actorId, 'content.view');
    const search = query.search?.normalize('NFC').trim().toLocaleLowerCase('tr') || '';
    const active = query.active === 'true' ? true : query.active === 'false' ? false : undefined;
    const cursor = decodeCursor(query.cursor);
    const rows = await this.prisma.babyName.findMany({
      where: {
        ...(active === undefined ? {} : { isActive: active }),
        ...(search ? { normalizedName: { contains: search } } : {}),
        ...(cursor
          ? {
              OR: [
                { normalizedName: { gt: cursor.name } },
                { normalizedName: cursor.name, id: { gt: cursor.id } },
              ],
            }
          : {}),
      },
      include: { traits: { include: { trait: true } } },
      orderBy: [{ normalizedName: 'asc' }, { id: 'asc' }],
      take: pageSize + 1,
    });
    const page = rows.slice(0, pageSize);
    const last = page.at(-1);
    return {
      items: page.map(present),
      nextCursor: rows.length > pageSize && last ? `${last.normalizedName}\n${last.id}` : null,
      hasMore: rows.length > pageSize,
    };
  }

  async get(actorId: string, id: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.view');
    const current = await this.prisma.babyName.findUnique({ where: { id } });
    if (!current) {
      throw new ApiError(404, 'not_found', 'İsim bulunamadı.');
    }
    return this.read(id);
  }

  async create(actorId: string, input: SaveInput) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    const draft = draftOrThrow(input);
    const existing = await this.prisma.babyName.findUnique({ where: { normalizedName: draft.normalized } });
    if (existing) {
      throw new ApiError(409, 'conflict', 'Bu isim kayıtlı.');
    }
    await this.ensureTraits();
    const saved = await this.prisma.babyName.create({
      data: {
        name: draft.name,
        normalizedName: draft.normalized,
        gender: draft.gender,
        origin: draft.origin,
        meaning: draft.meaning,
        isActive: false,
      },
    });
    await this.prisma.babyNameSource.create({
      data: {
        babyNameId: saved.id,
        sourceName: 'yonababy-admin',
        sourceGender: draft.gender,
      },
    });
    await this.replaceTraits(saved.id, draft.traits);
    return this.read(saved.id);
  }

  async update(actorId: string, id: string, input: SaveInput) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    const current = await this.prisma.babyName.findUnique({ where: { id } });
    if (!current) {
      throw new ApiError(404, 'not_found', 'İsim bulunamadı.');
    }
    const draft = draftOrThrow(input);
    const clash = await this.prisma.babyName.findUnique({ where: { normalizedName: draft.normalized } });
    if (clash && clash.id !== id) {
      throw new ApiError(409, 'conflict', 'Bu isim kayıtlı.');
    }
    await this.ensureTraits();
    await this.prisma.babyName.update({
      where: { id },
      data: {
        name: draft.name,
        normalizedName: draft.normalized,
        gender: draft.gender,
        origin: draft.origin,
        meaning: draft.meaning,
      },
    });
    await this.replaceTraits(id, draft.traits);
    return this.read(id);
  }

  async setActive(actorId: string, id: string, active: boolean) {
    await assertStaffPermission(this.prisma, actorId, active ? 'content.publish' : 'content.archive');
    const current = await this.prisma.babyName.findUnique({ where: { id } });
    if (!current) {
      throw new ApiError(404, 'not_found', 'İsim bulunamadı.');
    }
    await this.prisma.babyName.update({ where: { id }, data: { isActive: active } });
    return this.read(id);
  }

  private async read(id: string) {
    const row = await this.prisma.babyName.findUniqueOrThrow({
      where: { id },
      include: { traits: { include: { trait: true } } },
    });
    return present(row);
  }

  private async ensureTraits() {
    for (const trait of babyNameTraits) {
      await this.prisma.babyNameTrait.upsert({
        where: { key: trait.key },
        create: { key: trait.key, name: trait.name },
        update: { name: trait.name },
      });
    }
  }

  private async replaceTraits(babyNameId: string, keys: BabyNameTraitKey[]) {
    const traits = await this.prisma.babyNameTrait.findMany({ where: { key: { in: keys } } });
    await this.prisma.babyNameTraitLink.deleteMany({ where: { babyNameId } });
    if (traits.length === 0) {
      return;
    }
    await this.prisma.babyNameTraitLink.createMany({
      data: traits.map((trait) => ({ babyNameId, traitId: trait.id })),
    });
  }
}

function draftOrThrow(input: SaveInput) {
  const draft = prepareAdminBabyName(input);
  if (!draft.ok) {
    throw new ApiError(400, 'validation_error', draft.message);
  }
  return draft;
}

function decodeCursor(cursor: string | undefined): { name: string; id: string } | null {
  if (!cursor) {
    return null;
  }
  const split = cursor.split('\n');
  const name = split[0] ?? '';
  const id = split[1] ?? '';
  if (!name || !/^[0-9a-f-]{36}$/i.test(id)) {
    throw new ApiError(400, 'validation_error', 'Sayfa imi geçersiz.');
  }
  return { name, id };
}

function present(row: {
  id: string;
  name: string;
  gender: string;
  origin: string | null;
  meaning: string | null;
  isActive: boolean;
  traits: Array<{ trait: { key: string } }>;
}) {
  const traits = row.traits
    .map((link) => ({ key: link.trait.key, name: babyNameTraitName(link.trait.key) }))
    .filter((trait): trait is { key: string; name: string } => trait.name != null);
  return {
    id: row.id,
    name: row.name,
    gender: row.gender,
    origin: row.origin,
    meaning: row.meaning,
    isActive: row.isActive,
    traits,
  };
}
