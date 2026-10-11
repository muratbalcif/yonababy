import { randomUUID } from 'node:crypto';
import { Injectable } from '@nestjs/common';
import {
  cleanHospitalBagName,
  cleanHospitalBagNote,
  cleanHospitalBagQuantity,
  hospitalBagQuantityLabel,
  isHospitalBagStatus,
} from '@yonababy/shared';
import { ApiError } from '../common/api-error.js';
import { assembleHospitalBag, bagRowInScope, preferBagRow } from './hospital-bag.assemble.js';
import type { HospitalBagDb } from './hospital-bag.db.js';
import type { BagApplyResult, BagGuideRow, BagListItemView, BagListView, BagTemplateRow, BagUserRow, BagView } from './hospital-bag.model.js';

export type BagTemplateWrite = {
  templateItemId: string;
  status?: string;
  quantity?: number;
  note?: string | null;
  removed?: boolean;
};

export type BagCustomWrite = {
  categoryId: string;
  customName: string;
  quantity?: number;
  note?: string | null;
};

export type BagPatch = {
  status?: string;
  quantity?: number;
  note?: string | null;
  customName?: string;
};

@Injectable()
export class HospitalBagService {
  constructor(private readonly db: HospitalBagDb) {}

  read(userId: string): Promise<BagView> {
    return this.view(userId);
  }

  categories() {
    return this.db.categories().then((rows) => ({
      items: rows
        .filter((row) => row.isActive)
        .sort((a, b) => a.sortOrder - b.sortOrder)
        .map((row) => ({
          id: row.id,
          code: row.code,
          nameTr: row.nameTr,
          nameEn: row.nameEn,
          descriptionTr: row.descriptionTr,
          descriptionEn: row.descriptionEn,
          icon: row.icon,
          sortOrder: row.sortOrder,
        })),
    }));
  }

  async addTemplate(userId: string, input: BagTemplateWrite, now = new Date()): Promise<BagView> {
    const templates = await this.db.templates();
    const template = templates.find((item) => item.id === input.templateItemId && item.isActive);
    if (!template) throw new ApiError(404, 'hospital_bag_item_not_found', 'Ürün bulunamadı.');
    const pregnancyId = await this.db.pregnancyId(userId);
    const rows = await this.db.rows(userId);
    const existing = preferBagRow(rows.filter((row) => row.templateItemId === template.id && bagRowInScope(row, pregnancyId, rows)), pregnancyId);
    const status = input.status ?? existing?.status ?? 'NOT_STARTED';
    if (!isHospitalBagStatus(status)) throw new ApiError(400, 'validation_error', 'Durum geçersiz.');
    const note = this.note(input.note === undefined ? existing?.note : input.note);
    const quantity = input.quantity === undefined ? existing?.customQuantity ?? null : this.quantity(input.quantity);
    const stamp = now.toISOString();
    await this.db.save({
      id: existing?.id ?? randomUUID(),
      userId,
      pregnancyId: existing?.pregnancyId ?? pregnancyId,
      templateItemId: template.id,
      categoryId: template.categoryId,
      customName: null,
      customQuantity: quantity,
      status,
      note,
      removed: input.removed ?? existing?.removed ?? false,
      createdAt: existing?.createdAt ?? stamp,
      updatedAt: stamp,
    });
    return this.view(userId);
  }

  async addCustom(userId: string, input: BagCustomWrite, now = new Date()): Promise<BagView> {
    const name = cleanHospitalBagName(input.customName);
    if (!name.ok) throw new ApiError(400, 'validation_error', name.message);
    const categories = await this.db.categories();
    const category = categories.find((item) => item.id === input.categoryId && item.isActive);
    if (!category) throw new ApiError(404, 'hospital_bag_category_not_found', 'Kategori bulunamadı.');
    const stamp = now.toISOString();
    await this.db.save({
      id: randomUUID(),
      userId,
      pregnancyId: await this.db.pregnancyId(userId),
      templateItemId: null,
      categoryId: category.id,
      customName: name.name,
      customQuantity: this.quantity(input.quantity ?? 1),
      status: 'NOT_STARTED',
      note: this.note(input.note),
      removed: false,
      createdAt: stamp,
      updatedAt: stamp,
    });
    return this.view(userId);
  }

  async update(userId: string, id: string, input: BagPatch, now = new Date()): Promise<BagView> {
    const row = await this.owned(userId, id);
    const status = input.status ?? row.status;
    if (!isHospitalBagStatus(status)) throw new ApiError(400, 'validation_error', 'Durum geçersiz.');
    const name = row.templateItemId == null && input.customName !== undefined ? cleanHospitalBagName(input.customName) : null;
    if (name && !name.ok) throw new ApiError(400, 'validation_error', name.message);
    const pregnancyId = await this.db.pregnancyId(userId);
    await this.db.save({
      ...row,
      pregnancyId: row.pregnancyId ?? pregnancyId,
      status,
      note: this.note(input.note === undefined ? row.note : input.note),
      customQuantity: input.quantity === undefined ? row.customQuantity : this.quantity(input.quantity),
      customName: name && name.ok ? name.name : row.customName,
      updatedAt: now.toISOString(),
    });
    return this.view(userId);
  }

  async remove(userId: string, id: string, now = new Date()): Promise<BagView> {
    const row = await this.owned(userId, id);
    if (row.templateItemId == null) {
      if (!(await this.db.remove(userId, id))) throw new ApiError(404, 'hospital_bag_item_not_found', 'Ürün bulunamadı.');
    } else {
      await this.db.save({ ...row, removed: true, updatedAt: now.toISOString() });
    }
    return this.view(userId);
  }

  async lists(): Promise<{ items: BagListView[] }> {
    const [packs, catalog] = await Promise.all([this.db.packs(), this.db.templates()]);
    const active = new Set(catalog.filter((item) => item.isActive).map((item) => item.id));
    return {
      items: packs
        .filter((pack) => pack.isActive)
        .sort((a, b) => a.sortOrder - b.sortOrder || a.code.localeCompare(b.code))
        .map((pack) => ({
          code: pack.code,
          titleTr: pack.titleTr,
          titleEn: pack.titleEn,
          descriptionTr: pack.descriptionTr,
          descriptionEn: pack.descriptionEn,
          itemCount: pack.items.filter((link) => active.has(link.itemId)).length,
        })),
    };
  }

  async list(code: string): Promise<BagListView & { items: BagListItemView[] }> {
    const [packs, catalog] = await Promise.all([this.db.packs(), this.db.templates()]);
    const pack = packs.find((row) => row.code === code && row.isActive);
    if (!pack) throw new ApiError(404, 'hospital_bag_list_not_found', 'Hazır liste bulunamadı.');
    const byId = new Map(catalog.map((item) => [item.id, item]));
    const items = pack.items.flatMap((link) => {
      const item = byId.get(link.itemId);
      if (!item?.isActive) return [];
      return [listItem(item, link.sortOrder)];
    });
    return {
      code: pack.code,
      titleTr: pack.titleTr,
      titleEn: pack.titleEn,
      descriptionTr: pack.descriptionTr,
      descriptionEn: pack.descriptionEn,
      itemCount: items.length,
      items,
    };
  }

  async applyList(userId: string, code: string, itemIds: string[] | undefined, now = new Date()): Promise<BagApplyResult> {
    const detail = await this.list(code);
    const members = new Map(detail.items.map((item) => [item.id, item]));
    const chosen = itemIds ?? detail.items.map((item) => item.id);
    if (chosen.length === 0) throw new ApiError(400, 'validation_error', 'Eklenecek ürün seçilmedi.');
    const catalog = await this.db.templates();
    const selected: BagTemplateRow[] = [];
    for (const id of chosen) {
      if (!members.has(id)) throw new ApiError(400, 'validation_error', 'Seçilen ürün bu listede yok.');
      const item = catalog.find((row) => row.id === id && row.isActive);
      if (!item || selected.some((row) => row.id === item.id)) continue;
      selected.push(item);
    }
    if (selected.length === 0) throw new ApiError(400, 'validation_error', 'Eklenecek ürün seçilmedi.');
    const pregnancyId = await this.db.pregnancyId(userId);
    const result = await this.db.commitPack(userId, pregnancyId, selected, now.toISOString());
    return { ...result, bag: await this.view(userId) };
  }

  async guides(): Promise<{ items: BagGuideRow[] }> {
    const rows = await this.db.guides();
    return {
      items: rows
        .filter((row) => row.isActive)
        .sort((a, b) => a.sortOrder - b.sortOrder || a.code.localeCompare(b.code))
        .map((row) => ({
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

  async reset(userId: string, now = new Date()): Promise<BagView> {
    const pregnancyId = await this.db.pregnancyId(userId);
    await this.db.reset(userId, pregnancyId, now.toISOString());
    return this.view(userId);
  }

  private async owned(userId: string, id: string): Promise<BagUserRow> {
    const row = (await this.db.rows(userId)).find((item) => item.id === id);
    if (!row) throw new ApiError(404, 'hospital_bag_item_not_found', 'Ürün bulunamadı.');
    return row;
  }

  private async view(userId: string): Promise<BagView> {
    const [categories, templates, rows, pregnancyId] = await Promise.all([
      this.db.categories(),
      this.db.templates(),
      this.db.rows(userId),
      this.db.pregnancyId(userId),
    ]);
    return assembleHospitalBag(categories, templates, rows, pregnancyId);
  }

  private note(value: string | null | undefined): string | null {
    const clean = cleanHospitalBagNote(value);
    if (!clean.ok) throw new ApiError(400, 'validation_error', clean.message);
    return clean.note;
  }

  private quantity(value: number): number {
    const clean = cleanHospitalBagQuantity(value);
    if (!clean.ok) throw new ApiError(400, 'validation_error', clean.message);
    return clean.quantity;
  }
}

function listItem(item: BagTemplateRow, sortOrder: number): BagListItemView {
  return {
    id: item.id,
    nameTr: item.nameTr,
    nameEn: item.nameEn,
    descriptionTr: item.descriptionTr,
    descriptionEn: item.descriptionEn,
    quantity: item.quantity,
    unit: item.unit,
    quantityLabelTr: hospitalBagQuantityLabel(item.quantity, item.unit, 'tr'),
    quantityLabelEn: hospitalBagQuantityLabel(item.quantity, item.unit, 'en'),
    priority: item.priority,
    sortOrder,
  };
}
