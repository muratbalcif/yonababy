export const FORUM_DB = Symbol('FORUM_DB');

export type ForumAccount = { status: string; email: string | null };

export type ForumCategoryRow = {
  id: string;
  slug: string;
  name: string;
  description: string | null;
  sortOrder: number;
  active: boolean;
};

export type ForumProfileRow = {
  userId: string;
  nickname: string;
  nicknameKey: string;
};

export type ForumTopicRow = {
  id: string;
  categoryId: string;
  authorUserId: string;
  title: string;
  body: string;
  status: string;
  replyCount: number;
  likeCount: number;
  pinned: boolean;
  resolved: boolean;
  lastActivityAt: string;
  createdAt: string;
  updatedAt: string;
};

export type ForumReplyRow = {
  id: string;
  topicId: string;
  authorUserId: string;
  parentReplyId: string | null;
  targetUserId: string | null;
  targetNickname: string | null;
  body: string;
  status: string;
  likeCount: number;
  createdAt: string;
  updatedAt: string;
};

export type ReplyListScope =
  | { kind: 'roots'; viewerId: string }
  | { kind: 'children'; parentReplyId: string; viewerId: string };

export type ForumReportRow = {
  id: string;
  reporterUserId: string;
  targetType: string;
  targetId: string;
  reason: string;
  note: string | null;
  status: string;
  createdAt: string;
};

export type ForumSort = 'latest' | 'popular';

export type ForumTopicQuery = {
  categoryId?: string;
  authorUserId?: string;
  status?: string;
  publicOnly: boolean;
  q?: string;
  sort?: ForumSort;
  page: number;
  limit: number;
};

export type ForumFollowRow = {
  id: string;
  userId: string;
  topicId: string;
  createdAt: string;
};

export type ForumFollowQuery = {
  q?: string;
  page: number;
  limit: number;
};

export function compareForumTopics(left: ForumTopicRow, right: ForumTopicRow, sort: ForumSort, pinFirst: boolean) {
  if (pinFirst && left.pinned !== right.pinned) {
    return left.pinned ? -1 : 1;
  }
  if (sort === 'popular') {
    if (left.replyCount !== right.replyCount) {
      return right.replyCount - left.replyCount;
    }
    if (left.likeCount !== right.likeCount) {
      return right.likeCount - left.likeCount;
    }
  }
  const activity = right.lastActivityAt.localeCompare(left.lastActivityAt);
  if (activity !== 0) {
    return activity;
  }
  return right.id.localeCompare(left.id);
}

export function forumTextMatches(row: Pick<ForumTopicRow, 'title' | 'body'>, q: string | undefined) {
  const needle = q?.trim().toLocaleLowerCase('tr-TR') ?? '';
  if (!needle) {
    return true;
  }
  return row.title.toLocaleLowerCase('tr-TR').includes(needle) || row.body.toLocaleLowerCase('tr-TR').includes(needle);
}

export type ForumAccess = {
  direct: readonly string[];
  roleKeys: readonly string[];
  granted: readonly string[];
};

export type ForumCounts = {
  openReports: number;
  hiddenTopics: number;
  hiddenReplies: number;
  categories: number;
};

export type AdminCatalogQuery = {
  id?: string;
  q?: string;
  categoryId?: string;
  status?: string;
  reportedOnly?: boolean;
  createdFrom?: string;
  page: number;
  limit: number;
};

export type AdminCatalogItem = {
  id: string;
  title: string;
  body: string;
  status: string;
  pinned: boolean;
  resolved: boolean;
  category: { id: string; name: string };
  author: { nickname: string; editorial: boolean };
  replyCount: number;
  likeCount: number;
  reportCount: number;
  lastReplyAt: string | null;
  createdAt: string;
  updatedAt: string;
};

export type AdminReplyItem = {
  id: string;
  body: string;
  status: string;
  author: { nickname: string; editorial: boolean };
  likeCount: number;
  reportCount: number;
  createdAt: string;
  updatedAt: string;
};

export type AdminBoard = {
  topics: number;
  replies: number;
  todayTopics: number;
  openReports: number;
};

export interface ForumDb {
  account(userId: string): Promise<ForumAccount | null>;
  permissions(userId: string): Promise<string[]>;
  access(userId: string): Promise<ForumAccess>;
  counts(): Promise<ForumCounts>;
  adminBoard(todayStart: string): Promise<AdminBoard>;
  listAdminTopics(query: AdminCatalogQuery): Promise<{ rows: AdminCatalogItem[]; hasMore: boolean }>;
  listAdminReplies(topicId: string, page: number, limit: number, statuses: string[]): Promise<{ rows: AdminReplyItem[]; hasMore: boolean }>;
  listTargetReports(targetType: string, targetId: string): Promise<ForumReportRow[]>;
  listCategories(activeOnly: boolean): Promise<ForumCategoryRow[]>;
  findCategory(id: string): Promise<ForumCategoryRow | null>;
  insertCategory(row: ForumCategoryRow): Promise<ForumCategoryRow>;
  updateCategory(id: string, patch: Partial<Pick<ForumCategoryRow, 'name' | 'description' | 'sortOrder' | 'active'>>): Promise<ForumCategoryRow | null>;
  findProfile(userId: string): Promise<ForumProfileRow | null>;
  findProfileByKey(nicknameKey: string): Promise<ForumProfileRow | null>;
  saveProfile(row: ForumProfileRow): Promise<ForumProfileRow>;
  nicknames(userIds: string[]): Promise<Map<string, string>>;
  listTopics(query: ForumTopicQuery): Promise<{ rows: ForumTopicRow[]; hasMore: boolean }>;
  visibleTopicCounts(): Promise<Map<string, number>>;
  followedTopicIds(userId: string, topicIds: string[]): Promise<Set<string>>;
  hasFollow(userId: string, topicId: string): Promise<boolean>;
  follow(row: ForumFollowRow): Promise<'created' | 'exists'>;
  unfollow(userId: string, topicId: string): Promise<boolean>;
  listFollowing(userId: string, query: ForumFollowQuery): Promise<{ rows: ForumTopicRow[]; hasMore: boolean }>;
  findTopic(id: string): Promise<ForumTopicRow | null>;
  insertTopic(row: ForumTopicRow): Promise<ForumTopicRow>;
  saveTopic(row: ForumTopicRow): Promise<ForumTopicRow>;
  listReplies(topicId: string, page: number, limit: number, scope?: ReplyListScope): Promise<{ rows: ForumReplyRow[]; hasMore: boolean }>;
  childCounts(parentIds: string[], viewerId: string): Promise<Map<string, number>>;
  likedIds(userId: string, targetType: string, targetIds: string[]): Promise<Set<string>>;
  listOwnReplies(authorUserId: string, page: number, limit: number): Promise<{ rows: ForumReplyRow[]; hasMore: boolean }>;
  mineCounts(userId: string): Promise<{ topics: number; replies: number }>;
  listDirectReplies(userId: string, page: number, limit: number): Promise<{ rows: Array<ForumReplyRow & { topicTitle: string; topicStatus: string }>; hasMore: boolean }>;
  topicBriefs(ids: string[]): Promise<Map<string, { title: string; status: string }>>;
  unreadForumNotices(userId: string): Promise<Array<{ type: string; referenceId: string; deepLink: string }>>;
  markForumTopicRead(userId: string, topicId: string): Promise<void>;
  findReply(id: string): Promise<ForumReplyRow | null>;
  insertReply(row: ForumReplyRow): Promise<ForumReplyRow>;
  saveReply(row: ForumReplyRow): Promise<ForumReplyRow>;
  visibleReplyStats(topicId: string): Promise<{ count: number; latestAt: string | null }>;
  hasLike(userId: string, targetType: string, targetId: string): Promise<boolean>;
  insertLike(id: string, userId: string, targetType: string, targetId: string): Promise<boolean>;
  deleteLike(userId: string, targetType: string, targetId: string): Promise<boolean>;
  findReport(reporterUserId: string, targetType: string, targetId: string): Promise<ForumReportRow | null>;
  findReportById(id: string): Promise<ForumReportRow | null>;
  insertReport(row: ForumReportRow): Promise<ForumReportRow>;
  saveReport(row: ForumReportRow): Promise<ForumReportRow>;
  /** Silinen içeriğin bekleyen şikâyetlerini kapatır. Konuda o konunun yorumlarına ait şikâyetler de kapanır. */
  resolveTargetReports(targetType: 'topic' | 'reply', targetId: string): Promise<number>;
  listReports(page: number, limit: number): Promise<{ rows: ForumReportRow[]; hasMore: boolean }>;
  listRepliesByStatus(status: string, page: number, limit: number): Promise<{ rows: ForumReplyRow[]; hasMore: boolean }>;
  listAudits(prefix: string): Promise<Array<{ actorId: string; action: string; targetType: string; targetId: string; note: string; createdAt: string }>>;
  audit(entry: { actorId: string; action: string; targetType: string; targetId: string; note: string }): Promise<void>;
}
