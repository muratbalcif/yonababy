import { Injectable } from '@nestjs/common';
import { loadAccess } from '../access/prisma-access.store.js';
import { Prisma } from '../generated/prisma/client.js';
import { PrismaService } from '../prisma/prisma.service.js';
import type {
  AdminBoard,
  AdminCatalogItem,
  AdminCatalogQuery,
  ForumCategoryRow,
  ForumDb,
  ForumFollowQuery,
  ForumFollowRow,
  ForumProfileRow,
  ForumReplyRow,
  ReplyListScope,
  ForumReportRow,
  ForumTopicQuery,
  ForumTopicRow,
} from './forum.db.js';
import { isEditorialUser } from './forum-editorial.js';

@Injectable()
export class PrismaForumDb implements ForumDb {
  constructor(private readonly prisma: PrismaService) {}

  async account(userId: string) {
    return this.prisma.user.findUnique({ where: { id: userId }, select: { status: true, email: true } });
  }

  async permissions(userId: string) {
    const rows = await this.prisma.staffPermission.findMany({ where: { userId } });
    return rows.map((row) => row.permission);
  }

  async access(userId: string) {
    return loadAccess(this.prisma, userId);
  }

  async counts() {
    const [openReports, hiddenTopics, hiddenReplies, categories] = await Promise.all([
      this.prisma.forumReport.count({ where: { status: { in: ['open', 'in_review'] } } }),
      this.prisma.forumTopic.count({ where: { status: 'hidden' } }),
      this.prisma.forumReply.count({ where: { status: 'hidden' } }),
      this.prisma.forumCategory.count(),
    ]);
    return { openReports, hiddenTopics, hiddenReplies, categories };
  }

  async adminBoard(todayStart: string): Promise<AdminBoard> {
    const start = new Date(todayStart);
    const open = { in: ['open', 'in_review'] };
    const listed = { in: ['visible', 'hidden'] };
    const [topics, replies, todayTopics, openReports] = await Promise.all([
      this.prisma.forumTopic.count({ where: { status: listed } }),
      this.prisma.forumReply.count({ where: { status: 'visible' } }),
      this.prisma.forumTopic.count({ where: { status: listed, createdAt: { gte: start } } }),
      this.prisma.forumReport.count({ where: { status: open } }),
    ]);
    return { topics, replies, todayTopics, openReports };
  }

  async listAdminTopics(query: AdminCatalogQuery) {
    const reportedIds = query.reportedOnly ? await this.reportedTopicIds() : null;
    if (reportedIds && reportedIds.length === 0) {
      return { rows: [], hasMore: false };
    }
    const term = query.q?.trim();
    const rows = await this.prisma.forumTopic.findMany({
      where: {
        status: query.status ?? { in: ['visible', 'hidden'] },
        categoryId: query.categoryId,
        createdAt: query.createdFrom ? { gte: new Date(query.createdFrom) } : undefined,
        id: query.id ?? (reportedIds ? { in: reportedIds } : undefined),
        OR: term
          ? [
              { title: { contains: term, mode: 'insensitive' } },
              { body: { contains: term, mode: 'insensitive' } },
            ]
          : undefined,
      },
      include: {
        category: { select: { id: true, name: true } },
        author: { select: { forumProfile: { select: { nickname: true } } } },
      },
      orderBy: [{ lastActivityAt: 'desc' }, { id: 'desc' }],
      skip: (query.page - 1) * query.limit,
      take: query.limit + 1,
    });
    const pageRows = rows.slice(0, query.limit);
    const counts = await this.topicReportCounts(pageRows.map((row) => row.id));
    return {
      rows: pageRows.map((row) => this.toAdminTopic(row, counts.get(row.id) ?? 0)),
      hasMore: rows.length > query.limit,
    };
  }

  async listAdminReplies(topicId: string, page: number, limit: number, statuses: string[]) {
    const rows = await this.prisma.forumReply.findMany({
      where: { topicId, status: { in: statuses } },
      include: { author: { select: { forumProfile: { select: { nickname: true } } } } },
      orderBy: [{ createdAt: 'asc' }, { id: 'asc' }],
      skip: (page - 1) * limit,
      take: limit + 1,
    });
    const pageRows = rows.slice(0, limit);
    const counts = await this.replyReportCounts(pageRows.map((row) => row.id));
    return {
      rows: pageRows.map((row) => ({
        id: row.id,
        body: row.body,
        status: row.status,
        author: { nickname: row.author.forumProfile?.nickname ?? 'Üye', editorial: isEditorialUser(row.authorUserId) },
        likeCount: row.likeCount,
        reportCount: counts.get(row.id) ?? 0,
        createdAt: row.createdAt.toISOString(),
        updatedAt: row.updatedAt.toISOString(),
      })),
      hasMore: rows.length > limit,
    };
  }

  async listTargetReports(targetType: string, targetId: string) {
    const rows = await this.prisma.forumReport.findMany({
      where: { targetType, targetId },
      orderBy: { createdAt: 'desc' },
      take: 50,
    });
    return rows.map(toReport);
  }

  async listCategories(activeOnly: boolean) {
    const rows = await this.prisma.forumCategory.findMany({
      where: activeOnly ? { active: true } : undefined,
      orderBy: [{ sortOrder: 'asc' }, { name: 'asc' }],
    });
    return rows.map(toCategory);
  }

  async findCategory(id: string) {
    const row = await this.prisma.forumCategory.findUnique({ where: { id } });
    return row ? toCategory(row) : null;
  }

  async insertCategory(row: ForumCategoryRow) {
    const created = await this.prisma.forumCategory.create({ data: row });
    return toCategory(created);
  }

  async updateCategory(id: string, patch: Partial<Pick<ForumCategoryRow, 'name' | 'description' | 'sortOrder' | 'active'>>) {
    try {
      const updated = await this.prisma.forumCategory.update({ where: { id }, data: defined(patch) });
      return toCategory(updated);
    } catch {
      return null;
    }
  }

  async findProfile(userId: string) {
    const row = await this.prisma.forumProfile.findUnique({ where: { userId } });
    return row ? { userId: row.userId, nickname: row.nickname, nicknameKey: row.nicknameKey } : null;
  }

  async findProfileByKey(nicknameKey: string) {
    const row = await this.prisma.forumProfile.findUnique({ where: { nicknameKey } });
    return row ? { userId: row.userId, nickname: row.nickname, nicknameKey: row.nicknameKey } : null;
  }

  async saveProfile(row: ForumProfileRow) {
    const saved = await this.prisma.forumProfile.upsert({
      where: { userId: row.userId },
      create: row,
      update: { nickname: row.nickname, nicknameKey: row.nicknameKey },
    });
    return { userId: saved.userId, nickname: saved.nickname, nicknameKey: saved.nicknameKey };
  }

  async nicknames(userIds: string[]) {
    const rows = await this.prisma.forumProfile.findMany({ where: { userId: { in: userIds } } });
    return new Map(rows.map((row) => [row.userId, row.nickname]));
  }

  async listTopics(query: ForumTopicQuery) {
    const term = query.q?.trim();
    if (term) {
      return this.searchTopics(query, term);
    }
    const where = {
      categoryId: query.categoryId,
      authorUserId: query.authorUserId,
      status: query.status ?? (query.publicOnly ? 'visible' : undefined),
    };
    const popular = query.sort === 'popular';
    const rows = await this.prisma.forumTopic.findMany({
      where,
      orderBy: [
        ...(query.publicOnly ? [{ pinned: 'desc' as const }] : []),
        ...(popular ? [{ replyCount: 'desc' as const }, { likeCount: 'desc' as const }] : []),
        { lastActivityAt: 'desc' },
        { id: 'desc' },
      ],
      skip: (query.page - 1) * query.limit,
      take: query.limit + 1,
    });
    return { rows: rows.slice(0, query.limit).map(toTopic), hasMore: rows.length > query.limit };
  }

  async visibleTopicCounts() {
    const rows = await this.prisma.forumTopic.groupBy({
      by: ['categoryId'],
      where: { status: 'visible' },
      _count: { _all: true },
    });
    return new Map(rows.map((row) => [row.categoryId, row._count._all]));
  }

  async followedTopicIds(userId: string, topicIds: string[]) {
    if (!userId || topicIds.length === 0) {
      return new Set<string>();
    }
    const rows = await this.prisma.forumTopicFollow.findMany({
      where: { userId, topicId: { in: topicIds } },
      select: { topicId: true },
    });
    return new Set(rows.map((row) => row.topicId));
  }

  async hasFollow(userId: string, topicId: string) {
    const row = await this.prisma.forumTopicFollow.findUnique({ where: { userId_topicId: { userId, topicId } } });
    return row !== null;
  }

  async follow(row: ForumFollowRow) {
    try {
      await this.prisma.forumTopicFollow.create({
        data: { id: row.id, userId: row.userId, topicId: row.topicId, createdAt: new Date(row.createdAt) },
      });
      return 'created' as const;
    } catch (error) {
      if (isUnique(error)) {
        return 'exists' as const;
      }
      throw error;
    }
  }

  async unfollow(userId: string, topicId: string) {
    const removed = await this.prisma.forumTopicFollow.deleteMany({ where: { userId, topicId } });
    return removed.count > 0;
  }

  async listFollowing(userId: string, query: ForumFollowQuery) {
    const term = query.q?.trim();
    if (term) {
      return this.searchFollowing(userId, query, term);
    }
    const rows = await this.prisma.forumTopicFollow.findMany({
      where: {
        userId,
        topic: { status: 'visible' },
      },
      include: { topic: true },
      orderBy: [{ topic: { pinned: 'desc' } }, { topic: { lastActivityAt: 'desc' } }, { topic: { id: 'desc' } }],
      skip: (query.page - 1) * query.limit,
      take: query.limit + 1,
    });
    return { rows: rows.slice(0, query.limit).map((row) => toTopic(row.topic)), hasMore: rows.length > query.limit };
  }

  private async searchTopics(query: ForumTopicQuery, term: string) {
    const status = query.status ?? (query.publicOnly ? 'visible' : undefined);
    const filters = [Prisma.sql`TRUE`];
    if (status) filters.push(Prisma.sql`status = ${status}`);
    if (query.categoryId) filters.push(Prisma.sql`"categoryId" = ${query.categoryId}::uuid`);
    if (query.authorUserId) filters.push(Prisma.sql`"authorUserId" = ${query.authorUserId}::uuid`);
    filters.push(Prisma.sql`(${foldedMatch(term)})`);
    const rows = await this.prisma.$queryRaw<TopicSql[]>`
      SELECT ${topicColumns}
      FROM "ForumTopic"
      WHERE ${Prisma.join(filters, ' AND ')}
      ORDER BY ${topicOrder(query.publicOnly, query.sort === 'popular')}
      OFFSET ${(query.page - 1) * query.limit}
      LIMIT ${query.limit + 1}
    `;
    return { rows: rows.slice(0, query.limit).map(toTopic), hasMore: rows.length > query.limit };
  }

  private async searchFollowing(userId: string, query: ForumFollowQuery, term: string) {
    const rows = await this.prisma.$queryRaw<TopicSql[]>`
      SELECT ${topicSelect('topic')}
      FROM "ForumTopicFollow" AS follow
      JOIN "ForumTopic" AS topic ON topic.id = follow."topicId"
      WHERE follow."userId" = ${userId}::uuid
        AND topic.status = 'visible'
        AND (${foldedMatch(term, 'topic')})
      ORDER BY topic.pinned DESC, topic."lastActivityAt" DESC, topic.id DESC
      OFFSET ${(query.page - 1) * query.limit}
      LIMIT ${query.limit + 1}
    `;
    return { rows: rows.slice(0, query.limit).map(toTopic), hasMore: rows.length > query.limit };
  }

  async findTopic(id: string) {
    const row = await this.prisma.forumTopic.findUnique({ where: { id } });
    return row ? toTopic(row) : null;
  }

  async insertTopic(row: ForumTopicRow) {
    const created = await this.prisma.forumTopic.create({ data: topicData(row) });
    return toTopic(created);
  }

  async saveTopic(row: ForumTopicRow) {
    const saved = await this.prisma.forumTopic.update({ where: { id: row.id }, data: topicData(row) });
    return toTopic(saved);
  }

  async listReplies(topicId: string, page: number, limit: number, scope?: ReplyListScope) {
    const rows = await this.prisma.forumReply.findMany({
      where: replyWhere(topicId, scope),
      orderBy: [{ createdAt: 'asc' }, { id: 'asc' }],
      skip: (page - 1) * limit,
      take: limit + 1,
    });
    return { rows: rows.slice(0, limit).map(toReply), hasMore: rows.length > limit };
  }

  async childCounts(parentIds: string[], viewerId: string) {
    const counts = new Map<string, number>();
    if (parentIds.length === 0) return counts;
    const rows = await this.prisma.forumReply.groupBy({
      by: ['parentReplyId'],
      where: {
        parentReplyId: { in: parentIds },
        OR: visibleOrOwn(viewerId),
      },
      _count: { _all: true },
    });
    for (const row of rows) {
      if (row.parentReplyId) counts.set(row.parentReplyId, row._count._all);
    }
    return counts;
  }

  async likedIds(userId: string, targetType: string, targetIds: string[]) {
    if (!userId || targetIds.length === 0) return new Set<string>();
    const rows = await this.prisma.forumLike.findMany({
      where: { userId, targetType, targetId: { in: targetIds } },
      select: { targetId: true },
    });
    return new Set(rows.map((row) => row.targetId));
  }

  async listOwnReplies(authorUserId: string, page: number, limit: number) {
    const rows = await this.prisma.forumReply.findMany({
      where: { authorUserId },
      orderBy: [{ createdAt: 'desc' }, { id: 'desc' }],
      skip: (page - 1) * limit,
      take: limit + 1,
    });
    return { rows: rows.slice(0, limit).map(toReply), hasMore: rows.length > limit };
  }

  async mineCounts(userId: string) {
    const [topics, replies] = await Promise.all([
      this.prisma.forumTopic.count({ where: { authorUserId: userId, status: { not: 'deleted' } } }),
      this.prisma.forumReply.count({ where: { authorUserId: userId, status: { not: 'deleted' } } }),
    ]);
    return { topics, replies };
  }

  async listDirectReplies(userId: string, page: number, limit: number) {
    const rows = await this.prisma.forumReply.findMany({
      where: { targetUserId: userId, authorUserId: { not: userId }, status: { not: 'deleted' }, topic: { status: { not: 'deleted' } } },
      include: { topic: { select: { title: true, status: true } } },
      orderBy: [{ createdAt: 'desc' }, { id: 'desc' }],
      skip: (page - 1) * limit,
      take: limit + 1,
    });
    return {
      rows: rows.slice(0, limit).map((row) => ({ ...toReply(row), topicTitle: row.topic.title, topicStatus: row.topic.status })),
      hasMore: rows.length > limit,
    };
  }

  async topicBriefs(ids: string[]) {
    if (ids.length === 0) return new Map<string, { title: string; status: string }>();
    const rows = await this.prisma.forumTopic.findMany({
      where: { id: { in: ids } },
      select: { id: true, title: true, status: true },
    });
    return new Map(rows.map((row) => [row.id, { title: row.title, status: row.status }] as const));
  }

  async unreadForumNotices(userId: string) {
    return this.prisma.notification.findMany({
      where: { userId, isRead: false, type: { in: ['FORUM_REPLY', 'FORUM_FOLLOWING'] } },
      select: { type: true, referenceId: true, deepLink: true },
      orderBy: { createdAt: 'desc' },
      take: 200,
    });
  }

  async markForumTopicRead(userId: string, topicId: string) {
    await this.prisma.notification.updateMany({
      where: {
        userId,
        isRead: false,
        type: { in: ['FORUM_REPLY', 'FORUM_FOLLOWING'] },
        deepLink: { contains: topicId },
      },
      data: { isRead: true, readAt: new Date() },
    });
  }

  async findReply(id: string) {
    const row = await this.prisma.forumReply.findUnique({ where: { id } });
    return row ? toReply(row) : null;
  }

  async insertReply(row: ForumReplyRow) {
    const created = await this.prisma.forumReply.create({ data: replyData(row) });
    return toReply(created);
  }

  async saveReply(row: ForumReplyRow) {
    const saved = await this.prisma.forumReply.update({ where: { id: row.id }, data: replyData(row) });
    return toReply(saved);
  }

  async visibleReplyStats(topicId: string) {
    const rows = await this.prisma.forumReply.findMany({
      where: { topicId, status: 'visible' },
      select: { createdAt: true },
      orderBy: { createdAt: 'desc' },
      take: 1,
    });
    const count = await this.prisma.forumReply.count({ where: { topicId, status: 'visible' } });
    return { count, latestAt: rows[0] ? rows[0].createdAt.toISOString() : null };
  }

  async hasLike(userId: string, targetType: string, targetId: string) {
    if (!userId) {
      return false;
    }
    const row = await this.prisma.forumLike.findUnique({ where: { userId_targetType_targetId: { userId, targetType, targetId } } });
    return Boolean(row);
  }

  async insertLike(id: string, userId: string, targetType: string, targetId: string) {
    try {
      await this.prisma.forumLike.create({ data: { id, userId, targetType, targetId } });
      return true;
    } catch (error) {
      if (isUnique(error)) {
        return false;
      }
      throw error;
    }
  }

  async deleteLike(userId: string, targetType: string, targetId: string) {
    const result = await this.prisma.forumLike.deleteMany({ where: { userId, targetType, targetId } });
    return result.count > 0;
  }

  async findReport(reporterUserId: string, targetType: string, targetId: string) {
    const row = await this.prisma.forumReport.findUnique({
      where: { reporterUserId_targetType_targetId: { reporterUserId, targetType, targetId } },
    });
    return row ? toReport(row) : null;
  }

  async insertReport(row: ForumReportRow) {
    const created = await this.prisma.forumReport.create({
      data: {
        id: row.id,
        reporterUserId: row.reporterUserId,
        targetType: row.targetType,
        targetId: row.targetId,
        reason: row.reason,
        note: row.note,
        status: row.status,
        createdAt: new Date(row.createdAt),
      },
    });
    return toReport(created);
  }

  async listReports(page: number, limit: number) {
    const rows = await this.prisma.forumReport.findMany({
      orderBy: { createdAt: 'desc' },
      skip: (page - 1) * limit,
      take: limit + 1,
    });
    return { rows: rows.slice(0, limit).map(toReport), hasMore: rows.length > limit };
  }

  async findReportById(id: string) {
    const row = await this.prisma.forumReport.findUnique({ where: { id } });
    return row ? toReport(row) : null;
  }

  async saveReport(row: ForumReportRow) {
    const saved = await this.prisma.forumReport.update({ where: { id: row.id }, data: { status: row.status } });
    return toReport(saved);
  }

  async resolveTargetReports(targetType: 'topic' | 'reply', targetId: string) {
    const replyIds = targetType === 'topic'
      ? (await this.prisma.forumReply.findMany({ where: { topicId: targetId }, select: { id: true } })).map((row) => row.id)
      : [targetId];
    const { count } = await this.prisma.forumReport.updateMany({
      where: {
        status: { in: ['open', 'in_review'] },
        OR: [
          { targetType: 'reply', targetId: { in: replyIds } },
          ...(targetType === 'topic' ? [{ targetType, targetId }] : []),
        ],
      },
      data: { status: 'resolved' },
    });
    return count;
  }

  async listRepliesByStatus(status: string, page: number, limit: number) {
    const rows = await this.prisma.forumReply.findMany({
      where: { status },
      orderBy: [{ createdAt: 'desc' }, { id: 'desc' }],
      skip: (page - 1) * limit,
      take: limit + 1,
    });
    return { rows: rows.slice(0, limit).map(toReply), hasMore: rows.length > limit };
  }

  async listAudits(prefix: string) {
    const rows = await this.prisma.auditLog.findMany({
      where: { action: { startsWith: prefix } },
      orderBy: { createdAt: 'desc' },
      take: 100,
    });
    return rows.map((row) => ({
      actorId: row.actorId,
      action: row.action,
      targetType: row.targetType ?? '',
      targetId: row.targetId ?? '',
      note: row.note ?? '',
      createdAt: row.createdAt.toISOString(),
    }));
  }

  async audit(entry: { actorId: string; action: string; targetType: string; targetId: string; note: string }) {
    await this.prisma.auditLog.create({ data: entry });
  }

  private async reportedTopicIds() {
    const rows = await this.prisma.$queryRaw<Array<{ id: string }>>`
      SELECT topic.id
      FROM "ForumTopic" AS topic
      WHERE topic.status IN ('visible', 'hidden')
        AND (
          EXISTS (
            SELECT 1 FROM "ForumReport" AS report
            WHERE report.status IN ('open', 'in_review')
              AND report."targetType" = 'topic'
              AND report."targetId" = topic.id
          )
          OR EXISTS (
            SELECT 1 FROM "ForumReply" AS reply
            JOIN "ForumReport" AS report
              ON report."targetType" = 'reply' AND report."targetId" = reply.id
            WHERE reply."topicId" = topic.id
              AND report.status IN ('open', 'in_review')
          )
        )
    `;
    return rows.map((row) => row.id);
  }

  private async topicReportCounts(topicIds: string[]) {
    const counts = new Map<string, number>();
    if (topicIds.length === 0) {
      return counts;
    }
    const [topics, replies] = await Promise.all([
      this.prisma.forumReport.groupBy({
        by: ['targetId'],
        where: { targetType: 'topic', targetId: { in: topicIds }, status: { in: ['open', 'in_review'] } },
        _count: { _all: true },
      }),
      this.prisma.$queryRaw<Array<{ topicId: string; count: number }>>`
        SELECT reply."topicId" AS "topicId", COUNT(*)::int AS count
        FROM "ForumReport" AS report
        JOIN "ForumReply" AS reply ON report."targetType" = 'reply' AND report."targetId" = reply.id
        WHERE reply."topicId"::text IN (${Prisma.join(topicIds)})
          AND report.status IN ('open', 'in_review')
        GROUP BY reply."topicId"
      `,
    ]);
    for (const row of topics) {
      counts.set(row.targetId, row._count._all);
    }
    for (const row of replies) {
      counts.set(row.topicId, (counts.get(row.topicId) ?? 0) + Number(row.count));
    }
    return counts;
  }

  private async replyReportCounts(replyIds: string[]) {
    if (replyIds.length === 0) {
      return new Map<string, number>();
    }
    const rows = await this.prisma.forumReport.groupBy({
      by: ['targetId'],
      where: { targetType: 'reply', targetId: { in: replyIds }, status: { in: ['open', 'in_review'] } },
      _count: { _all: true },
    });
    return new Map(rows.map((row) => [row.targetId, row._count._all]));
  }

  private toAdminTopic(
    row: {
      id: string;
      authorUserId: string;
      title: string;
      body: string;
      status: string;
      pinned: boolean;
      resolved: boolean;
      replyCount: number;
      likeCount: number;
      lastActivityAt: Date;
      createdAt: Date;
      updatedAt: Date;
      category: { id: string; name: string };
      author: { forumProfile: { nickname: string } | null };
    },
    reportCount: number,
  ): AdminCatalogItem {
    return {
      id: row.id,
      title: row.title,
      body: row.body,
      status: row.status,
      pinned: row.pinned,
      resolved: row.resolved,
      category: { id: row.category.id, name: row.category.name },
      author: { nickname: row.author.forumProfile?.nickname ?? 'Üye', editorial: isEditorialUser(row.authorUserId) },
      replyCount: row.replyCount,
      likeCount: row.likeCount,
      reportCount,
      lastReplyAt: row.replyCount > 0 ? row.lastActivityAt.toISOString() : null,
      createdAt: row.createdAt.toISOString(),
      updatedAt: row.updatedAt.toISOString(),
    };
  }
}

function toCategory(row: ForumCategoryRow): ForumCategoryRow {
  return {
    id: row.id,
    slug: row.slug,
    name: row.name,
    description: row.description,
    sortOrder: row.sortOrder,
    active: row.active,
  };
}

type TopicSql = {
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
  lastActivityAt: Date;
  createdAt: Date;
  updatedAt: Date;
};

const topicColumns = Prisma.sql`id, "categoryId", "authorUserId", title, body, status, "replyCount", "likeCount", pinned, resolved, "lastActivityAt", "createdAt", "updatedAt"`;

function topicSelect(alias: string) {
  const table = Prisma.raw(alias);
  return Prisma.sql`${table}.id, ${table}."categoryId", ${table}."authorUserId", ${table}.title, ${table}.body, ${table}.status, ${table}."replyCount", ${table}."likeCount", ${table}.pinned, ${table}.resolved, ${table}."lastActivityAt", ${table}."createdAt", ${table}."updatedAt"`;
}

function foldedMatch(term: string, alias?: string) {
  const title = alias ? Prisma.sql`${Prisma.raw(`${alias}.title`)}` : Prisma.sql`title`;
  const body = alias ? Prisma.sql`${Prisma.raw(`${alias}.body`)}` : Prisma.sql`body`;
  return Prisma.sql`strpos(forum_search_fold(${title}), forum_search_fold(${term})) > 0 OR strpos(forum_search_fold(${body}), forum_search_fold(${term})) > 0`;
}

function topicOrder(pinFirst: boolean, popular: boolean) {
  return Prisma.sql`${pinFirst ? Prisma.sql`pinned DESC,` : Prisma.empty}${popular ? Prisma.sql`"replyCount" DESC, "likeCount" DESC,` : Prisma.empty}"lastActivityAt" DESC, id DESC`;
}

function toTopic(row: TopicSql): ForumTopicRow {
  return {
    id: row.id,
    categoryId: row.categoryId,
    authorUserId: row.authorUserId,
    title: row.title,
    body: row.body,
    status: row.status,
    replyCount: row.replyCount,
    likeCount: row.likeCount,
    pinned: row.pinned,
    resolved: row.resolved,
    lastActivityAt: row.lastActivityAt.toISOString(),
    createdAt: row.createdAt.toISOString(),
    updatedAt: row.updatedAt.toISOString(),
  };
}

function toReply(row: {
  id: string;
  topicId: string;
  authorUserId: string;
  parentReplyId?: string | null;
  targetUserId?: string | null;
  targetNickname?: string | null;
  body: string;
  status: string;
  likeCount: number;
  createdAt: Date;
  updatedAt: Date;
}): ForumReplyRow {
  return {
    id: row.id,
    topicId: row.topicId,
    authorUserId: row.authorUserId,
    parentReplyId: row.parentReplyId ?? null,
    targetUserId: row.targetUserId ?? null,
    targetNickname: row.targetNickname ?? null,
    body: row.body,
    status: row.status,
    likeCount: row.likeCount,
    createdAt: row.createdAt.toISOString(),
    updatedAt: row.updatedAt.toISOString(),
  };
}

function visibleOrOwn(viewerId: string): Prisma.ForumReplyWhereInput[] {
  const visible: Prisma.ForumReplyWhereInput[] = [{ status: 'visible' }];
  if (viewerId) visible.push({ status: 'hidden', authorUserId: viewerId });
  return visible;
}

function replyWhere(topicId: string, scope?: ReplyListScope): Prisma.ForumReplyWhereInput {
  if (!scope) return { topicId };
  if (scope.kind === 'children') {
    return { topicId, parentReplyId: scope.parentReplyId, OR: visibleOrOwn(scope.viewerId) };
  }
  const viewer = scope.viewerId;
  return {
    topicId,
    parentReplyId: null,
    OR: [
      ...visibleOrOwn(viewer),
      {
        status: 'deleted',
        children: { some: { OR: visibleOrOwn(viewer) } },
      },
    ],
  };
}

function toReport(row: { id: string; reporterUserId: string; targetType: string; targetId: string; reason: string; note: string | null; status: string; createdAt: Date }): ForumReportRow {
  return {
    id: row.id,
    reporterUserId: row.reporterUserId,
    targetType: row.targetType,
    targetId: row.targetId,
    reason: row.reason,
    note: row.note,
    status: row.status,
    createdAt: row.createdAt.toISOString(),
  };
}

function topicData(row: ForumTopicRow) {
  return {
    id: row.id,
    categoryId: row.categoryId,
    authorUserId: row.authorUserId,
    title: row.title,
    body: row.body,
    status: row.status,
    replyCount: row.replyCount,
    likeCount: row.likeCount,
    pinned: row.pinned,
    resolved: row.resolved,
    lastActivityAt: new Date(row.lastActivityAt),
    createdAt: new Date(row.createdAt),
    updatedAt: new Date(row.updatedAt),
  };
}

function replyData(row: ForumReplyRow) {
  return {
    id: row.id,
    topicId: row.topicId,
    authorUserId: row.authorUserId,
    parentReplyId: row.parentReplyId,
    targetUserId: row.targetUserId,
    targetNickname: row.targetNickname,
    body: row.body,
    status: row.status,
    likeCount: row.likeCount,
    createdAt: new Date(row.createdAt),
    updatedAt: new Date(row.updatedAt),
  };
}

function defined<T extends Record<string, unknown>>(patch: T): Partial<T> {
  return Object.fromEntries(Object.entries(patch).filter((entry) => entry[1] !== undefined)) as Partial<T>;
}

function isUnique(error: unknown): boolean {
  return typeof error === 'object' && error !== null && 'code' in error && error.code === 'P2002';
}
