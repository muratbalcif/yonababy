import { randomUUID } from 'node:crypto';
import { loadAccess } from '../access/prisma-access.store.js';
import type { PrismaService } from '../prisma/prisma.service.js';
import type { ForumQuestionDraft, ForumQuestionRow } from './forum-questions.js';
import { questionDate, questionDayKey } from './forum-questions.js';
import type { ForumQuestionQuery, ForumQuestionStore } from './forum-questions.store.js';

type QuestionRecord = {
  id: string;
  categoryId: string;
  question: string;
  description: string | null;
  sortOrder: number;
  isActive: boolean;
  isFeatured: boolean;
  category: { name: string };
};

export class PrismaForumQuestions implements ForumQuestionStore {
  constructor(private readonly prisma: PrismaService) {}

  access(userId: string) {
    return loadAccess(this.prisma, userId);
  }

  async category(id: string) {
    const row = await this.prisma.forumCategory.findUnique({ where: { id }, select: { id: true, name: true, active: true } });
    return row;
  }

  async list(query: ForumQuestionQuery) {
    const rows = await this.prisma.forumQuestionTemplate.findMany({
      where: {
        isActive: query.activeOnly ? true : undefined,
        categoryId: query.categoryId,
      },
      include: { category: { select: { name: true } } },
      orderBy: [{ sortOrder: 'asc' }, { question: 'asc' }],
    });
    const needle = query.q?.trim().toLocaleLowerCase('tr-TR') ?? '';
    return rows.filter((row) => !needle || matches(row, needle)).map(present);
  }

  async find(id: string) {
    const row = await this.prisma.forumQuestionTemplate.findUnique({
      where: { id },
      include: { category: { select: { name: true } } },
    });
    return row ? present(row) : null;
  }

  async insert(id: string, draft: ForumQuestionDraft) {
    const row = await this.prisma.forumQuestionTemplate.create({
      data: { id, ...draft },
      include: { category: { select: { name: true } } },
    });
    return present(row);
  }

  async update(id: string, patch: Partial<ForumQuestionDraft>) {
    try {
      const row = await this.prisma.forumQuestionTemplate.update({
        where: { id },
        data: patch,
        include: { category: { select: { name: true } } },
      });
      return present(row);
    } catch {
      return null;
    }
  }

  async deactivate(id: string) {
    const result = await this.prisma.forumQuestionTemplate.updateMany({ where: { id }, data: { isActive: false } });
    return result.count === 1;
  }

  async assignment(day: string) {
    const row = await this.prisma.forumDailyQuestion.findUnique({ where: { day: questionDate(day) }, select: { templateId: true } });
    return row?.templateId ?? null;
  }

  async assignments(from: string, to: string) {
    const rows = await this.prisma.forumDailyQuestion.findMany({
      where: { day: { gte: questionDate(from), lte: questionDate(to) } },
      orderBy: { day: 'asc' },
    });
    return rows.map((row) => ({ day: questionDayKey(row.day), templateId: row.templateId }));
  }

  async saveAssignment(day: string, templateId: string) {
    await this.prisma.forumDailyQuestion.upsert({
      where: { day: questionDate(day) },
      create: { id: randomUUID(), day: questionDate(day), templateId },
      update: { templateId },
    });
  }

  async clearAssignment(day: string) {
    const result = await this.prisma.forumDailyQuestion.deleteMany({ where: { day: questionDate(day) } });
    return result.count === 1;
  }
}

function present(row: QuestionRecord): ForumQuestionRow {
  return {
    id: row.id,
    categoryId: row.categoryId,
    categoryName: row.category.name,
    question: row.question,
    description: row.description,
    sortOrder: row.sortOrder,
    isActive: row.isActive,
    isFeatured: row.isFeatured,
  };
}

function matches(row: QuestionRecord, needle: string) {
  return row.question.toLocaleLowerCase('tr-TR').includes(needle)
    || (row.description ?? '').toLocaleLowerCase('tr-TR').includes(needle);
}
