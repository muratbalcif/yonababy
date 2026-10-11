import { describe, expect, it } from 'vitest';
import { hospitalBagCategories, hospitalBagItems } from './hospital-bag.catalog.js';
import { planPackApply } from './hospital-bag.apply.js';
import type { HospitalBagDb } from './hospital-bag.db.js';
import { hospitalBagGuides, hospitalBagPacks, packItemCodes } from './hospital-bag.library.js';
import type { BagCategoryRow, BagGuideRow, BagPackRow, BagTemplateRow, BagUserRow } from './hospital-bag.model.js';
import { HospitalBagService } from './hospital-bag.service.js';
import { seedHospitalBag } from './seed-hospital-bag.js';
import type { PrismaService } from '../prisma/prisma.service.js';

const mother = '10000000-0000-4000-8000-000000000001';
const baby = '10000000-0000-4000-8000-000000000002';
const gown = '20000000-0000-4000-8000-000000000001';
const sleeper = '20000000-0000-4000-8000-000000000002';
const userA = '30000000-0000-4000-8000-000000000001';
const userB = '30000000-0000-4000-8000-000000000002';
const pregnancyA = '40000000-0000-4000-8000-000000000001';
const pregnancyOld = '40000000-0000-4000-8000-000000000002';

function category(id: string, code: string): BagCategoryRow {
  return { id, code, nameTr: code, nameEn: code, descriptionTr: null, descriptionEn: null, icon: null, sortOrder: 1, isActive: true };
}

function template(id: string, categoryId: string, code: string): BagTemplateRow {
  return {
    id,
    categoryId,
    code,
    nameTr: code,
    nameEn: code,
    descriptionTr: null,
    descriptionEn: null,
    quantity: 2,
    unit: 'piece',
    priority: 'ESSENTIAL',
    sortOrder: 10,
    isActive: true,
  };
}

class MemoryBag implements HospitalBagDb {
  rowsByUser = new Map<string, BagUserRow[]>();
  pregnancies = new Map<string, string | null>();
  categoryRows: BagCategoryRow[] = [category(mother, 'MOTHER'), category(baby, 'BABY')];
  templateRows: BagTemplateRow[] = [template(gown, mother, 'gown'), template(sleeper, baby, 'sleeper')];
  packRows: BagPackRow[] = [{
    id: 'pack',
    code: 'MOTHER_BAG',
    titleTr: 'Anne Hastane Çantası',
    titleEn: 'Mother’s hospital bag',
    descriptionTr: 'Anne için',
    descriptionEn: 'For mother',
    sortOrder: 10,
    isActive: true,
    items: [{ itemId: gown, sortOrder: 10 }, { itemId: sleeper, sortOrder: 20 }],
  }];
  guideRows: BagGuideRow[] = [];

  categories() { return Promise.resolve(this.categoryRows); }
  templates() { return Promise.resolve(this.templateRows); }
  packs() { return Promise.resolve(this.packRows); }
  guides() { return Promise.resolve(this.guideRows); }
  async commitPack(userId: string, pregnancyId: string | null, selected: BagTemplateRow[], now: string) {
    const plan = planPackApply({ userId, pregnancyId, rows: this.rowsByUser.get(userId) ?? [], selected, now });
    for (const row of plan.saves) await this.save(row);
    return { added: plan.added, alreadyPresent: plan.alreadyPresent };
  }
  rows(userId: string) { return Promise.resolve(this.rowsByUser.get(userId) ?? []); }
  pregnancyId(userId: string) { return Promise.resolve(this.pregnancies.get(userId) ?? null); }
  async save(row: BagUserRow) {
    const list = this.rowsByUser.get(row.userId) ?? [];
    const next = list.filter((item) => item.id !== row.id);
    next.push(row);
    this.rowsByUser.set(row.userId, next);
    return row;
  }
  async remove(userId: string, id: string) {
    const list = this.rowsByUser.get(userId) ?? [];
    const row = list.find((item) => item.id === id && item.templateItemId == null);
    if (!row) return false;
    this.rowsByUser.set(userId, list.filter((item) => item.id !== id));
    return true;
  }
  async reset(userId: string, pregnancyId: string | null) {
    const list = this.rowsByUser.get(userId) ?? [];
    this.rowsByUser.set(userId, list.flatMap((row) => {
      const inScope = row.pregnancyId === pregnancyId || (row.pregnancyId == null && pregnancyId != null && !list.some((item) => item.pregnancyId != null && item.pregnancyId !== pregnancyId));
      if (!inScope) return [row];
      if (row.templateItemId == null) return [];
      return [{ ...row, pregnancyId: row.pregnancyId ?? pregnancyId, status: 'NOT_STARTED', note: null, customQuantity: null, removed: false }];
    }));
  }
}

describe('hospital bag', () => {
  it('lists four categories and does not duplicate catalog codes', () => {
    expect(hospitalBagCategories.map((row) => row.code)).toEqual(['MOTHER', 'BABY', 'DOCUMENTS', 'COMPANION']);
    expect(hospitalBagItems.filter((row) => row.categoryCode === 'MOTHER')).toHaveLength(30);
    expect(hospitalBagItems.filter((row) => row.categoryCode === 'BABY')).toHaveLength(19);
    expect(hospitalBagItems.filter((row) => row.categoryCode === 'DOCUMENTS')).toHaveLength(12);
    expect(hospitalBagItems.filter((row) => row.categoryCode === 'COMPANION')).toHaveLength(10);
    expect(new Set(hospitalBagItems.map((row) => row.code)).size).toBe(hospitalBagItems.length);
  });

  it('refuses the production seed and leaves user rows untouched', async () => {
    const previous = process.env.NODE_ENV;
    process.env.NODE_ENV = 'production';
    const calls: string[] = [];
    try {
      await expect(seedHospitalBag({ $transaction: () => { calls.push('tx'); } } as unknown as PrismaService)).resolves.toEqual({ categories: 0, items: 0, lists: 0, guides: 0 });
      expect(calls).toEqual([]);
    } finally {
      process.env.NODE_ENV = previous;
    }
  });

  it('upserts catalog rows without writing user progress', async () => {
    const writes: string[] = [];
    const tx = {
      hospitalBagCategory: {
        upsert: async () => { writes.push('category'); },
        findMany: async () => hospitalBagCategories.map((row) => ({ id: row.code, code: row.code })),
      },
      hospitalBagItem: {
        upsert: async () => { writes.push('item'); },
        findMany: async () => hospitalBagItems.map((row) => ({ id: row.code, code: row.code })),
      },
      hospitalBagTemplate: {
        upsert: async ({ where }: { where: { code: string } }) => { writes.push('list'); return { id: where.code }; },
      },
      hospitalBagTemplateItem: {
        upsert: async () => { writes.push('link'); },
      },
      hospitalBagGuide: {
        upsert: async () => { writes.push('guide'); },
      },
      userHospitalBagItem: { deleteMany: async () => { writes.push('user'); } },
    };
    const prisma = { $transaction: async (work: (client: typeof tx) => Promise<unknown>) => work(tx) };
    const first = await seedHospitalBag(prisma as unknown as PrismaService);
    const second = await seedHospitalBag(prisma as unknown as PrismaService);
    expect(first).toEqual(second);
    expect(writes.filter((name) => name === 'category')).toHaveLength(8);
    expect(writes.filter((name) => name === 'item')).toHaveLength(hospitalBagItems.length * 2);
    expect(writes.filter((name) => name === 'list')).toHaveLength(hospitalBagPacks.length * 2);
    expect(writes.filter((name) => name === 'guide')).toHaveLength(hospitalBagGuides.length * 2);
    expect(writes).not.toContain('user');
  });

  it('offers five starter packs and keeps a packed item when the pack is added again', async () => {
    expect(hospitalBagPacks.map((pack) => pack.code)).toEqual(['MOTHER_BAG', 'BABY_BAG', 'DOCUMENTS_BAG', 'COMPANION_BAG', 'FULL_BAG']);
    expect(packItemCodes(['MOTHER'])).toHaveLength(30);
    expect(packItemCodes(['BABY'])).toHaveLength(19);
    expect(packItemCodes(['DOCUMENTS'])).toHaveLength(12);
    expect(packItemCodes(['COMPANION'])).toHaveLength(10);
    expect(packItemCodes(['MOTHER', 'BABY', 'DOCUMENTS', 'COMPANION'])).toHaveLength(hospitalBagItems.length);
    expect(hospitalBagGuides.map((guide) => guide.titleTr)).toEqual([
      'Doğum çantası ne zaman hazırlanabilir?',
      'Anne için çanta düzeni',
      'Bebek için kıyafet seçimi',
      'Hastaneye götürülecek belgeler',
      'Hastanenin sağladığı malzemeler',
      'Refakatçinin hazırlığı',
      'Mevsime göre ihtiyaçlar',
    ]);
    const db = new MemoryBag();
    db.pregnancies.set(userA, pregnancyA);
    const custom: BagUserRow = {
      id: 'custom',
      userId: userA,
      pregnancyId: pregnancyA,
      templateItemId: null,
      categoryId: mother,
      customName: 'Ek not',
      customQuantity: 1,
      status: 'READY',
      note: null,
      removed: false,
      createdAt: '2026-10-01T00:00:00.000Z',
      updatedAt: '2026-10-01T00:00:00.000Z',
    };
    const packed: BagUserRow = {
      id: 'row-gown',
      userId: userA,
      pregnancyId: pregnancyA,
      templateItemId: gown,
      categoryId: mother,
      customName: null,
      customQuantity: 3,
      status: 'PACKED',
      note: 'üst göz',
      removed: false,
      createdAt: '2026-10-01T00:00:00.000Z',
      updatedAt: '2026-10-01T00:00:00.000Z',
    };
    const other: BagUserRow = { ...packed, id: 'other', userId: userB, pregnancyId: null };
    await db.save(custom);
    await db.save(packed);
    await db.save(other);
    const service = new HospitalBagService(db);
    const lists = await service.lists();
    expect(lists.items[0]?.itemCount).toBe(2);
    const detail = await service.list('MOTHER_BAG');
    expect(detail.items.map((item) => item.id)).toEqual([gown, sleeper]);
    const first = await service.applyList(userA, 'MOTHER_BAG', [gown, sleeper]);
    expect(first.added).toBe(1);
    expect(first.alreadyPresent).toBe(1);
    const gownRow = db.rowsByUser.get(userA)?.find((row) => row.templateItemId === gown);
    expect(gownRow?.status).toBe('PACKED');
    expect(gownRow?.customQuantity).toBe(3);
    expect(gownRow?.note).toBe('üst göz');
    const second = await service.applyList(userA, 'MOTHER_BAG', undefined);
    expect(second.added).toBe(0);
    expect(second.alreadyPresent).toBe(2);
    expect(db.rowsByUser.get(userA)?.filter((row) => row.templateItemId === gown)).toHaveLength(1);
    expect(db.rowsByUser.get(userA)?.some((row) => row.customName === 'Ek not' && row.status === 'READY')).toBe(true);
    expect(db.rowsByUser.get(userB)).toHaveLength(1);
    await expect(service.applyList(userA, 'MOTHER_BAG', ['20000000-0000-4000-8000-000000000099'])).rejects.toMatchObject({ status: 400 });
  });

  it('keeps packed progress when a new template appears and ignores another pregnancy', async () => {
    const db = new MemoryBag();
    db.pregnancies.set(userA, pregnancyA);
    const packed: BagUserRow = {
      id: 'row-gown',
      userId: userA,
      pregnancyId: pregnancyA,
      templateItemId: gown,
      categoryId: mother,
      customName: null,
      customQuantity: null,
      status: 'PACKED',
      note: 'hazır',
      removed: false,
      createdAt: '2026-10-01T00:00:00.000Z',
      updatedAt: '2026-10-01T00:00:00.000Z',
    };
    const old: BagUserRow = { ...packed, id: 'old', pregnancyId: pregnancyOld, status: 'PACKED', templateItemId: sleeper };
    await db.save(packed);
    await db.save(old);
    db.templateRows.push(template('extra', mother, 'extra'));
    const view = await new HospitalBagService(db).read(userA);
    const items = view.categories.flatMap((category) => category.items);
    expect(items.find((item) => item.templateItemId === gown)?.status).toBe('PACKED');
    expect(items.find((item) => item.templateItemId === 'extra')?.status).toBe('NOT_STARTED');
    expect(items.find((item) => item.templateItemId === sleeper)?.status).toBe('NOT_STARTED');
    expect(view.packedCount).toBe(1);
    expect(view.totalCount).toBe(3);
  });

  it('packs once, adds a custom item, and hides another user', async () => {
    const db = new MemoryBag();
    db.pregnancies.set(userA, pregnancyA);
    const service = new HospitalBagService(db);
    const packed = await service.addTemplate(userA, { templateItemId: gown, status: 'PACKED' });
    const again = await service.addTemplate(userA, { templateItemId: gown, status: 'PACKED' });
    expect(packed.packedCount).toBe(1);
    expect(again.packedCount).toBe(1);
    expect(db.rowsByUser.get(userA)).toHaveLength(1);
    const custom = await service.addCustom(userA, { categoryId: mother, customName: 'Yastık kılıfı', quantity: 1 });
    const customItems = custom.categories.flatMap((category) => category.items);
    expect(customItems.some((item) => item.custom && item.nameTr === 'Yastık kılıfı')).toBe(true);
    const id = db.rowsByUser.get(userA)?.[0]?.id ?? '';
    await expect(service.update(userB, id, { status: 'READY' })).rejects.toMatchObject({ status: 404 });
    expect((await service.read(userB)).packedCount).toBe(0);
  });

  it('rejects a negative quantity and keeps the previous status', async () => {
    const db = new MemoryBag();
    const service = new HospitalBagService(db);
    await service.addTemplate(userA, { templateItemId: gown, status: 'READY' });
    await expect(service.addTemplate(userA, { templateItemId: gown, status: 'PACKED', quantity: -1 })).rejects.toMatchObject({ status: 400 });
    const kept = (await service.read(userA)).categories.flatMap((category) => category.items).find((item) => item.templateItemId === gown);
    expect(kept?.status).toBe('READY');
  });

  it('resets the current pregnancy and keeps a born list when a new pregnancy is active', async () => {
    const db = new MemoryBag();
    db.pregnancies.set(userA, pregnancyOld);
    const service = new HospitalBagService(db);
    await service.addTemplate(userA, { templateItemId: gown, status: 'PACKED' });
    await service.addCustom(userA, { categoryId: baby, customName: 'Ek örtü' });
    db.pregnancies.set(userA, pregnancyA);
    await service.addTemplate(userA, { templateItemId: sleeper, status: 'PACKED' });
    const reset = await service.reset(userA);
    expect(reset.packedCount).toBe(0);
    expect(reset.categories.flatMap((category) => category.items).some((item) => item.custom)).toBe(false);
    db.pregnancies.set(userA, pregnancyOld);
    const history = await service.read(userA);
    expect(history.categories.flatMap((category) => category.items).find((item) => item.templateItemId === gown)?.status).toBe('PACKED');
    expect(history.categories.flatMap((category) => category.items).some((item) => item.nameTr === 'Ek örtü')).toBe(true);
  });
});
