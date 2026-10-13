import { isEditorialUser } from './forum-editorial.js';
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
    author: { nickname: names.get(row.authorUserId) ?? 'Üye', editorial: isEditorialUser(row.authorUserId) },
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
  const ids = rows.map((row) => row.id);
  const [names, likes, counts] = await Promise.all([
    db.nicknames(rows.map((row) => row.authorUserId)),
    userId ? db.likedIds(userId, 'reply', ids) : Promise.resolve(new Set<string>()),
    db.childCounts(ids, userId),
  ]);
  return rows.map((row) => toReplyView(row, userId, names.get(row.authorUserId) ?? 'Üye', likes.has(row.id), counts.get(row.id) ?? 0));
}

export async function presentReply(db: ForumDb, row: ForumReplyRow, userId: string, nickname?: string) {
  const [view] = await presentReplies(db, [row], userId);
  if (nickname && view && row.status !== 'deleted') {
    return { ...view, author: { nickname, editorial: isEditorialUser(row.authorUserId) } };
  }
  return view;
}

function toReplyView(row: ForumReplyRow, userId: string, nickname: string, liked: boolean, replyCount: number) {
  const deleted = row.status === 'deleted';
  return {
    id: row.id,
    topicId: row.topicId,
    parentReplyId: row.parentReplyId,
    targetNickname: deleted ? null : row.targetNickname,
    body: deleted ? '' : row.body,
    status: deleted ? 'deleted' : row.authorUserId === userId ? row.status : 'visible',
    author: { nickname: deleted ? 'Üye' : nickname, editorial: deleted ? false : isEditorialUser(row.authorUserId) },
    likeCount: row.likeCount,
    liked,
    replyCount,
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
