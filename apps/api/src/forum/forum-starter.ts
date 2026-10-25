import { prepareForumBody, prepareForumTitle } from '@yonababy/shared';
import {
  editorialNicknameKey,
  FORUM_EDITORIAL_ACCOUNTS,
  isEditorialUser,
} from './forum-editorial.js';
import {
  FORUM_STARTER_CATEGORIES,
  FORUM_STARTER_TOPICS,
  type ForumStarterCategorySlug,
  type ForumStarterTopic,
} from './forum-starter.content.js';

export type ForumStarterExisting = {
  topicIds: ReadonlySet<string>;
  replyIds: ReadonlySet<string>;
  userIds: ReadonlySet<string>;
  categoryIds: ReadonlyMap<ForumStarterCategorySlug, string>;
};

export type ForumStarterInsert = {
  accounts: Array<{ id: string; nickname: string; nicknameKey: string }>;
  topics: Array<{
    id: string;
    categoryId: string;
    authorUserId: string;
    title: string;
    body: string;
    replyCount: number;
    createdAt: string;
  }>;
  replies: Array<{
    id: string;
    topicId: string;
    authorUserId: string;
    body: string;
    createdAt: string;
  }>;
  skippedTopicIds: string[];
  skippedReplyIds: string[];
  missingCategories: ForumStarterCategorySlug[];
};

export function planForumStarter(existing: ForumStarterExisting): ForumStarterInsert {
  const missingCategories = (Object.keys(FORUM_STARTER_CATEGORIES) as ForumStarterCategorySlug[])
    .filter((slug) => !existing.categoryIds.has(slug));
  const accounts = FORUM_EDITORIAL_ACCOUNTS
    .filter((account) => !existing.userIds.has(account.id))
    .map((account) => ({
      id: account.id,
      nickname: account.nickname,
      nicknameKey: editorialNicknameKey(account.nickname),
    }));
  const topics: ForumStarterInsert['topics'] = [];
  const replies: ForumStarterInsert['replies'] = [];
  const skippedTopicIds: string[] = [];
  const skippedReplyIds: string[] = [];
  for (const topic of FORUM_STARTER_TOPICS) {
    const categoryId = existing.categoryIds.get(topic.slug);
    if (!categoryId) {
      continue;
    }
    const pendingReplies = topic.replies.filter((reply) => {
      if (existing.replyIds.has(reply.id)) {
        skippedReplyIds.push(reply.id);
        return false;
      }
      return true;
    });
    for (const reply of pendingReplies) {
      replies.push({
        id: reply.id,
        topicId: reply.topicId,
        authorUserId: reply.authorUserId,
        body: reply.body,
        createdAt: reply.createdAt,
      });
    }
    if (existing.topicIds.has(topic.id)) {
      skippedTopicIds.push(topic.id);
      continue;
    }
    topics.push({
      id: topic.id,
      categoryId,
      authorUserId: topic.authorUserId,
      title: topic.title,
      body: topic.body,
      replyCount: topic.replies.length,
      createdAt: topic.createdAt,
    });
  }
  return { accounts, topics, replies, skippedTopicIds, skippedReplyIds, missingCategories };
}

export function describeForumStarter(topics: readonly ForumStarterTopic[] = FORUM_STARTER_TOPICS) {
  const lines = [
    `Konu: ${topics.length}`,
    `Cevap: ${topics.reduce((sum, topic) => sum + topic.replies.length, 0)}`,
    'Kategoriler mevcut slug ile eşlenir. Yeni kategori açılmaz.',
  ];
  for (const topic of topics) {
    lines.push(`${topic.slug} | ${topic.nickname} | ${topic.title} | ${topic.replies.length} cevap`);
  }
  return lines.join('\n');
}

export type ForumStarterMode = 'dry-run' | 'write';

export function forumStarterMode(env: NodeJS.ProcessEnv): { mode: ForumStarterMode } | { mode: 'refused'; reason: string } {
  if (env.FORUM_STARTER_CONFIRM !== 'yes') {
    return { mode: 'dry-run' };
  }
  const url = env.DATABASE_URL ?? '';
  const local = url.includes('127.0.0.1:55432');
  const productionApproved = env.NODE_ENV === 'production' && env.FORUM_STARTER_ENV === 'production';
  if (env.NODE_ENV === 'production' && !productionApproved) {
    return { mode: 'refused', reason: 'Üretim seed için FORUM_STARTER_ENV=production ve FORUM_STARTER_CONFIRM=yes birlikte gerekir.' };
  }
  if (!local && !productionApproved) {
    return { mode: 'refused', reason: 'Yazma yalnız 127.0.0.1:55432 test veritabanına veya açık üretim onayına yapılır.' };
  }
  return { mode: 'write' };
}

export function assertForumStarterContent(topics: readonly ForumStarterTopic[] = FORUM_STARTER_TOPICS) {
  const topicIds = new Set<string>();
  const replyIds = new Set<string>();
  const titles = new Set<string>();
  if (topics.length !== 30) {
    throw new Error(`30 konu beklenir, ${topics.length} var.`);
  }
  for (const topic of topics) {
    if (topicIds.has(topic.id) || !isEditorialUser(topic.authorUserId)) {
      throw new Error(`Konu kimliği geçersiz: ${topic.title}`);
    }
    topicIds.add(topic.id);
    titles.add(topic.title);
    const title = prepareForumTitle(topic.title);
    const body = prepareForumBody(topic.body);
    if (!title.ok || !body.ok || topic.body.length < 100 || topic.body.length > 300) {
      throw new Error(`Konu metni sınır dışında: ${topic.title} (${topic.body.length})`);
    }
    if (topic.replies.length < 2 || topic.replies.length > 4) {
      throw new Error(`Cevap sayısı 2-4 olmalı: ${topic.title}`);
    }
    for (const reply of topic.replies) {
      if (reply.topicId !== topic.id || replyIds.has(reply.id) || !isEditorialUser(reply.authorUserId)) {
        throw new Error(`Cevap kimliği geçersiz: ${topic.title}`);
      }
      replyIds.add(reply.id);
      const text = prepareForumBody(reply.body);
      if (!text.ok) {
        throw new Error(`Cevap boş: ${topic.title}`);
      }
    }
  }
  if (titles.size !== topics.length) {
    throw new Error('Konu başlıkları benzersiz olmalı.');
  }
}

export type ForumStarterStore = {
  categoryIds(): Promise<Map<ForumStarterCategorySlug, string>>;
  userIds(ids: string[]): Promise<Set<string>>;
  topicIds(ids: string[]): Promise<Set<string>>;
  replyIds(ids: string[]): Promise<Set<string>>;
  insertAccount(account: { id: string; nickname: string; nicknameKey: string }): Promise<void>;
  insertTopic(topic: ForumStarterInsert['topics'][number]): Promise<void>;
  insertReply(reply: ForumStarterInsert['replies'][number]): Promise<void>;
  incrementReplyCount(topicId: string): Promise<void>;
};

export async function applyForumStarter(store: ForumStarterStore) {
  const catalogTopicIds = FORUM_STARTER_TOPICS.map((topic) => topic.id);
  const catalogReplyIds = FORUM_STARTER_TOPICS.flatMap((topic) => topic.replies.map((reply) => reply.id));
  const [categoryIds, userIds, topicIds, replyIds] = await Promise.all([
    store.categoryIds(),
    store.userIds(FORUM_EDITORIAL_ACCOUNTS.map((account) => account.id)),
    store.topicIds(catalogTopicIds),
    store.replyIds(catalogReplyIds),
  ]);
  const plan = planForumStarter({ topicIds, replyIds, userIds, categoryIds });
  if (plan.missingCategories.length > 0) {
    throw new Error(`Forum kategorisi yok: ${plan.missingCategories.join(', ')}`);
  }
  for (const account of plan.accounts) {
    await store.insertAccount(account);
  }
  for (const topic of plan.topics) {
    await store.insertTopic(topic);
  }
  const existingTopics = new Set(plan.skippedTopicIds);
  for (const reply of plan.replies) {
    await store.insertReply(reply);
    if (existingTopics.has(reply.topicId)) {
      await store.incrementReplyCount(reply.topicId);
    }
  }
  return plan;
}
