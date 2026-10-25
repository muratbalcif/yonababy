import { PrismaPg } from '@prisma/adapter-pg';
import { PrismaClient } from '../generated/prisma/client.js';
import { FORUM_EDITORIAL_ACCOUNTS } from './forum-editorial.js';
import { FORUM_STARTER_CATEGORIES, type ForumStarterCategorySlug } from './forum-starter.content.js';
import { applyForumStarter, type ForumStarterStore } from './forum-starter.js';

type SeedDb = Pick<PrismaClient, 'forumCategory' | 'user' | 'forumTopic' | 'forumReply'>;

function starterStore(db: SeedDb): ForumStarterStore {
  return {
    async categoryIds() {
      const rows = await db.forumCategory.findMany({
        where: { slug: { in: Object.keys(FORUM_STARTER_CATEGORIES) } },
        select: { id: true, slug: true },
      });
      return new Map(rows.map((row) => [row.slug as ForumStarterCategorySlug, row.id]));
    },
    async userIds(ids) {
      const rows = await db.user.findMany({ where: { id: { in: ids } }, select: { id: true } });
      return new Set(rows.map((row) => row.id));
    },
    async topicIds(ids) {
      const rows = await db.forumTopic.findMany({ where: { id: { in: ids } }, select: { id: true } });
      return new Set(rows.map((row) => row.id));
    },
    async replyIds(ids) {
      const rows = await db.forumReply.findMany({ where: { id: { in: ids } }, select: { id: true } });
      return new Set(rows.map((row) => row.id));
    },
    async insertAccount(account) {
      await db.user.create({
        data: {
          id: account.id,
          displayName: account.nickname,
          status: 'active',
          forumProfile: { create: { nickname: account.nickname, nicknameKey: account.nicknameKey } },
        },
      });
    },
    async insertTopic(topic) {
      await db.forumTopic.create({
        data: {
          id: topic.id,
          categoryId: topic.categoryId,
          authorUserId: topic.authorUserId,
          title: topic.title,
          body: topic.body,
          status: 'visible',
          replyCount: topic.replyCount,
          likeCount: 0,
          pinned: false,
          resolved: false,
          lastActivityAt: new Date(topic.createdAt),
          createdAt: new Date(topic.createdAt),
          updatedAt: new Date(topic.createdAt),
        },
      });
    },
    async insertReply(reply) {
      await db.forumReply.create({
        data: {
          id: reply.id,
          topicId: reply.topicId,
          authorUserId: reply.authorUserId,
          body: reply.body,
          status: 'visible',
          likeCount: 0,
          createdAt: new Date(reply.createdAt),
          updatedAt: new Date(reply.createdAt),
        },
      });
    },
    async incrementReplyCount(topicId) {
      await db.forumTopic.update({ where: { id: topicId }, data: { replyCount: { increment: 1 } } });
    },
  };
}

export async function writeForumStarter() {
  const prisma = new PrismaClient({
    adapter: new PrismaPg({ connectionString: process.env.DATABASE_URL ?? '' }),
  });
  try {
    const plan = await prisma.$transaction((tx) => applyForumStarter(starterStore(tx)), { timeout: 20_000 });
    console.log(`Yazıldı. Yeni konu: ${plan.topics.length}. Yeni cevap: ${plan.replies.length}. Yeni hesap: ${plan.accounts.length}.`);
    console.log(`Atlanan konu: ${plan.skippedTopicIds.length}. Atlanan cevap: ${plan.skippedReplyIds.length}.`);
    console.log(`Hesaplar: ${FORUM_EDITORIAL_ACCOUNTS.map((account) => account.nickname).join(', ')}`);
  } finally {
    await prisma.$disconnect();
  }
}
