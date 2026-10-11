export type BagCategoryRow = {
  id: string;
  code: string;
  nameTr: string;
  nameEn: string;
  descriptionTr: string | null;
  descriptionEn: string | null;
  icon: string | null;
  sortOrder: number;
  isActive: boolean;
};

export type BagTemplateRow = {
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
};

export type BagUserRow = {
  id: string;
  userId: string;
  pregnancyId: string | null;
  templateItemId: string | null;
  categoryId: string;
  customName: string | null;
  customQuantity: number | null;
  status: string;
  note: string | null;
  removed: boolean;
  createdAt: string;
  updatedAt: string;
};

export type BagItemView = {
  id: string | null;
  templateItemId: string | null;
  categoryId: string;
  custom: boolean;
  nameTr: string;
  nameEn: string;
  descriptionTr: string | null;
  descriptionEn: string | null;
  quantity: number;
  unit: string | null;
  quantityLabelTr: string;
  quantityLabelEn: string;
  priority: string;
  status: string;
  note: string | null;
};

export type BagView = {
  pregnancyId: string | null;
  disclaimerTr: string;
  disclaimerEn: string;
  packedCount: number;
  totalCount: number;
  categories: Array<{
    id: string;
    code: string;
    nameTr: string;
    nameEn: string;
    descriptionTr: string | null;
    descriptionEn: string | null;
    items: BagItemView[];
  }>;
};
