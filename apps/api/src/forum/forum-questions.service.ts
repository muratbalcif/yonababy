import { randomUUID } from 'node:crypto';
import { Inject, Injectable } from '@nestjs/common';
import { allows } from '@yonababy/shared';
import { ApiError } from '../common/api-error.js';
import {
  cleanQuestion,
  cleanQuestionNote,
  istanbulQuestionDay,
  pickDailyQuestion,
  presentQuestion,
  questionDay,
  type ForumQuestionDraft,
  type ForumQuestionRow,
} from './forum-questions.js';
import { FORUM_QUESTIONS, type ForumQuestionStore } from './forum-questions.store.js';

@Injectable()
export class ForumQuestionService {
  constructor(@Inject(FORUM_QUESTIONS) private readonly store: ForumQuestionStore) {}

  async list(categoryId?: string) {
    const items = await this.store.list({ categoryId, activeOnly: true });
    return { items: items.map(presentQuestion) };
  }

  async daily(now = new Date()) {
    const day = istanbulQuestionDay(now);
    const active = await this.store.list({ activeOnly: true });
    const assignedId = await this.store.assignment(day);
    const assigned = assignedId ? active.find((item) => item.id === assignedId) ?? null : null;
    const item = assigned ?? pickDailyQuestion(active, day);
    return { date: day, assigned: assigned != null, item: item ? presentQuestion(item) : null };
  }

  async adminList(actorId: string, categoryId?: string, q?: string) {
    await this.permit(actorId);
    const items = await this.store.list({ categoryId, activeOnly: false, q });
    return { items };
  }

  async adminDays(actorId: string, from: string, to: string) {
    await this.permit(actorId);
    const start = questionDay(from);
    const end = questionDay(to);
    if (!start || !end || start > end) {
      throw new ApiError(400, 'forum_question', 'Tarih aralığı geçersiz.');
    }
    return { items: await this.store.assignments(start, end) };
  }

  async create(actorId: string, draft: ForumQuestionDraft) {
    await this.permit(actorId);
    await this.requireCategory(draft.categoryId);
    const question = requireQuestion(draft.question);
    const description = requireNote(draft.description);
    const row = await this.store.insert(randomUUID(), {
      ...draft,
      question,
      description,
      sortOrder: boundOrder(draft.sortOrder),
    });
    return row;
  }

  async update(actorId: string, id: string, patch: Partial<ForumQuestionDraft>) {
    await this.permit(actorId);
    const current = await this.store.find(id);
    if (!current) {
      throw new ApiError(404, 'forum_not_found', 'Soru bulunamadı.');
    }
    if (patch.categoryId) {
      await this.requireCategory(patch.categoryId);
    }
    const next: Partial<ForumQuestionDraft> = {};
    if (patch.question != null) next.question = requireQuestion(patch.question);
    if (patch.description !== undefined) next.description = requireNote(patch.description);
    if (patch.sortOrder != null) next.sortOrder = boundOrder(patch.sortOrder);
    if (patch.categoryId) next.categoryId = patch.categoryId;
    if (patch.isActive != null) next.isActive = patch.isActive;
    if (patch.isFeatured != null) next.isFeatured = patch.isFeatured;
    const saved = await this.store.update(id, next);
    return saved ?? current;
  }

  async deactivate(actorId: string, id: string) {
    await this.permit(actorId);
    const removed = await this.store.deactivate(id);
    if (!removed) {
      throw new ApiError(404, 'forum_not_found', 'Soru bulunamadı.');
    }
    return { id, isActive: false };
  }

  async assign(actorId: string, day: string, templateId: string) {
    await this.permit(actorId);
    const date = questionDay(day);
    if (!date) {
      throw new ApiError(400, 'forum_question', 'Tarih geçersiz.');
    }
    const template = await this.requireActive(templateId);
    await this.store.saveAssignment(date, template.id);
    return { date, item: presentQuestion(template) };
  }

  async clear(actorId: string, day: string) {
    await this.permit(actorId);
    const date = questionDay(day);
    if (!date) {
      throw new ApiError(400, 'forum_question', 'Tarih geçersiz.');
    }
    await this.store.clearAssignment(date);
    return { date, cleared: true };
  }

  private async requireActive(id: string): Promise<ForumQuestionRow> {
    const template = await this.store.find(id);
    if (!template || !template.isActive) {
      throw new ApiError(404, 'forum_not_found', 'Aktif soru bulunamadı.');
    }
    return template;
  }

  private async requireCategory(id: string) {
    const category = await this.store.category(id);
    if (!category) {
      throw new ApiError(404, 'forum_not_found', 'Kategori bulunamadı.');
    }
  }

  private async permit(actorId: string) {
    const snapshot = await this.store.access(actorId);
    if (!allows(snapshot, 'forum.question.manage')) {
      throw new ApiError(403, 'forbidden', 'Forum yetkisi yok.');
    }
  }
}

function requireQuestion(value: string) {
  const question = cleanQuestion(value);
  if (!question) {
    throw new ApiError(400, 'forum_question', 'Soru 1-120 karakter olmalı.');
  }
  return question;
}

function requireNote(value: string | null | undefined) {
  const note = cleanQuestionNote(value);
  if (note === '') {
    throw new ApiError(400, 'forum_question', 'Açıklama 400 karakteri aşamaz.');
  }
  return note;
}

function boundOrder(value: number) {
  if (!Number.isInteger(value) || value < 0 || value > 10000) {
    throw new ApiError(400, 'forum_question', 'Sıra 0 ile 10000 arasında olmalı.');
  }
  return value;
}
