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
  lastActivityAt: string;
  createdAt: string;
  updatedAt: string;
};

export type ForumReplyRow = {
  id: string;
  topicId: string;
  authorUserId: string;
  body: string;
  status: string;
  likeCount: number;
  createdAt: string;
  updatedAt: string;
};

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

export type ForumTopicQuery = {
  categoryId?: string;
  authorUserId?: string;
  status?: string;
  publicOnly: boolean;
  page: number;
  limit: number;
};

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

export interface ForumDb {
  account(userId: string): Promise<ForumAccount | null>;
  permissions(userId: string): Promise<string[]>;
  access(userId: string): Promise<ForumAccess>;
  counts(): Promise<ForumCounts>;
  listCategories(activeOnly: boolean): Promise<ForumCategoryRow[]>;
  findCategory(id: string): Promise<ForumCategoryRow | null>;
  insertCategory(row: ForumCategoryRow): Promise<ForumCategoryRow>;
  updateCategory(id: string, patch: Partial<Pick<ForumCategoryRow, 'name' | 'description' | 'sortOrder' | 'active'>>): Promise<ForumCategoryRow | null>;
  findProfile(userId: string): Promise<ForumProfileRow | null>;
  findProfileByKey(nicknameKey: string): Promise<ForumProfileRow | null>;
  saveProfile(row: ForumProfileRow): Promise<ForumProfileRow>;
  nicknames(userIds: string[]): Promise<Map<string, string>>;
  listTopics(query: ForumTopicQuery): Promise<{ rows: ForumTopicRow[]; hasMore: boolean }>;
  findTopic(id: string): Promise<ForumTopicRow | null>;
  insertTopic(row: ForumTopicRow): Promise<ForumTopicRow>;
  saveTopic(row: ForumTopicRow): Promise<ForumTopicRow>;
  listReplies(topicId: string, page: number, limit: number): Promise<{ rows: ForumReplyRow[]; hasMore: boolean }>;
  listOwnReplies(authorUserId: string, page: number, limit: number): Promise<{ rows: ForumReplyRow[]; hasMore: boolean }>;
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
  listReports(page: number, limit: number): Promise<{ rows: ForumReportRow[]; hasMore: boolean }>;
  listRepliesByStatus(status: string, page: number, limit: number): Promise<{ rows: ForumReplyRow[]; hasMore: boolean }>;
  listAudits(prefix: string): Promise<Array<{ actorId: string; action: string; targetType: string; targetId: string; note: string; createdAt: string }>>;
  audit(entry: { actorId: string; action: string; targetType: string; targetId: string; note: string }): Promise<void>;
}
