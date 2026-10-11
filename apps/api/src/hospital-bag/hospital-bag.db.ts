import type { BagCategoryRow, BagTemplateRow, BagUserRow } from './hospital-bag.model.js';

export interface HospitalBagDb {
  categories(): Promise<BagCategoryRow[]>;
  templates(): Promise<BagTemplateRow[]>;
  rows(userId: string): Promise<BagUserRow[]>;
  pregnancyId(userId: string): Promise<string | null>;
  save(row: BagUserRow): Promise<BagUserRow>;
  remove(userId: string, id: string): Promise<boolean>;
  reset(userId: string, pregnancyId: string | null, now: string): Promise<void>;
}
