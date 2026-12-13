import {
  compareForumTopics,
  forumTextMatches,
  type AdminBoard,
  type AdminCatalogItem,
  type AdminCatalogQuery,
  type AdminReplyItem,
  type ForumAccount,
  type ForumCategoryRow,
  type ForumDb,
  type ForumFollowQuery,
  type ForumFollowRow,
  type ForumProfileRow,
  type ForumReplyRow,
  type ReplyListScope,
  type ForumReportRow,
  type ForumTopicQuery,
  type ForumTopicRow,
} from './forum.db.js';
import { isEditorialUser } from './forum-editorial.js';

function page<T>(rows: T[], pageNo: number, limit: number) {
  const start = (pageNo - 1) * limit;
  const slice = rows.slice(start, start + limit + 1);
  return { rows: slice.slice(0, limit), hasMore: slice.length > limit };
}

export class MemoryForumDb implements ForumDb {
  accounts = new Map<string, ForumAccount>();
  grants = new Map<string, string[]>();
  roleKeys = new Map<string, string[]>();
  roleGrants = new Map<string, string[]>();
  categories: ForumCategoryRow[] = [];
  profiles: ForumProfileRow[] = [];
  topics: ForumTopicRow[] = [];
  replies: ForumReplyRow[] = [];
  likes: Array<{ userId: string; targetType: string; targetId: string }> = [];
  follows: ForumFollowRow[] = [];
  reports: ForumReportRow[] = [];
  notices: Array<{ userId: string; type: string; referenceId: string; deepLink: string; isRead: boolean }> = [];
  audits: Array<{ actorId: string; action: string; targetType: string; targetId: string; note: string; createdAt: string }> = [];

  async account(userId: string) {
    return this.accounts.get(userId) ?? null;
  }

  async permissions(userId: string) {
    return this.grants.get(userId) ?? [];
  }

  async access(userId: string) {
    const keys = this.roleKeys.get(userId) ?? [];
    return {
      direct: this.grants.get(userId) ?? [],
      roleKeys: keys,
      granted: keys.flatMap((key) => this.roleGrants.get(key) ?? []),
    };
  }

  async counts() {
    return {
      openReports: this.reports.filter((row) => row.status === 'open' || row.status === 'in_review').length,
      hiddenTopics: this.topics.filter((row) => row.status === 'hidden').length,
      hiddenReplies: this.replies.filter((row) => row.status === 'hidden').length,
      categories: this.categories.length,
    };
  }

  async adminBoard(todayStart: string): Promise<AdminBoard> {
    const topics = this.topics.filter((row) => row.status === 'visible' || row.status === 'hidden');
    return {
      topics: topics.length,
      replies: this.replies.filter((row) => row.status === 'visible').length,
      todayTopics: topics.filter((row) => row.createdAt >= todayStart).length,
      openReports: this.openReports().length,
    };
  }

  async listAdminTopics(query: AdminCatalogQuery) {
    const reported = this.reportedTopicIds();
    const rows = this.topics
      .filter((row) => !query.id || row.id === query.id)
      .filter((row) => (query.status ? row.status === query.status : row.status !== 'deleted'))
      .filter((row) => !query.categoryId || row.categoryId === query.categoryId)
      .filter((row) => !query.createdFrom || row.createdAt >= query.createdFrom)
      .filter((row) => !query.reportedOnly || reported.has(row.id))
      .filter((row) => forumTextMatches(row, query.q))
      .sort((left, right) => compareForumTopics(left, right, 'latest', false));
    const listed = page(rows, query.page, query.limit);
    return {
      rows: listed.rows.map((row) => this.toAdminTopic(row)),
      hasMore: listed.hasMore,
    };
  }

  async listAdminReplies(topicId: string, pageNo: number, limit: number, statuses: string[]) {
    const allowed = new Set(statuses);
    const rows = this.replies
      .filter((row) => row.topicId === topicId && allowed.has(row.status))
      .sort((left, right) => left.createdAt.localeCompare(right.createdAt) || left.id.localeCompare(right.id));
    const listed = page(rows, pageNo, limit);
    const names = await this.nicknames(listed.rows.map((row) => row.authorUserId));
    return {
      rows: listed.rows.map((row) => this.toAdminReply(row, names.get(row.authorUserId) ?? 'Üye')),
      hasMore: listed.hasMore,
    };
  }

  async listTargetReports(targetType: string, targetId: string) {
    return this.reports
      .filter((row) => row.targetType === targetType && row.targetId === targetId)
      .sort((left, right) => right.createdAt.localeCompare(left.createdAt));
  }

  async listCategories(activeOnly: boolean) {
    return this.categories
      .filter((row) => !activeOnly || row.active)
      .sort((left, right) => left.sortOrder - right.sortOrder || left.name.localeCompare(right.name));
  }

  async findCategory(id: string) {
    return this.categories.find((row) => row.id === id) ?? null;
  }

  async insertCategory(row: ForumCategoryRow) {
    if (this.categories.some((item) => item.slug === row.slug)) {
      throw new Error('duplicate');
    }
    this.categories.push(row);
    return row;
  }

  async updateCategory(id: string, patch: Partial<Pick<ForumCategoryRow, 'name' | 'description' | 'sortOrder' | 'active'>>) {
    const row = await this.findCategory(id);
    if (!row) {
      return null;
    }
    Object.assign(row, patch);
    return row;
  }

  async findProfile(userId: string) {
    return this.profiles.find((row) => row.userId === userId) ?? null;
  }

  async findProfileByKey(nicknameKey: string) {
    return this.profiles.find((row) => row.nicknameKey === nicknameKey) ?? null;
  }

  async saveProfile(row: ForumProfileRow) {
    const index = this.profiles.findIndex((item) => item.userId === row.userId);
    if (index >= 0) {
      this.profiles[index] = row;
    } else {
      this.profiles.push(row);
    }
    return row;
  }

  async nicknames(userIds: string[]) {
    const map = new Map<string, string>();
    for (const row of this.profiles) {
      if (userIds.includes(row.userId)) {
        map.set(row.userId, row.nickname);
      }
    }
    return map;
  }

  async listTopics(query: ForumTopicQuery) {
    const rows = this.topics
      .filter((row) => !query.categoryId || row.categoryId === query.categoryId)
      .filter((row) => !query.authorUserId || row.authorUserId === query.authorUserId)
      .filter((row) => (query.status ? row.status === query.status : !query.publicOnly || row.status === 'visible'))
      .filter((row) => forumTextMatches(row, query.q))
      .sort((left, right) => compareForumTopics(left, right, query.sort ?? 'latest', query.publicOnly));
    return page(rows, query.page, query.limit);
  }

  async visibleTopicCounts() {
    const counts = new Map<string, number>();
    for (const row of this.topics) {
      if (row.status !== 'visible') {
        continue;
      }
      counts.set(row.categoryId, (counts.get(row.categoryId) ?? 0) + 1);
    }
    return counts;
  }

  async followedTopicIds(userId: string, topicIds: string[]) {
    if (!userId || topicIds.length === 0) {
      return new Set<string>();
    }
    return new Set(this.follows.filter((row) => row.userId === userId && topicIds.includes(row.topicId)).map((row) => row.topicId));
  }

  async hasFollow(userId: string, topicId: string) {
    return this.follows.some((row) => row.userId === userId && row.topicId === topicId);
  }

  async follow(row: ForumFollowRow) {
    const existing = this.follows.some((item) => item.userId === row.userId && item.topicId === row.topicId);
    if (existing) {
      return 'exists' as const;
    }
    this.follows.push(row);
    return 'created' as const;
  }

  async unfollow(userId: string, topicId: string) {
    const before = this.follows.length;
    this.follows = this.follows.filter((row) => !(row.userId === userId && row.topicId === topicId));
    return this.follows.length !== before;
  }

  async listFollowing(userId: string, query: ForumFollowQuery) {
    const ids = new Set(this.follows.filter((row) => row.userId === userId).map((row) => row.topicId));
    const rows = this.topics
      .filter((row) => ids.has(row.id) && row.status === 'visible' && forumTextMatches(row, query.q))
      .sort((left, right) => compareForumTopics(left, right, 'latest', true));
    return page(rows, query.page, query.limit);
  }

  async findTopic(id: string) {
    return this.topics.find((row) => row.id === id) ?? null;
  }

  async insertTopic(row: ForumTopicRow) {
    this.topics.push(row);
    return row;
  }

  async saveTopic(row: ForumTopicRow) {
    const index = this.topics.findIndex((item) => item.id === row.id);
    if (index >= 0) {
      this.topics[index] = row;
    }
    return row;
  }

  async listReplies(topicId: string, pageNo: number, limit: number, scope?: ReplyListScope) {
    const rows = this.replies
      .filter((row) => row.topicId === topicId && matchesReplyScope(this.replies, row, scope))
      .sort((left, right) => left.createdAt.localeCompare(right.createdAt) || left.id.localeCompare(right.id));
    return page(rows, pageNo, limit);
  }

  async childCounts(parentIds: string[], viewerId: string) {
    const counts = new Map<string, number>();
    for (const row of this.replies) {
      if (!row.parentReplyId || !parentIds.includes(row.parentReplyId)) continue;
      if (!replyVisibleTo(row, viewerId)) continue;
      counts.set(row.parentReplyId, (counts.get(row.parentReplyId) ?? 0) + 1);
    }
    return counts;
  }

  async likedIds(userId: string, targetType: string, targetIds: string[]) {
    const wanted = new Set(targetIds);
    return new Set(
      this.likes
        .filter((row) => row.userId === userId && row.targetType === targetType && wanted.has(row.targetId))
        .map((row) => row.targetId),
    );
  }

  async listOwnReplies(authorUserId: string, pageNo: number, limit: number) {
    const rows = this.replies
      .filter((row) => row.authorUserId === authorUserId)
      .sort((left, right) => right.createdAt.localeCompare(left.createdAt) || right.id.localeCompare(left.id));
    return page(rows, pageNo, limit);
  }

  async mineCounts(userId: string) {
    return {
      topics: this.topics.filter((row) => row.authorUserId === userId && row.status !== 'deleted').length,
      replies: this.replies.filter((row) => row.authorUserId === userId && row.status !== 'deleted').length,
    };
  }

  async listDirectReplies(userId: string, pageNo: number, limit: number) {
    const rows = this.replies
      .filter((row) => {
        const topic = this.topics.find((item) => item.id === row.topicId);
        return row.targetUserId === userId && row.authorUserId !== userId && row.status !== 'deleted' && topic?.status !== 'deleted';
      })
      .sort((left, right) => right.createdAt.localeCompare(left.createdAt) || right.id.localeCompare(left.id))
      .map((row) => {
        const topic = this.topics.find((item) => item.id === row.topicId);
        return { ...row, topicTitle: topic?.title ?? '', topicStatus: topic?.status ?? 'deleted' };
      });
    return page(rows, pageNo, limit);
  }

  async topicBriefs(ids: string[]) {
    const wanted = new Set(ids);
    return new Map(
      this.topics.filter((row) => wanted.has(row.id)).map((row) => [row.id, { title: row.title, status: row.status }] as const),
    );
  }

  async unreadForumNotices(userId: string) {
    return this.notices
      .filter((row) => row.userId === userId && !row.isRead)
      .map((row) => ({ type: row.type, referenceId: row.referenceId, deepLink: row.deepLink }));
  }

  async markForumTopicRead(userId: string, topicId: string) {
    for (const row of this.notices) {
      if (row.userId === userId && !row.isRead && row.deepLink.includes(topicId)) row.isRead = true;
    }
  }

  async findReply(id: string) {
    return this.replies.find((row) => row.id === id) ?? null;
  }

  async insertReply(row: ForumReplyRow) {
    this.replies.push(row);
    return row;
  }

  async saveReply(row: ForumReplyRow) {
    const index = this.replies.findIndex((item) => item.id === row.id);
    if (index >= 0) {
      this.replies[index] = row;
    }
    return row;
  }

  async visibleReplyStats(topicId: string) {
    const visible = this.replies.filter((row) => row.topicId === topicId && row.status === 'visible');
    const latest = visible.map((row) => row.createdAt).sort().at(-1) ?? null;
    return { count: visible.length, latestAt: latest };
  }

  async hasLike(userId: string, targetType: string, targetId: string) {
    return this.likes.some((row) => row.userId === userId && row.targetType === targetType && row.targetId === targetId);
  }

  async insertLike(id: string, userId: string, targetType: string, targetId: string) {
    if (await this.hasLike(userId, targetType, targetId)) {
      return false;
    }
    this.likes.push({ userId, targetType, targetId });
    void id;
    return true;
  }

  async deleteLike(userId: string, targetType: string, targetId: string) {
    const before = this.likes.length;
    this.likes = this.likes.filter((row) => !(row.userId === userId && row.targetType === targetType && row.targetId === targetId));
    return this.likes.length !== before;
  }

  async findReport(reporterUserId: string, targetType: string, targetId: string) {
    return this.reports.find((row) => row.reporterUserId === reporterUserId && row.targetType === targetType && row.targetId === targetId) ?? null;
  }

  async findReportById(id: string) {
    return this.reports.find((row) => row.id === id) ?? null;
  }

  async insertReport(row: ForumReportRow) {
    this.reports.push(row);
    return row;
  }

  async saveReport(row: ForumReportRow) {
    const index = this.reports.findIndex((item) => item.id === row.id);
    if (index >= 0) {
      this.reports[index] = row;
    }
    return row;
  }

  async resolveTargetReports(targetType: 'topic' | 'reply', targetId: string) {
    const replyIds = targetType === 'topic'
      ? this.replies.filter((row) => row.topicId === targetId).map((row) => row.id)
      : [targetId];
    const rows = this.openReports().filter((row) => (
      row.targetType === 'reply' ? replyIds.includes(row.targetId) : targetType === 'topic' && row.targetId === targetId
    ));
    for (const row of rows) row.status = 'resolved';
    return rows.length;
  }

  async listRepliesByStatus(status: string, pageNo: number, limit: number) {
    const rows = this.replies
      .filter((row) => row.status === status)
      .sort((left, right) => right.createdAt.localeCompare(left.createdAt));
    return page(rows, pageNo, limit);
  }

  async listAudits(prefix: string) {
    return this.audits.filter((row) => row.action.startsWith(prefix));
  }

  async listReports(pageNo: number, limit: number) {
    const rows = [...this.reports].sort((left, right) => right.createdAt.localeCompare(left.createdAt));
    return page(rows, pageNo, limit);
  }

  async audit(entry: { actorId: string; action: string; targetType: string; targetId: string; note: string }) {
    this.audits.push({ ...entry, createdAt: new Date().toISOString() });
  }

  private openReports() {
    return this.reports.filter((row) => row.status === 'open' || row.status === 'in_review');
  }

  private reportedTopicIds() {
    const ids = new Set<string>();
    for (const report of this.openReports()) {
      if (report.targetType === 'topic') {
        ids.add(report.targetId);
      }
      if (report.targetType === 'reply') {
        const reply = this.replies.find((row) => row.id === report.targetId);
        if (reply) {
          ids.add(reply.topicId);
        }
      }
    }
    return ids;
  }

  private toAdminTopic(row: ForumTopicRow): AdminCatalogItem {
    const category = this.categories.find((item) => item.id === row.categoryId);
    const replyIds = new Set(this.replies.filter((reply) => reply.topicId === row.id).map((reply) => reply.id));
    const reportCount = this.openReports().filter((report) => (
      (report.targetType === 'topic' && report.targetId === row.id)
      || (report.targetType === 'reply' && replyIds.has(report.targetId))
    )).length;
    return {
      id: row.id,
      title: row.title,
      body: row.body,
      status: row.status,
      pinned: row.pinned,
      resolved: row.resolved,
      category: { id: row.categoryId, name: category?.name ?? 'Kategori' },
      author: {
        nickname: this.profiles.find((item) => item.userId === row.authorUserId)?.nickname ?? 'Üye',
        editorial: isEditorialUser(row.authorUserId),
      },
      replyCount: row.replyCount,
      likeCount: row.likeCount,
      reportCount,
      lastReplyAt: row.replyCount > 0 ? row.lastActivityAt : null,
      createdAt: row.createdAt,
      updatedAt: row.updatedAt,
    };
  }

  private toAdminReply(row: ForumReplyRow, nickname: string): AdminReplyItem {
    return {
      id: row.id,
      body: row.body,
      status: row.status,
      author: { nickname, editorial: isEditorialUser(row.authorUserId) },
      likeCount: row.likeCount,
      reportCount: this.openReports().filter((report) => report.targetType === 'reply' && report.targetId === row.id).length,
      createdAt: row.createdAt,
      updatedAt: row.updatedAt,
    };
  }
}

function replyVisibleTo(row: ForumReplyRow, viewerId: string) {
  return row.status === 'visible' || (row.status === 'hidden' && viewerId !== '' && row.authorUserId === viewerId);
}

function matchesReplyScope(rows: ForumReplyRow[], row: ForumReplyRow, scope?: ReplyListScope) {
  if (!scope) return true;
  if (scope.kind === 'children') {
    return row.parentReplyId === scope.parentReplyId && replyVisibleTo(row, scope.viewerId);
  }
  if (row.parentReplyId) return false;
  if (replyVisibleTo(row, scope.viewerId)) return true;
  if (row.status !== 'deleted') return false;
  return rows.some((child) => child.parentReplyId === row.id && child.topicId === row.topicId && replyVisibleTo(child, scope.viewerId));
}
