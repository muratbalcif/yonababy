import { plainToInstance } from 'class-transformer';
import { validate } from 'class-validator';
import { describe, expect, it } from 'vitest';
import { ApiError } from '../common/api-error.js';
import { PatchForumQuestionDto, SaveForumQuestionDto } from './dto/forum-questions.dto.js';
import { applyForumQuestions } from './forum-questions.apply.js';
import { FORUM_QUESTION_SEEDS, planForumQuestions } from './forum-questions.content.js';
import { ForumQuestionService } from './forum-questions.service.js';
import { forumQuestionMode, istanbulQuestionDay, pickDailyQuestion } from './forum-questions.js';
import { MemoryForumQuestions } from './memory-forum-questions.js';

const category = { id: 'cat-1', name: 'Belirtiler', active: true };

function service() {
  const store = new MemoryForumQuestions();
  store.categories.set(category.id, category);
  store.accessRows.set('editor', { direct: ['forum.question.manage'], roleKeys: [], granted: [] });
  store.accessRows.set('viewer', { direct: ['forum.view'], roleKeys: [], granted: [] });
  return { store, questions: new ForumQuestionService(store) };
}

describe('forum questions', () => {
  it('hides inactive templates and filters by category', async () => {
    const { store, questions } = service();
    store.categories.set('cat-2', { id: 'cat-2', name: 'Beslenme', active: true });
    await questions.create('editor', draft('cat-1', 'İlk belirti', 1));
    await questions.create('editor', draft('cat-2', 'Su içmek', 2));
    const hidden = await questions.create('editor', draft('cat-1', 'Gizli soru', 3));
    await questions.deactivate('editor', hidden.id);
    const listed = await questions.list('cat-1');
    expect(listed.items.map((item) => item.question)).toEqual(['İlk belirti']);
    expect(listed.items.some((item) => item.question === 'Gizli soru')).toBe(false);
  });

  it('rejects a viewer and an empty question', async () => {
    const { questions } = service();
    expect((await failure(questions.adminList('viewer'))).status).toBe(403);
    expect((await failure(questions.create('editor', draft(category.id, '  ', 1)))).status).toBe(400);
    const dto = new SaveForumQuestionDto();
    dto.categoryId = 'not-a-uuid';
    dto.question = 'Soru';
    dto.sortOrder = 1;
    dto.isActive = true;
    dto.isFeatured = false;
    const errors = await validate(dto);
    expect(errors.some((error) => error.property === 'categoryId')).toBe(true);
    const off = plainToInstance(SaveForumQuestionDto, { isActive: false, isFeatured: false });
    expect(off.isActive).toBe(false);
    expect(off.isFeatured).toBe(false);
    const partial = plainToInstance(PatchForumQuestionDto, { question: 'Soru' });
    expect(partial.isActive).toBeUndefined();
  });

  it('keeps one Istanbul question for every reader and prefers an assignment', async () => {
    const { questions } = service();
    const first = await questions.create('editor', draft(category.id, 'Birinci', 1));
    const second = await questions.create('editor', draft(category.id, 'İkinci', 2));
    const evening = new Date('2026-10-13T20:30:00.000Z');
    const nextMorning = new Date('2026-10-13T21:30:00.000Z');
    expect(istanbulQuestionDay(evening)).toBe('2026-10-13');
    expect(istanbulQuestionDay(nextMorning)).toBe('2026-10-14');
    const firstDay = await questions.daily(evening);
    const again = await questions.daily(evening);
    expect(again.item?.id).toBe(firstDay.item?.id);
    expect(again.assigned).toBe(false);
    const otherDay = await questions.daily(nextMorning);
    expect(otherDay.date).toBe('2026-10-14');
    await questions.assign('editor', '2026-10-13', second.id);
    const assigned = await questions.daily(evening);
    expect(assigned.item?.id).toBe(second.id);
    expect(assigned.assigned).toBe(true);
    await questions.deactivate('editor', second.id);
    const fallback = await questions.daily(evening);
    expect(fallback.item?.id).toBe(first.id);
    expect(fallback.assigned).toBe(false);
    expect((await failure(questions.assign('editor', '2026-13-40', first.id))).status).toBe(400);
  });

  it('does not duplicate the starter questions', async () => {
    const categories = new Map([
      ['belirtiler', 'c1'],
      ['gebelik-haftalari', 'c2'],
      ['beslenme-ve-gunluk-yasam', 'c3'],
      ['duygular', 'c4'],
    ]);
    const first = planForumQuestions({ categoryIds: categories, templateIds: new Set() });
    expect(first.templates).toHaveLength(30);
    expect(first.categories.map((item) => item.slug)).toEqual(['uyku-ve-yorgunluk', 'anne-deneyimleri']);
    const known = new Map(categories);
    for (const categoryRow of first.categories) known.set(categoryRow.slug, categoryRow.id);
    const second = planForumQuestions({
      categoryIds: known,
      templateIds: new Set(FORUM_QUESTION_SEEDS.map((seed) => seed.id)),
    });
    expect(second.templates).toHaveLength(0);
    expect(second.categories).toHaveLength(0);
    expect(second.skipped).toHaveLength(30);
    const inserted: string[] = [];
    const plan = await applyForumQuestions({
      categoryIds: async () => categories,
      templateIds: async () => new Set(),
      insertCategory: async (row) => { inserted.push(row.slug); },
      insertTemplate: async (row) => { inserted.push(row.id); },
    });
    expect(plan.templates).toHaveLength(30);
    expect(inserted).toHaveLength(32);
    expect(pickDailyQuestion(first.templates, '2026-10-13')?.id).toBe(pickDailyQuestion(first.templates, '2026-10-13')?.id);
  });

  it('refuses an unconfirmed production seed', () => {
    expect(forumQuestionMode({ NODE_ENV: 'production', FORUM_QUESTIONS_CONFIRM: 'yes', DATABASE_URL: 'postgres://db' }).mode).toBe('refused');
    expect(forumQuestionMode({ FORUM_QUESTIONS_CONFIRM: 'yes', DATABASE_URL: 'postgres://127.0.0.1:55432/yonababy' }).mode).toBe('write');
    expect(forumQuestionMode({}).mode).toBe('dry-run');
  });
});

async function failure(promise: Promise<unknown>) {
  try {
    await promise;
  } catch (error) {
    expect(error).toBeInstanceOf(ApiError);
    return { status: (error as ApiError).getStatus(), body: (error as ApiError).getResponse() };
  }
  throw new Error('expected failure');
}

function draft(categoryId: string, question: string, sortOrder: number) {
  return { categoryId, question, description: null, sortOrder, isActive: true, isFeatured: false };
}
