import type { ForumDb, ForumReplyRow, ForumTopicRow } from './forum.db.js';

export async function presentTopics(db: ForumDb, rows: ForumTopicRow[], userId: string, includeBody: boolean) {
  const names = await db.nicknames(rows.map((row) => row.authorUserId));
  const categories = await db.listCategories(false);
  const followed = await db.followedTopicIds(userId, rows.map((row) => row.id));
  return Promise.all(rows.map(async (row) => ({
    id: row.id,
    title: row.title,
    preview: forumListPreview(row.body),
    body: includeBody ? row.body : undefined,
    status: row.authorUserId === userId ? row.status : 'visible',
    category: categoryOf(categories, row.categoryId),
    author: { nickname: names.get(row.authorUserId) ?? 'Üye' },
    replyCount: row.replyCount,
    likeCount: row.likeCount,
    liked: userId ? await db.hasLike(userId, 'topic', row.id) : false,
    pinned: row.pinned,
    resolved: row.resolved,
    followed: followed.has(row.id),
    lastActivityAt: row.lastActivityAt,
    createdAt: row.createdAt,
    updatedAt: row.updatedAt,
  })));
}

export async function presentReplies(db: ForumDb, rows: ForumReplyRow[], userId: string) {
  const names = await db.nicknames(rows.map((row) => row.authorUserId));
  return Promise.all(rows.map((row) => presentReply(db, row, userId, names.get(row.authorUserId) ?? 'Üye')));
}

export async function presentReply(db: ForumDb, row: ForumReplyRow, userId: string, nickname?: string) {
  return {
    id: row.id,
    topicId: row.topicId,
    body: row.body,
    status: row.authorUserId === userId ? row.status : 'visible',
    author: { nickname: nickname ?? (await db.nicknames([row.authorUserId])).get(row.authorUserId) ?? 'Üye' },
    likeCount: row.likeCount,
    liked: userId ? await db.hasLike(userId, 'reply', row.id) : false,
    createdAt: row.createdAt,
    updatedAt: row.updatedAt,
  };
}

export function forumListPreview(body: string) {
  const text = body.trim().replace(/\s+/g, ' ');
  if (text.length <= 180) {
    return text;
  }
  return `${text.slice(0, 179).trimEnd()}…`;
}

function categoryOf(rows: Array<{ id: string; name: string; slug: string }>, id: string) {
  const row = rows.find((item) => item.id === id);
  return { id, name: row?.name ?? '', slug: row?.slug ?? '' };
}
