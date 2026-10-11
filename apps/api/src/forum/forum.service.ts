import { randomUUID } from 'node:crypto';
import { Inject, Injectable, Optional } from '@nestjs/common';
import {
  FORUM_NOTICE,
  FORUM_PAGE_MAX,
  prepareForumBody,
  prepareForumNickname,
  prepareForumTitle,
  type ForumTargetType,
} from '@yonababy/shared';
import { ApiError } from '../common/api-error.js';
import { ForumWriteLimit } from './forum-write-limit.js';
import { FORUM_DB, type ForumDb, type ForumReplyRow, type ForumTopicRow, type ReplyListScope } from './forum.db.js';
import { FORUM_NOTICES, forumUnreadMarks, type ForumNotices } from './forum-notices.js';
import { presentReply, presentReplies, presentTopics } from './forum.present.js';

@Injectable()
export class ForumService {
  constructor(
    @Inject(FORUM_DB) private readonly db: ForumDb,
    private readonly writes: ForumWriteLimit,
    @Optional() @Inject(FORUM_NOTICES) private readonly notices: ForumNotices | null = null,
  ) {}

  async categories() {
    const categories = await this.db.listCategories(true);
    const counts = await this.db.visibleTopicCounts();
    return {
      notice: FORUM_NOTICE,
      categories: categories.map((row) => ({ ...row, topicCount: counts.get(row.id) ?? 0 })),
    };
  }

  async topics(
    userId: string | null,
    categoryId: string | undefined,
    page = 1,
    limit = FORUM_PAGE_MAX,
    q?: string,
    sort: 'latest' | 'popular' = 'latest',
  ) {
    await this.reader(userId);
    const size = cap(limit);
    const listed = await this.db.listTopics({ categoryId, publicOnly: true, q: searchTerm(q), sort, page, limit: size });
    return { items: await presentTopics(this.db, listed.rows, userId ?? '', false), page, limit: size, hasMore: listed.hasMore };
  }

  async topic(
    userId: string | null,
    id: string,
    page = 1,
    limit = FORUM_PAGE_MAX,
    options?: { roots?: boolean; focusReplyId?: string },
  ) {
    await this.reader(userId);
    const viewer = userId ?? '';
    const row = await this.visibleTopic(id, viewer);
    const size = cap(limit);
    const replies = await this.visibleReplies(row.id, viewer, page, size, options?.roots ? { kind: 'roots', viewerId: viewer } : undefined);
    const [view] = await presentTopics(this.db, [row], viewer, true);
    const focus = await this.focusReply(row.id, viewer, options?.focusReplyId);
    if (userId) await this.db.markForumTopicRead(userId, row.id);
    return { notice: FORUM_NOTICE, topic: view, replies: replies.items, page, limit: size, hasMore: replies.hasMore, focus };
  }

  async replies(
    userId: string | null,
    topicId: string,
    page = 1,
    limit = FORUM_PAGE_MAX,
    options?: { roots?: boolean; parentReplyId?: string },
  ) {
    await this.reader(userId);
    const viewer = userId ?? '';
    await this.visibleTopic(topicId, viewer);
    const scope = await this.replyScope(topicId, viewer, options);
    return this.visibleReplies(topicId, viewer, page, cap(limit), scope);
  }

  async createTopic(userId: string, categoryId: string, title: string, body: string, now = new Date()) {
    await this.named(userId);
    const category = await this.db.findCategory(categoryId);
    if (!category) {
      throw new ApiError(404, 'forum_not_found', 'Kategori bulunamadı.');
    }
    if (!category.active) {
      throw new ApiError(409, 'forum_category', 'Bu kategori yeni konuya kapalı.');
    }
    const named = must(prepareForumTitle(title));
    const text = must(prepareForumBody(body));
    this.writes.assert(userId);
    const stamp = now.toISOString();
    const row = await this.db.insertTopic({
      id: randomUUID(),
      categoryId,
      authorUserId: userId,
      title: named.title,
      body: text.body,
      status: 'visible',
      replyCount: 0,
      likeCount: 0,
      pinned: false,
      resolved: false,
      lastActivityAt: stamp,
      createdAt: stamp,
      updatedAt: stamp,
    });
    const [view] = await presentTopics(this.db, [row], userId, true);
    return view;
  }

  async updateTopic(userId: string, id: string, title: string | undefined, body: string | undefined, now = new Date()) {
    await this.named(userId);
    const row = await this.ownedTopic(userId, id);
    if (title !== undefined) {
      row.title = must(prepareForumTitle(title)).title;
    }
    if (body !== undefined) {
      row.body = must(prepareForumBody(body)).body;
    }
    row.updatedAt = now.toISOString();
    this.writes.assert(userId);
    await this.db.saveTopic(row);
    const [view] = await presentTopics(this.db, [row], userId, true);
    return view;
  }

  async deleteTopic(userId: string, id: string, now = new Date()) {
    await this.named(userId);
    const row = await this.ownedTopic(userId, id);
    this.writes.assert(userId);
    row.status = 'deleted';
    row.updatedAt = now.toISOString();
    await this.db.saveTopic(row);
  }

  async createReply(userId: string, topicId: string, body: string, now = new Date(), parentReplyId?: string) {
    await this.named(userId);
    const topic = await this.db.findTopic(topicId);
    if (!topic || topic.status !== 'visible') {
      throw new ApiError(404, 'forum_not_found', 'Konu bulunamadı.');
    }
    const placed = await this.placeReply(userId, topicId, parentReplyId);
    const text = must(prepareForumBody(body));
    this.writes.assert(userId);
    const stamp = now.toISOString();
    const row = await this.db.insertReply({
      id: randomUUID(),
      topicId,
      authorUserId: userId,
      parentReplyId: placed.parentReplyId,
      targetUserId: placed.targetUserId,
      targetNickname: placed.targetNickname,
      body: text.body,
      status: 'visible',
      likeCount: 0,
      createdAt: stamp,
      updatedAt: stamp,
    });
    await this.refreshTopic(topic);
    try {
      await this.notices?.onReply({
        replyId: row.id,
        topicId,
        authorUserId: userId,
        topicAuthorUserId: topic.authorUserId,
        parentAuthorUserId: placed.targetUserId,
        body: text.body,
      });
    } catch {
      // Bildirim kaydı yanıtı geri almaz.
    }
    return presentReply(this.db, row, userId);
  }

  async updateReply(userId: string, id: string, body: string, now = new Date()) {
    await this.named(userId);
    const row = await this.ownedReply(userId, id);
    row.body = must(prepareForumBody(body)).body;
    row.updatedAt = now.toISOString();
    this.writes.assert(userId);
    await this.db.saveReply(row);
    return presentReply(this.db, row, userId);
  }

  async deleteReply(userId: string, id: string, now = new Date()) {
    await this.named(userId);
    this.writes.assert(userId);
    const row = await this.ownedReply(userId, id);
    row.status = 'deleted';
    row.updatedAt = now.toISOString();
    await this.db.saveReply(row);
    const topic = await this.db.findTopic(row.topicId);
    if (topic) {
      await this.refreshTopic(topic);
    }
  }

  async like(userId: string, targetType: ForumTargetType, targetId: string) {
    await this.named(userId);
    this.writes.assert(userId);
    const target = await this.likeable(userId, targetType, targetId);
    const added = await this.db.insertLike(randomUUID(), userId, targetType, targetId);
    if (added) {
      target.likeCount += 1;
      await this.saveTarget(targetType, target);
      const topicId = targetType === 'topic' ? target.id : (target as ForumReplyRow).topicId;
      try {
        await this.notices?.onLike({
          actorUserId: userId,
          ownerUserId: target.authorUserId,
          targetType,
          targetId,
          topicId,
          likeCount: target.likeCount,
        });
      } catch {
        // Bildirim kaydı beğeniyi geri almaz.
      }
    }
    return { liked: true, likeCount: target.likeCount };
  }

  async unlike(userId: string, targetType: ForumTargetType, targetId: string) {
    await this.named(userId);
    this.writes.assert(userId);
    const target = await this.likeable(userId, targetType, targetId);
    const removed = await this.db.deleteLike(userId, targetType, targetId);
    if (removed) {
      target.likeCount = Math.max(0, target.likeCount - 1);
      await this.saveTarget(targetType, target);
    }
    return { liked: false, likeCount: target.likeCount };
  }

  async report(userId: string, targetType: ForumTargetType, targetId: string, reason: string, note: string | undefined) {
    await this.named(userId);
    await this.likeable(userId, targetType, targetId);
    if (await this.db.findReport(userId, targetType, targetId)) {
      throw new ApiError(409, 'forum_report', 'Bu içerik zaten şikâyet edildi.');
    }
    const trimmed = note?.trim() ?? '';
    if (trimmed.length > 280) {
      throw new ApiError(400, 'forum_note', 'Şikâyet notu en fazla 280 karakter olabilir.');
    }
    this.writes.assert(userId);
    await this.db.insertReport({
      id: randomUUID(),
      reporterUserId: userId,
      targetType,
      targetId,
      reason,
      note: trimmed || null,
      status: 'open',
      createdAt: new Date().toISOString(),
    });
    return { status: 'open' as const };
  }

  async follow(userId: string, topicId: string) {
    await this.member(userId);
    await this.followable(topicId);
    const result = await this.db.follow({
      id: randomUUID(),
      userId,
      topicId,
      createdAt: new Date().toISOString(),
    });
    if (result === 'created') {
      await this.db.audit({ actorId: userId, action: 'forum_topic_followed', targetType: 'forum_topic', targetId: topicId, note: 'followed' });
    }
    return { following: true };
  }

  async unfollow(userId: string, topicId: string) {
    await this.member(userId);
    const removed = await this.db.unfollow(userId, topicId);
    if (removed) {
      await this.db.audit({ actorId: userId, action: 'forum_topic_unfollowed', targetType: 'forum_topic', targetId: topicId, note: 'unfollowed' });
    }
    return { following: false };
  }

  async followStatus(userId: string, topicId: string) {
    await this.member(userId);
    await this.followable(topicId);
    return { following: await this.db.hasFollow(userId, topicId) };
  }

  async following(userId: string, page = 1, limit = FORUM_PAGE_MAX, q?: string) {
    await this.member(userId);
    const size = cap(limit);
    const listed = await this.db.listFollowing(userId, { q: searchTerm(q), page, limit: size });
    return { items: await presentTopics(this.db, listed.rows, userId, false), page, limit: size, hasMore: listed.hasMore };
  }

  async summary(userId: string) {
    await this.member(userId);
    const [counts, profile, notices] = await Promise.all([
      this.db.mineCounts(userId),
      this.db.findProfile(userId),
      this.db.unreadForumNotices(userId),
    ]);
    return {
      nickname: profile?.nickname ?? null,
      topicCount: counts.topics,
      replyCount: counts.replies,
      unreadReplyCount: forumUnreadMarks(notices).replyCount,
    };
  }

  async myTopics(userId: string, page = 1, limit = FORUM_PAGE_MAX) {
    await this.member(userId);
    const size = cap(limit);
    const listed = await this.db.listTopics({ authorUserId: userId, publicOnly: false, page, limit: size });
    const marks = new Set(forumUnreadMarks(await this.db.unreadForumNotices(userId)).topicIds);
    const items = await presentTopics(this.db, listed.rows.filter((row) => row.status !== 'deleted'), userId, false);
    return { items: items.map((item) => ({ ...item, unread: marks.has(item.id) })), page, limit: size, hasMore: listed.hasMore };
  }

  async myComments(userId: string, page = 1, limit = FORUM_PAGE_MAX) {
    await this.member(userId);
    const size = cap(limit);
    const listed = await this.db.listOwnReplies(userId, page, size);
    const briefs = await this.db.topicBriefs(listed.rows.map((row) => row.topicId));
    const items = await presentReplies(this.db, listed.rows, userId);
    return {
      items: items.map((item) => ({
        ...item,
        topicTitle: briefs.get(item.topicId)?.title ?? '',
        topicStatus: briefs.get(item.topicId)?.status ?? 'deleted',
      })),
      page,
      limit: size,
      hasMore: listed.hasMore,
    };
  }

  async directReplies(userId: string, page = 1, limit = FORUM_PAGE_MAX) {
    await this.member(userId);
    const size = cap(limit);
    const listed = await this.db.listDirectReplies(userId, page, size);
    const unread = new Set(forumUnreadMarks(await this.db.unreadForumNotices(userId)).directReplyIds);
    const visible = listed.rows;
    const items = await presentReplies(this.db, visible, userId);
    return {
      items: items.map((item) => {
        const source = visible.find((row) => row.id === item.id);
        const hidden = source?.status === 'hidden';
        return {
          ...item,
          body: hidden ? '' : item.body,
          status: hidden ? 'hidden' : item.status,
          topicTitle: source?.topicTitle ?? '',
          read: !unread.has(item.id),
        };
      }),
      page,
      limit: size,
      hasMore: listed.hasMore,
    };
  }

  async myFollowing(userId: string, page = 1, limit = FORUM_PAGE_MAX) {
    await this.member(userId);
    const size = cap(limit);
    const listed = await this.db.listFollowing(userId, { page, limit: size });
    const unread = new Set(forumUnreadMarks(await this.db.unreadForumNotices(userId)).followedTopicIds);
    const items = await presentTopics(this.db, listed.rows, userId, false);
    return { items: items.map((item) => ({ ...item, unread: unread.has(item.id) })), page, limit: size, hasMore: listed.hasMore };
  }

  async me(userId: string, page = 1, limit = FORUM_PAGE_MAX) {
    await this.member(userId);
    const size = cap(limit);
    const profile = await this.db.findProfile(userId);
    const topics = await this.db.listTopics({ authorUserId: userId, publicOnly: false, page, limit: size });
    const replies = await this.db.listOwnReplies(userId, page, size);
    return {
      nickname: profile?.nickname ?? null,
      topics: await presentTopics(this.db, topics.rows.filter((row) => row.status !== 'deleted'), userId, true),
      replies: await presentReplies(this.db, replies.rows.filter((row) => row.status !== 'deleted'), userId),
    };
  }

  async saveNickname(userId: string, nickname: string) {
    await this.member(userId);
    const prepared = must(prepareForumNickname(nickname));
    this.writes.assert(userId);
    const taken = await this.db.findProfileByKey(prepared.nicknameKey);
    if (taken && taken.userId !== userId) {
      throw new ApiError(409, 'forum_nickname', 'Bu rumuz kullanılıyor.');
    }
    const saved = await this.db.saveProfile({ userId, nickname: prepared.nickname, nicknameKey: prepared.nicknameKey });
    return { nickname: saved.nickname };
  }

  private async visibleReplies(topicId: string, userId: string, page: number, limit: number, scope?: ReplyListScope) {
    const listed = await this.db.listReplies(topicId, page, limit, scope);
    const rows = scope
      ? listed.rows
      : listed.rows.filter((row) => row.status === 'visible' || (row.status === 'hidden' && row.authorUserId === userId));
    return { items: await presentReplies(this.db, rows, userId), page, limit, hasMore: listed.hasMore };
  }

  private async replyScope(
    topicId: string,
    viewerId: string,
    options?: { roots?: boolean; parentReplyId?: string },
  ): Promise<ReplyListScope | undefined> {
    if (options?.parentReplyId) {
      const parent = await this.db.findReply(options.parentReplyId);
      if (!parent || parent.topicId !== topicId) {
        throw new ApiError(404, 'forum_not_found', 'Yanıt bulunamadı.');
      }
      if (parent.status === 'hidden' && parent.authorUserId !== viewerId) {
        throw new ApiError(404, 'forum_not_found', 'Yanıt bulunamadı.');
      }
      return { kind: 'children', parentReplyId: parent.parentReplyId ?? parent.id, viewerId };
    }
    if (options?.roots) return { kind: 'roots', viewerId };
    return undefined;
  }

  private async placeReply(userId: string, topicId: string, parentReplyId?: string) {
    if (!parentReplyId) {
      return { parentReplyId: null, targetUserId: null, targetNickname: null };
    }
    const parent = await this.db.findReply(parentReplyId);
    if (!parent || parent.topicId !== topicId || parent.status === 'deleted' || (parent.status === 'hidden' && parent.authorUserId !== userId)) {
      throw new ApiError(404, 'forum_not_found', 'Yanıt bulunamadı.');
    }
    const names = await this.db.nicknames([parent.authorUserId]);
    return {
      parentReplyId: parent.parentReplyId ?? parent.id,
      targetUserId: parent.authorUserId,
      targetNickname: names.get(parent.authorUserId) ?? 'Üye',
    };
  }

  private async focusReply(topicId: string, viewerId: string, replyId?: string) {
    if (!replyId) return null;
    const row = await this.db.findReply(replyId);
    if (!row || row.topicId !== topicId || row.status === 'deleted') return null;
    if (row.status === 'hidden' && row.authorUserId !== viewerId) return null;
    return presentReply(this.db, row, viewerId);
  }

  private async refreshTopic(topic: ForumTopicRow) {
    const stats = await this.db.visibleReplyStats(topic.id);
    topic.replyCount = stats.count;
    topic.lastActivityAt = stats.latestAt && stats.latestAt > topic.createdAt ? stats.latestAt : topic.createdAt;
    await this.db.saveTopic(topic);
  }

  private async followable(id: string) {
    const row = await this.db.findTopic(id);
    if (!row || row.status !== 'visible') {
      throw new ApiError(404, 'forum_not_found', 'Konu bulunamadı.');
    }
    return row;
  }

  private async visibleTopic(id: string, userId: string) {
    const row = await this.db.findTopic(id);
    if (!row || row.status === 'deleted' || (row.status === 'hidden' && row.authorUserId !== userId)) {
      throw new ApiError(404, 'forum_not_found', 'Konu bulunamadı.');
    }
    return row;
  }

  private async ownedTopic(userId: string, id: string) {
    const row = await this.db.findTopic(id);
    if (!row || row.authorUserId !== userId || row.status === 'deleted') {
      throw new ApiError(404, 'forum_not_found', 'Konu bulunamadı.');
    }
    return row;
  }

  private async ownedReply(userId: string, id: string) {
    const row = await this.db.findReply(id);
    if (!row || row.authorUserId !== userId || row.status === 'deleted') {
      throw new ApiError(404, 'forum_not_found', 'Yanıt bulunamadı.');
    }
    return row;
  }

  private async likeable(userId: string, targetType: ForumTargetType, targetId: string) {
    if (targetType === 'topic') {
      return this.visibleTopic(targetId, userId);
    }
    const reply = await this.db.findReply(targetId);
    if (!reply || reply.status === 'deleted' || (reply.status === 'hidden' && reply.authorUserId !== userId)) {
      throw new ApiError(404, 'forum_not_found', 'Yanıt bulunamadı.');
    }
    await this.visibleTopic(reply.topicId, userId);
    return reply;
  }

  private async saveTarget(targetType: ForumTargetType, target: ForumTopicRow | ForumReplyRow) {
    if (targetType === 'topic') {
      await this.db.saveTopic(target as ForumTopicRow);
      return;
    }
    await this.db.saveReply(target as ForumReplyRow);
  }

  private async reader(userId: string | null) {
    if (!userId) {
      return null;
    }
    const account = await this.db.account(userId);
    if (!account) {
      throw new ApiError(401, 'unauthorized', 'Oturum bulunamadı.');
    }
    return account;
  }

  private async member(userId: string) {
    const account = await this.db.account(userId);
    if (!account) {
      throw new ApiError(401, 'unauthorized', 'Oturum bulunamadı.');
    }
    if (account.status === 'guest' || !account.email) {
      throw new ApiError(403, 'forum_account', 'Yazmak için hesap gerekir. Okuma misafir oturumuyla sürebilir.');
    }
  }

  private async named(userId: string) {
    await this.member(userId);
    if (!(await this.db.findProfile(userId))) {
      throw new ApiError(403, 'forum_nickname', 'Yazmadan önce bir rumuz belirle.');
    }
  }
}

function searchTerm(q: string | undefined) {
  const term = q?.trim() ?? '';
  if (!term) {
    return undefined;
  }
  if (term.length < 2) {
    throw new ApiError(400, 'forum_query', 'Arama en az 2 karakter olmalı.');
  }
  if (term.length > 80) {
    throw new ApiError(400, 'forum_query', 'Arama en fazla 80 karakter olabilir.');
  }
  return term;
}

function cap(limit: number): number {
  if (!Number.isInteger(limit) || limit < 1) {
    return FORUM_PAGE_MAX;
  }
  return Math.min(limit, FORUM_PAGE_MAX);
}

function must<T extends { ok: boolean }>(result: T): Extract<T, { ok: true }> {
  if (!result.ok) {
    const failed = result as unknown as { code: string; message: string };
    throw new ApiError(400, failed.code, failed.message);
  }
  return result as Extract<T, { ok: true }>;
}
