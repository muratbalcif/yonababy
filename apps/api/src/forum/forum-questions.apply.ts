import { FORUM_QUESTION_SEEDS, planForumQuestions } from './forum-questions.content.js';

export type ForumQuestionApplyStore = {
  categoryIds(): Promise<Map<string, string>>;
  templateIds(ids: string[]): Promise<Set<string>>;
  insertCategory(category: { id: string; slug: string; name: string; description: string; sortOrder: number }): Promise<void>;
  insertTemplate(template: { id: string; categoryId: string; question: string; sortOrder: number }): Promise<void>;
};

export async function applyForumQuestions(store: ForumQuestionApplyStore) {
  const [categoryIds, templateIds] = await Promise.all([
    store.categoryIds(),
    store.templateIds(FORUM_QUESTION_SEEDS.map((seed) => seed.id)),
  ]);
  const plan = planForumQuestions({ categoryIds, templateIds });
  if (plan.missing.length > 0) {
    throw new Error(`Forum kategorisi yok: ${plan.missing.join(', ')}`);
  }
  for (const category of plan.categories) {
    await store.insertCategory(category);
  }
  for (const template of plan.templates) {
    await store.insertTemplate(template);
  }
  return plan;
}
