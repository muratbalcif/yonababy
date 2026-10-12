import { randomUUID } from 'node:crypto';
import { syncHospitalBagCatalog } from './sync-hospital-bag-catalog.js';
import { Injectable } from '@nestjs/common';
import { isHospitalBagPriority, isHospitalBagUnit } from '@yonababy/shared';
import { assertStaffPermission } from '../access/assert-staff.js';
import { ApiError } from '../common/api-error.js';
import { PrismaService } from '../prisma/prisma.service.js';
import type {
  SaveHospitalBagCategoryDto,
  SaveHospitalBagGuideDto,
  SaveHospitalBagListDto,
  SaveHospitalBagTemplateDto,
} from './dto/hospital-bag.dto.js';

const codePattern = /^[A-Z0-9_]{2,32}$/;
const listCodePattern = /^[A-Z0-9_]{2,40}$/;
const itemCodePattern = /^[a-z0-9-]{2,64}$/;

@Injectable()
export class HospitalBagAdminService {
  constructor(private readonly prisma: PrismaService) {}

  async syncCatalog(actorId: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    return syncHospitalBagCatalog(this.prisma);
  }

  async catalog(actorId: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.view');
    const [categories, items, lists, guides] = await Promise.all([
      this.prisma.hospitalBagCategory.findMany({ orderBy: [{ sortOrder: 'asc' }, { code: 'asc' }] }),
      this.prisma.hospitalBagItem.findMany({ orderBy: [{ sortOrder: 'asc' }, { code: 'asc' }] }),
      this.prisma.hospitalBagTemplate.findMany({
        orderBy: [{ sortOrder: 'asc' }, { code: 'asc' }],
        include: { items: { orderBy: { sortOrder: 'asc' } } },
      }),
      this.prisma.hospitalBagGuide.findMany({ orderBy: [{ sortOrder: 'asc' }, { code: 'asc' }] }),
    ]);
    return {
      categories: categories.map(presentCategory),
      items: items.map(presentItem),
      lists: lists.map((row) => ({
        id: row.id,
        code: row.code,
        titleTr: row.titleTr,
        titleEn: row.titleEn,
        descriptionTr: row.descriptionTr,
        descriptionEn: row.descriptionEn,
        sortOrder: row.sortOrder,
        isActive: row.isActive,
        itemIds: row.items.map((item) => item.itemId),
      })),
      guides: guides.map((row) => ({
        id: row.id,
        code: row.code,
        titleTr: row.titleTr,
        titleEn: row.titleEn,
        bodyTr: row.bodyTr,
        bodyEn: row.bodyEn,
        sortOrder: row.sortOrder,
        isActive: row.isActive,
      })),
    };
  }

  async saveCategory(actorId: string, input: SaveHospitalBagCategoryDto, id?: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    const code = input.code.trim();
    if (!codePattern.test(code)) throw new ApiError(400, 'validation_error', 'Kategori kodu büyük harf ve alt çizgi kullanır.');
    const data = {
      code,
      nameTr: required(input.nameTr, 'Türkçe ad'),
      nameEn: required(input.nameEn, 'İngilizce ad'),
      descriptionTr: blank(input.descriptionTr),
      descriptionEn: blank(input.descriptionEn),
      icon: blank(input.icon),
      sortOrder: input.sortOrder,
      isActive: input.isActive !== false,
    };
    try {
      const row = id
        ? await this.prisma.hospitalBagCategory.update({ where: { id }, data })
        : await this.prisma.hospitalBagCategory.create({ data: { id: randomUUID(), ...data } });
      return presentCategory(row);
    } catch (error) {
      if (isMissing(error)) throw new ApiError(404, 'hospital_bag_category_not_found', 'Kategori bulunamadı.');
      if (isUnique(error)) throw new ApiError(409, 'hospital_bag_code_taken', 'Bu kod zaten kayıtlı.');
      throw error;
    }
  }

  async saveItem(actorId: string, input: SaveHospitalBagTemplateDto, id?: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    const code = input.code.trim();
    if (!itemCodePattern.test(code)) throw new ApiError(400, 'validation_error', 'Ürün kodu küçük harf ve tire kullanır.');
    if (!isHospitalBagPriority(input.priority)) throw new ApiError(400, 'validation_error', 'Öncelik geçersiz.');
    const unit = input.unit?.trim() || 'piece';
    if (!isHospitalBagUnit(unit)) throw new ApiError(400, 'validation_error', 'Birim geçersiz.');
    const category = await this.prisma.hospitalBagCategory.findUnique({ where: { id: input.categoryId } });
    if (!category) throw new ApiError(404, 'hospital_bag_category_not_found', 'Kategori bulunamadı.');
    const data = {
      categoryId: category.id,
      code,
      nameTr: required(input.nameTr, 'Türkçe ad'),
      nameEn: required(input.nameEn, 'İngilizce ad'),
      descriptionTr: blank(input.descriptionTr),
      descriptionEn: blank(input.descriptionEn),
      quantity: input.quantity,
      unit,
      priority: input.priority,
      sortOrder: input.sortOrder,
      isActive: input.isActive !== false,
    };
    try {
      const row = id
        ? await this.prisma.hospitalBagItem.update({ where: { id }, data })
        : await this.prisma.hospitalBagItem.create({ data: { id: randomUUID(), ...data } });
      return presentItem(row);
    } catch (error) {
      if (isMissing(error)) throw new ApiError(404, 'hospital_bag_item_not_found', 'Ürün bulunamadı.');
      if (isUnique(error)) throw new ApiError(409, 'hospital_bag_code_taken', 'Bu kod zaten kayıtlı.');
      throw error;
    }
  }

  async saveList(actorId: string, input: SaveHospitalBagListDto, id?: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    const code = input.code.trim();
    if (!listCodePattern.test(code)) throw new ApiError(400, 'validation_error', 'Liste kodu büyük harf ve alt çizgi kullanır.');
    const data = {
      code,
      titleTr: required(input.titleTr, 'Türkçe başlık'),
      titleEn: required(input.titleEn, 'İngilizce başlık'),
      descriptionTr: blank(input.descriptionTr),
      descriptionEn: blank(input.descriptionEn),
      sortOrder: input.sortOrder,
      isActive: input.isActive !== false,
    };
    try {
      const row = id
        ? await this.prisma.hospitalBagTemplate.update({ where: { id }, data })
        : await this.prisma.hospitalBagTemplate.create({ data: { id: randomUUID(), ...data } });
      return { id: row.id, code: row.code, titleTr: row.titleTr, titleEn: row.titleEn, isActive: row.isActive, sortOrder: row.sortOrder };
    } catch (error) {
      if (isMissing(error)) throw new ApiError(404, 'hospital_bag_list_not_found', 'Hazır liste bulunamadı.');
      if (isUnique(error)) throw new ApiError(409, 'hospital_bag_code_taken', 'Bu kod zaten kayıtlı.');
      throw error;
    }
  }

  async saveListItems(actorId: string, id: string, itemIds: string[]) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    const unique = [...new Set(itemIds)];
    const list = await this.prisma.hospitalBagTemplate.findUnique({ where: { id } });
    if (!list) throw new ApiError(404, 'hospital_bag_list_not_found', 'Hazır liste bulunamadı.');
    const found = await this.prisma.hospitalBagItem.findMany({ where: { id: { in: unique } }, select: { id: true } });
    if (found.length !== unique.length) throw new ApiError(400, 'validation_error', 'Seçilen ürün bulunamadı.');
    await this.prisma.$transaction(async (tx) => {
      await tx.hospitalBagTemplateItem.deleteMany({ where: { templateId: id } });
      for (const [index, itemId] of unique.entries()) {
        await tx.hospitalBagTemplateItem.create({
          data: { id: randomUUID(), templateId: id, itemId, sortOrder: (index + 1) * 10 },
        });
      }
    });
    return { id, itemIds: unique };
  }

  async saveGuide(actorId: string, input: SaveHospitalBagGuideDto, id?: string) {
    await assertStaffPermission(this.prisma, actorId, 'content.edit');
    const code = input.code.trim();
    if (!itemCodePattern.test(code)) throw new ApiError(400, 'validation_error', 'Öneri kodu küçük harf ve tire kullanır.');
    const data = {
      code,
      titleTr: required(input.titleTr, 'Türkçe başlık'),
      titleEn: required(input.titleEn, 'İngilizce başlık'),
      bodyTr: required(input.bodyTr, 'Türkçe metin'),
      bodyEn: required(input.bodyEn, 'İngilizce metin'),
      sortOrder: input.sortOrder,
      isActive: input.isActive !== false,
    };
    try {
      const row = id
        ? await this.prisma.hospitalBagGuide.update({ where: { id }, data })
        : await this.prisma.hospitalBagGuide.create({ data: { id: randomUUID(), ...data } });
      return { id: row.id, code: row.code, titleTr: row.titleTr, isActive: row.isActive };
    } catch (error) {
      if (isMissing(error)) throw new ApiError(404, 'hospital_bag_guide_not_found', 'Öneri bulunamadı.');
      if (isUnique(error)) throw new ApiError(409, 'hospital_bag_code_taken', 'Bu kod zaten kayıtlı.');
      throw error;
    }
  }
}

function required(value: string, label: string): string {
  const text = value.trim();
  if (text.length < 1) throw new ApiError(400, 'validation_error', `${label} boş bırakılamaz.`);
  return text;
}

function blank(value: string | undefined): string | null {
  const text = value?.trim() ?? '';
  return text.length === 0 ? null : text;
}

function presentCategory(row: {
  id: string;
  code: string;
  nameTr: string;
  nameEn: string;
  descriptionTr: string | null;
  descriptionEn: string | null;
  icon: string | null;
  sortOrder: number;
  isActive: boolean;
}) {
  return row;
}

function presentItem(row: {
  id: string;
  categoryId: string;
  code: string;
  nameTr: string;
  nameEn: string;
  descriptionTr: string | null;
  descriptionEn: string | null;
  quantity: number;
  unit: string | null;
  priority: string;
  sortOrder: number;
  isActive: boolean;
}) {
  return row;
}

function isUnique(error: unknown): boolean {
  return typeof error === 'object' && error !== null && 'code' in error && error.code === 'P2002';
}

function isMissing(error: unknown): boolean {
  return typeof error === 'object' && error !== null && 'code' in error && error.code === 'P2025';
}
