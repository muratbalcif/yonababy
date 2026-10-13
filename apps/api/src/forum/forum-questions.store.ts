import type { ForumAccess } from './forum.db.js';
import type { ForumQuestionDraft, ForumQuestionRow } from './forum-questions.js';

export const FORUM_QUESTIONS = Symbol('FORUM_QUESTIONS');

export type ForumQuestionQuery = {
  categoryId?: string;
  activeOnly: boolean;
  q?: string;
};

export type ForumQuestionCategory = {
  id: string;
  name: string;
  active: boolean;
};

export interface ForumQuestionStore {
  access(userId: string): Promise<ForumAccess>;
  category(id: string): Promise<ForumQuestionCategory | null>;
  list(query: ForumQuestionQuery): Promise<ForumQuestionRow[]>;
  find(id: string): Promise<ForumQuestionRow | null>;
  insert(id: string, draft: ForumQuestionDraft): Promise<ForumQuestionRow>;
  update(id: string, patch: Partial<ForumQuestionDraft>): Promise<ForumQuestionRow | null>;
  deactivate(id: string): Promise<boolean>;
  assignment(day: string): Promise<string | null>;
  assignments(from: string, to: string): Promise<Array<{ day: string; templateId: string }>>;
  saveAssignment(day: string, templateId: string): Promise<void>;
  clearAssignment(day: string): Promise<boolean>;
}
