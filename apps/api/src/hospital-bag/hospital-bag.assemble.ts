import { HOSPITAL_BAG_DISCLAIMER_EN, HOSPITAL_BAG_DISCLAIMER_TR, hospitalBagProgress, hospitalBagQuantityLabel } from '@yonababy/shared';
import type { BagCategoryRow, BagItemView, BagTemplateRow, BagUserRow, BagView } from './hospital-bag.model.js';

export function preferBagRow(rows: BagUserRow[], pregnancyId: string | null): BagUserRow | null {
  const scoped = rows.find((row) => row.pregnancyId === pregnancyId);
  if (scoped) return scoped;
  return rows.find((row) => row.pregnancyId == null) ?? null;
}

export function bagRowInScope(row: BagUserRow, pregnancyId: string | null, rows: BagUserRow[]): boolean {
  if (row.pregnancyId === pregnancyId) return true;
  if (row.pregnancyId != null || pregnancyId == null) return false;
  return !rows.some((item) => item.pregnancyId != null && item.pregnancyId !== pregnancyId);
}

export function assembleHospitalBag(
  categories: BagCategoryRow[],
  templates: BagTemplateRow[],
  rows: BagUserRow[],
  pregnancyId: string | null,
): BagView {
  const scoped = rows.filter((row) => bagRowInScope(row, pregnancyId, rows));
  const activeCategories = categories.filter((category) => category.isActive).sort((a, b) => a.sortOrder - b.sortOrder || a.code.localeCompare(b.code));
  const byTemplate = new Map<string, BagUserRow[]>();
  for (const row of scoped) {
    if (!row.templateItemId) continue;
    const list = byTemplate.get(row.templateItemId) ?? [];
    list.push(row);
    byTemplate.set(row.templateItemId, list);
  }
  const sections = activeCategories.map((category) => {
    const templateItems = templates
      .filter((item) => item.categoryId === category.id && item.isActive)
      .sort((a, b) => a.sortOrder - b.sortOrder || a.code.localeCompare(b.code))
      .flatMap((item) => {
        const row = preferBagRow(byTemplate.get(item.id) ?? [], pregnancyId);
        if (row?.removed) return [];
        return [templateView(item, row)];
      });
    const customItems = scoped
      .filter((row) => row.templateItemId == null && row.categoryId === category.id && !row.removed)
      .sort((a, b) => a.createdAt.localeCompare(b.createdAt))
      .map(customView);
    return {
      id: category.id,
      code: category.code,
      nameTr: category.nameTr,
      nameEn: category.nameEn,
      descriptionTr: category.descriptionTr,
      descriptionEn: category.descriptionEn,
      items: [...templateItems, ...customItems],
    };
  });
  const visible = sections.flatMap((section) => section.items);
  const progress = hospitalBagProgress(visible);
  return {
    pregnancyId,
    disclaimerTr: HOSPITAL_BAG_DISCLAIMER_TR,
    disclaimerEn: HOSPITAL_BAG_DISCLAIMER_EN,
    packedCount: progress.packedCount,
    totalCount: progress.totalCount,
    categories: sections,
  };
}

function templateView(item: BagTemplateRow, row: BagUserRow | null): BagItemView {
  const quantity = row?.customQuantity ?? item.quantity;
  return {
    id: row?.id ?? null,
    templateItemId: item.id,
    categoryId: item.categoryId,
    custom: false,
    nameTr: item.nameTr,
    nameEn: item.nameEn,
    descriptionTr: item.descriptionTr,
    descriptionEn: item.descriptionEn,
    quantity,
    unit: item.unit,
    quantityLabelTr: hospitalBagQuantityLabel(quantity, item.unit, 'tr'),
    quantityLabelEn: hospitalBagQuantityLabel(quantity, item.unit, 'en'),
    priority: item.priority,
    status: row?.status ?? 'NOT_STARTED',
    note: row?.note ?? null,
  };
}

function customView(row: BagUserRow): BagItemView {
  const quantity = row.customQuantity ?? 1;
  return {
    id: row.id,
    templateItemId: null,
    categoryId: row.categoryId,
    custom: true,
    nameTr: row.customName ?? '',
    nameEn: row.customName ?? '',
    descriptionTr: null,
    descriptionEn: null,
    quantity,
    unit: 'piece',
    quantityLabelTr: hospitalBagQuantityLabel(quantity, 'piece', 'tr'),
    quantityLabelEn: hospitalBagQuantityLabel(quantity, 'piece', 'en'),
    priority: 'OPTIONAL',
    status: row.status,
    note: row.note,
  };
}
