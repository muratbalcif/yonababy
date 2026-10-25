import { PrismaPg } from '@prisma/adapter-pg';
import { PrismaClient } from '../generated/prisma/client.js';
import { applyForumQuestions, type ForumQuestionApplyStore } from './forum-questions.apply.js';
import { FORUM_QUESTION_SEEDS } from './forum-questions.content.js';

type SeedDb = Pick<PrismaClient, 'forumCategory' | 'forumQuestionTemplate'>;

function questionStore(db: SeedDb): ForumQuestionApplyStore {
  return {
    async categoryIds() {
      const rows = await db.forumCategory.findMany({ select: { id: true, slug: true } });
      return new Map(rows.map((row) => [row.slug, row.id]));
    },
    async templateIds(ids) {
      const rows = await db.forumQuestionTemplate.findMany({ where: { id: { in: ids } }, select: { id: true } });
      return new Set(rows.map((row) => row.id));
    },
    async insertCategory(category) {
      await db.forumCategory.create({
        data: {
          id: category.id,
          slug: category.slug,
          name: category.name,
          description: category.description,
          sortOrder: category.sortOrder,
          active: true,
        },
      });
    },
    async insertTemplate(template) {
      await db.forumQuestionTemplate.create({
        data: {
          id: template.id,
          categoryId: template.categoryId,
          question: template.question,
          description: null,
          sortOrder: template.sortOrder,
          isActive: true,
          isFeatured: false,
        },
      });
    },
  };
}

export async function writeForumQuestions() {
  const prisma = new PrismaClient({
    adapter: new PrismaPg({ connectionString: process.env.DATABASE_URL ?? '' }),
  });
  try {
    const plan = await prisma.$transaction((tx) => applyForumQuestions(questionStore(tx)), { timeout: 20_000 });
    console.log(`Yazıldı. Yeni kategori: ${plan.categories.length}. Yeni soru: ${plan.templates.length}. Atlanan: ${plan.skipped.length}. Katalog: ${FORUM_QUESTION_SEEDS.length}.`);
  } finally {
    await prisma.$disconnect();
  }
}
