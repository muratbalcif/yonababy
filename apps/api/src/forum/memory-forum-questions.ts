import type { ForumAccess } from './forum.db.js';
import type { ForumQuestionDraft, ForumQuestionRow } from './forum-questions.js';
import type { ForumQuestionQuery, ForumQuestionStore } from './forum-questions.store.js';

export class MemoryForumQuestions implements ForumQuestionStore {
  accessRows = new Map<string, ForumAccess>();
  categories = new Map<string, { id: string; name: string; active: boolean }>();
  rows: ForumQuestionRow[] = [];
  days = new Map<string, string>();

  access(userId: string) {
    return Promise.resolve(this.accessRows.get(userId) ?? { direct: [], roleKeys: [], granted: [] });
  }

  category(id: string) {
    return Promise.resolve(this.categories.get(id) ?? null);
  }

  list(query: ForumQuestionQuery) {
    const needle = query.q?.trim().toLocaleLowerCase('tr-TR') ?? '';
    const rows = this.rows.filter((row) => {
      if (query.activeOnly && !row.isActive) return false;
      if (query.categoryId && row.categoryId !== query.categoryId) return false;
      if (!needle) return true;
      return row.question.toLocaleLowerCase('tr-TR').includes(needle)
        || (row.description ?? '').toLocaleLowerCase('tr-TR').includes(needle);
    });
    return Promise.resolve(rows.sort((left, right) => left.sortOrder - right.sortOrder || left.question.localeCompare(right.question, 'tr')));
  }

  find(id: string) {
    return Promise.resolve(this.rows.find((row) => row.id === id) ?? null);
  }

  insert(id: string, draft: ForumQuestionDraft) {
    const category = this.categories.get(draft.categoryId);
    const row: ForumQuestionRow = {
      id,
      categoryId: draft.categoryId,
      categoryName: category?.name ?? '',
      question: draft.question,
      description: draft.description,
      sortOrder: draft.sortOrder,
      isActive: draft.isActive,
      isFeatured: draft.isFeatured,
    };
    this.rows.push(row);
    return Promise.resolve(row);
  }

  update(id: string, patch: Partial<ForumQuestionDraft>) {
    const row = this.rows.find((item) => item.id === id);
    if (!row) return Promise.resolve(null);
    if (patch.categoryId) {
      row.categoryId = patch.categoryId;
      row.categoryName = this.categories.get(patch.categoryId)?.name ?? row.categoryName;
    }
    if (patch.question != null) row.question = patch.question;
    if (patch.description !== undefined) row.description = patch.description;
    if (patch.sortOrder != null) row.sortOrder = patch.sortOrder;
    if (patch.isActive != null) row.isActive = patch.isActive;
    if (patch.isFeatured != null) row.isFeatured = patch.isFeatured;
    return Promise.resolve(row);
  }

  deactivate(id: string) {
    const row = this.rows.find((item) => item.id === id);
    if (!row) return Promise.resolve(false);
    row.isActive = false;
    return Promise.resolve(true);
  }

  assignment(day: string) {
    return Promise.resolve(this.days.get(day) ?? null);
  }

  assignments(from: string, to: string) {
    const rows = [...this.days.entries()]
      .filter(([day]) => day >= from && day <= to)
      .map(([day, templateId]) => ({ day, templateId }));
    return Promise.resolve(rows);
  }

  saveAssignment(day: string, templateId: string) {
    this.days.set(day, templateId);
    return Promise.resolve();
  }

  clearAssignment(day: string) {
    return Promise.resolve(this.days.delete(day));
  }
}
