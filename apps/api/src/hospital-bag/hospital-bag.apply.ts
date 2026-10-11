import { randomUUID } from 'node:crypto';
import { bagRowInScope, preferBagRow } from './hospital-bag.assemble.js';
import type { BagTemplateRow, BagUserRow } from './hospital-bag.model.js';

export function planPackApply(input: {
  userId: string;
  pregnancyId: string | null;
  rows: BagUserRow[];
  selected: BagTemplateRow[];
  now: string;
}): { saves: BagUserRow[]; added: number; alreadyPresent: number } {
  const saves: BagUserRow[] = [];
  let added = 0;
  let alreadyPresent = 0;
  for (const item of input.selected) {
    const existing = preferBagRow(
      input.rows.filter((row) => row.templateItemId === item.id && bagRowInScope(row, input.pregnancyId, input.rows)),
      input.pregnancyId,
    );
    if (existing && !existing.removed) {
      alreadyPresent += 1;
      continue;
    }
    if (existing) {
      saves.push({ ...existing, removed: false, updatedAt: input.now });
      added += 1;
      continue;
    }
    saves.push({
      id: randomUUID(),
      userId: input.userId,
      pregnancyId: input.pregnancyId,
      templateItemId: item.id,
      categoryId: item.categoryId,
      customName: null,
      customQuantity: null,
      status: 'NOT_STARTED',
      note: null,
      removed: false,
      createdAt: input.now,
      updatedAt: input.now,
    });
    added += 1;
  }
  return { saves, added, alreadyPresent };
}
