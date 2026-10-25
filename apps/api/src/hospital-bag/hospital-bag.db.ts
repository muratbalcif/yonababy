import type { BagCategoryRow, BagGuideRow, BagPackRow, BagTemplateRow, BagUserRow } from './hospital-bag.model.js';

export interface HospitalBagDb {
  categories(): Promise<BagCategoryRow[]>;
  templates(): Promise<BagTemplateRow[]>;
  packs(): Promise<BagPackRow[]>;
  guides(): Promise<BagGuideRow[]>;
  rows(userId: string): Promise<BagUserRow[]>;
  pregnancyId(userId: string): Promise<string | null>;
  save(row: BagUserRow): Promise<BagUserRow>;
  commitPack(userId: string, pregnancyId: string | null, selected: BagTemplateRow[], now: string): Promise<{ added: number; alreadyPresent: number }>;
  remove(userId: string, id: string): Promise<boolean>;
  reset(userId: string, pregnancyId: string | null, now: string): Promise<void>;
}
