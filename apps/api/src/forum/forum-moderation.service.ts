import { randomUUID } from 'node:crypto';
import { Inject, Injectable } from '@nestjs/common';
import { allows, prepareForumBody, prepareForumTitle } from '@yonababy/shared';
import { ApiError } from '../common/api-error.js';
import { isEditorialUser } from './forum-editorial.js';
import { FORUM_DB, type ForumDb, type ForumReportRow } from './forum.db.js';

@Injectable()
export class ForumModerationService {
  constructor(@Inject(FORUM_DB) private readonly db: ForumDb) {}

  async reports(actorId: string, page = 1, limit = 20) {
    await this.permit(actorId, 'forum.view');
    const listed = await this.db.listReports(page, Math.min(limit, 20));
    return {
      items: listed.rows.map((row) => ({
        id: row.id,
        targetType: row.targetType,
        targetId: row.targetId,
        reason: row.reason,
        note: row.note,
        status: row.status,
        createdAt: row.createdAt,
      })),
      page,
      hasMore: listed.hasMore,
    };
  }

  async categories(actorId: string) {
    await this.permit(actorId, 'forum.view');
    return { categories: await this.db.listCategories(false) };
  }

  async overview(actorId: string) {
    await this.permit(actorId, 'forum.view');
    return this.db.counts();
  }

  async board(actorId: string, now = new Date()) {
    await this.permit(actorId, 'forum.view');
    return this.db.adminBoard(istanbulDayStart(now));
  }

  async catalog(actorId: string, query: AdminCatalogInput, now = new Date()) {
    await this.permit(actorId, 'forum.view');
    const page = query.page ?? 1;
    const limit = Math.min(query.limit ?? 20, 20);
    const listed = await this.db.listAdminTopics({
      q: query.q,
      categoryId: query.categoryId,
      status: query.status,
      reportedOnly: query.reported,
      createdFrom: createdFrom(query.created, now),
      page,
      limit,
    });
    return { items: listed.rows, page, hasMore: listed.hasMore };
  }

  async catalogTopic(actorId: string, id: string, query: AdminTopicInput) {
    await this.permit(actorId, 'forum.view');
    const topic = await this.db.findTopic(id);
    if (!topic || topic.status === 'deleted') {
      throw new ApiError(404, 'forum_not_found', 'Konu bulunamadı.');
    }
    const page = query.page ?? 1;
    const limit = Math.min(query.limit ?? 20, 20);
    const [listed, match] = await Promise.all([
      this.db.listAdminReplies(id, page, limit, query.includeHidden ? ['visible', 'hidden'] : ['visible']),
      this.db.listAdminTopics({ id, page: 1, limit: 1 }),
    ]);
    const item = match.rows[0];
    if (!item) {
      throw new ApiError(404, 'forum_not_found', 'Konu bulunamadı.');
    }
    return { topic: item, replies: listed.rows, page, hasMore: listed.hasMore };
  }

  async catalogReports(actorId: string, topicId: string, targetType: string, targetId: string) {
    await this.permit(actorId, 'forum.view');
    const topic = await this.db.findTopic(topicId);
    if (!topic) {
      throw new ApiError(404, 'forum_not_found', 'Konu bulunamadı.');
    }
    if (targetType === 'topic' && targetId !== topicId) {
      throw new ApiError(404, 'forum_not_found', 'Şikâyet bulunamadı.');
    }
    if (targetType === 'reply') {
      const reply = await this.db.findReply(targetId);
      if (!reply || reply.topicId !== topicId) {
        throw new ApiError(404, 'forum_not_found', 'Şikâyet bulunamadı.');
      }
    }
    const rows = await this.db.listTargetReports(targetType, targetId);
    return { items: rows.map((row) => this.presentReport(row)) };
  }

  async report(actorId: string, id: string) {
    await this.permit(actorId, 'forum.view');
    const row = await this.requireReport(id);
    return this.presentReport(row);
  }

  async startReport(actorId: string, id: string) {
    return this.decide(actorId, id, 'in_review', ['open'], 'forum_report_started');
  }

  async resolveReport(actorId: string, id: string, reason: string) {
    return this.decide(actorId, id, 'resolved', ['open', 'in_review'], 'forum_report_resolved', reason);
  }

  async rejectReport(actorId: string, id: string, reason: string) {
    return this.decide(actorId, id, 'rejected', ['open', 'in_review'], 'forum_report_rejected', reason);
  }

  async hiddenTopics(actorId: string, page = 1) {
    await this.permit(actorId, 'forum.view');
    const listed = await this.db.listTopics({ publicOnly: false, status: 'hidden', page, limit: 20 });
    return { items: listed.rows.map((row) => ({ id: row.id, title: row.title, status: row.status, categoryId: row.categoryId })), page, hasMore: listed.hasMore };
  }

  async hiddenReplies(actorId: string, page = 1) {
    await this.permit(actorId, 'forum.view');
    const listed = await this.db.listRepliesByStatus('hidden', page, 20);
    return { items: listed.rows.map((row) => ({ id: row.id, topicId: row.topicId, body: row.body, status: row.status })), page, hasMore: listed.hasMore };
  }

  async history(actorId: string) {
    await this.permit(actorId, 'forum.view');
    return { items: await this.db.listAudits('forum_') };
  }

  async createCategory(actorId: string, name: string | undefined, description: string | undefined, sortOrder: number) {
    await this.permit(actorId, 'forum.category.manage');
    const label = name?.trim() ?? '';
    if (!label || label.length > 80) {
      throw new ApiError(400, 'forum_category', 'Kategori adı gerekli.');
    }
    const slug = slugify(label);
    const existing = await this.db.listCategories(false);
    if (existing.some((row) => row.slug === slug)) {
      throw new ApiError(409, 'forum_category', 'Bu kategori zaten var.');
    }
    const row = await this.db.insertCategory({
      id: randomUUID(),
      slug,
      name: label,
      description: description?.trim() || null,
      sortOrder,
      active: true,
    });
    await this.db.audit({ actorId, action: 'forum_category_created', targetType: 'forum_category', targetId: row.id, note: 'created' });
    return row;
  }

  async updateCategory(actorId: string, id: string, patch: { name?: string; description?: string; sortOrder?: number; active?: boolean }) {
    await this.permit(actorId, 'forum.category.manage');
    const saved = await this.db.updateCategory(id, {
      name: patch.name?.trim(),
      description: patch.description?.trim(),
      sortOrder: patch.sortOrder,
      active: patch.active,
    });
    if (!saved) {
      throw new ApiError(404, 'forum_not_found', 'Kategori bulunamadı.');
    }
    await this.db.audit({ actorId, action: 'forum_category_updated', targetType: 'forum_category', targetId: id, note: patch.active === false ? 'inactive' : 'updated' });
    return saved;
  }

  async hideTopic(actorId: string, id: string, reason?: string) {
    return this.setTopic(actorId, id, 'hidden', 'forum_topic_hidden', reason);
  }

  async restoreTopic(actorId: string, id: string, reason?: string) {
    return this.setTopic(actorId, id, 'visible', 'forum_topic_restored', reason);
  }

  async pinTopic(actorId: string, id: string, pinned: boolean) {
    await this.permit(actorId, 'forum.moderate');
    const row = await this.openTopic(id);
    row.pinned = pinned;
    await this.db.saveTopic(row);
    await this.db.audit({
      actorId,
      action: pinned ? 'forum_topic_pinned' : 'forum_topic_unpinned',
      targetType: 'forum_topic',
      targetId: id,
      note: pinned ? 'pinned' : 'unpinned',
    });
    return { pinned };
  }

  async resolveTopic(actorId: string, id: string, resolved: boolean) {
    await this.permit(actorId, 'forum.moderate');
    const row = await this.openTopic(id);
    row.resolved = resolved;
    await this.db.saveTopic(row);
    await this.db.audit({
      actorId,
      action: resolved ? 'forum_topic_resolved' : 'forum_topic_reopened',
      targetType: 'forum_topic',
      targetId: id,
      note: resolved ? 'resolved' : 'reopened',
    });
    return { resolved };
  }

  async editTopic(actorId: string, id: string, title: string | undefined, body: string | undefined) {
    await this.permit(actorId, 'forum.moderate');
    const row = await this.openTopic(id);
    if (!isEditorialUser(row.authorUserId)) {
      throw new ApiError(403, 'forbidden', 'Yalnız editoryal konu düzenlenebilir.');
    }
    if (title === undefined && body === undefined) {
      throw new ApiError(400, 'forum_title', 'Başlık veya metin gerekli.');
    }
    if (title !== undefined) {
      const prepared = prepareForumTitle(title);
      if (!prepared.ok) throw new ApiError(400, prepared.code, prepared.message);
      row.title = prepared.title;
    }
    if (body !== undefined) {
      const prepared = prepareForumBody(body);
      if (!prepared.ok) throw new ApiError(400, prepared.code, prepared.message);
      row.body = prepared.body;
    }
    row.updatedAt = new Date().toISOString();
    await this.db.saveTopic(row);
    await this.db.audit({ actorId, action: 'forum_topic_edited', targetType: 'forum_topic', targetId: id, note: 'editorial' });
    return { id: row.id, title: row.title, body: row.body };
  }

  async editReply(actorId: string, id: string, body: string) {
    await this.permit(actorId, 'forum.moderate');
    const row = await this.db.findReply(id);
    if (!row || row.status === 'deleted') {
      throw new ApiError(404, 'forum_not_found', 'Yanıt bulunamadı.');
    }
    if (!isEditorialUser(row.authorUserId)) {
      throw new ApiError(403, 'forbidden', 'Yalnız editoryal cevap düzenlenebilir.');
    }
    const prepared = prepareForumBody(body);
    if (!prepared.ok) throw new ApiError(400, prepared.code, prepared.message);
    row.body = prepared.body;
    row.updatedAt = new Date().toISOString();
    await this.db.saveReply(row);
    await this.db.audit({ actorId, action: 'forum_reply_edited', targetType: 'forum_reply', targetId: id, note: 'editorial' });
    return { id: row.id, body: row.body };
  }

  async hideReply(actorId: string, id: string, reason?: string) {
    return this.setReply(actorId, id, 'hidden', 'forum_reply_hidden', reason);
  }

  async restoreReply(actorId: string, id: string, reason?: string) {
    return this.setReply(actorId, id, 'visible', 'forum_reply_restored', reason);
  }

  /** Panelden geri alınmaz. Satır, yazarın kendi silmesindeki gibi `deleted` olarak durur. */
  async deleteTopic(actorId: string, id: string, reason?: string) {
    const result = await this.setTopic(actorId, id, 'deleted', 'forum_topic_deleted', reason);
    return { ...result, closedReports: await this.db.resolveTargetReports('topic', id) };
  }

  async deleteReply(actorId: string, id: string, reason?: string) {
    const result = await this.setReply(actorId, id, 'deleted', 'forum_reply_deleted', reason);
    return { ...result, closedReports: await this.db.resolveTargetReports('reply', id) };
  }

  private async openTopic(id: string) {
    const row = await this.db.findTopic(id);
    if (!row || row.status === 'deleted') {
      throw new ApiError(404, 'forum_not_found', 'Konu bulunamadı.');
    }
    return row;
  }

  private async setTopic(actorId: string, id: string, status: ModeratedStatus, action: string, reason?: string) {
    await this.permit(actorId, status === 'deleted' ? 'forum.delete' : 'forum.moderate');
    const row = await this.openTopic(id);
    row.status = status;
    await this.db.saveTopic(row);
    await this.db.audit({ actorId, action, targetType: 'forum_topic', targetId: id, note: auditNote(status, reason) });
    return { status };
  }

  private async setReply(actorId: string, id: string, status: ModeratedStatus, action: string, reason?: string) {
    await this.permit(actorId, status === 'deleted' ? 'forum.delete' : 'forum.moderate');
    const row = await this.db.findReply(id);
    if (!row || row.status === 'deleted') {
      throw new ApiError(404, 'forum_not_found', 'Yanıt bulunamadı.');
    }
    row.status = status;
    await this.db.saveReply(row);
    const topic = await this.db.findTopic(row.topicId);
    if (topic) {
      const stats = await this.db.visibleReplyStats(topic.id);
      topic.replyCount = stats.count;
      topic.lastActivityAt = stats.latestAt && stats.latestAt > topic.createdAt ? stats.latestAt : topic.createdAt;
      await this.db.saveTopic(topic);
    }
    await this.db.audit({ actorId, action, targetType: 'forum_reply', targetId: id, note: auditNote(status, reason) });
    return { status };
  }

  private async decide(actorId: string, id: string, status: string, from: string[], action: string, reason?: string) {
    await this.permit(actorId, 'forum.moderate');
    const row = await this.requireReport(id);
    if (!from.includes(row.status)) {
      throw new ApiError(409, 'forum_report', 'Şikâyet bu duruma geçemez.');
    }
    const clean = reason?.trim() ?? '';
    if (status !== 'in_review' && (clean.length < 3 || clean.length > 280)) {
      throw new ApiError(400, 'forum_reason', 'Sonuç gerekçesi gerekli.');
    }
    row.status = status;
    await this.db.saveReport(row);
    await this.db.audit({ actorId, action, targetType: 'forum_report', targetId: id, note: auditNote(status, clean) });
    return { status };
  }

  private async requireReport(id: string): Promise<ForumReportRow> {
    const row = await this.db.findReportById(id);
    if (!row) {
      throw new ApiError(404, 'forum_not_found', 'Şikâyet bulunamadı.');
    }
    return row;
  }

  private presentReport(row: ForumReportRow) {
    return {
      id: row.id,
      targetType: row.targetType,
      targetId: row.targetId,
      reason: row.reason,
      note: row.note,
      status: row.status,
      createdAt: row.createdAt,
    };
  }

  private async permit(actorId: string, permission: string) {
    const snapshot = await this.db.access(actorId);
    if (!allows(snapshot, permission)) {
      throw new ApiError(403, 'forbidden', 'Forum yetkisi yok.');
    }
  }
}

type ModeratedStatus = 'hidden' | 'visible' | 'deleted';

type AdminCatalogInput = {
  page?: number;
  limit?: number;
  q?: string;
  categoryId?: string;
  status?: string;
  created?: 'today' | 'week' | 'month';
  reported?: boolean;
};

type AdminTopicInput = {
  page?: number;
  limit?: number;
  includeHidden?: boolean;
};

export function istanbulDayStart(now: Date, daysBack = 0): string {
  const shifted = new Date(now.getTime() - daysBack * 24 * 60 * 60 * 1000);
  const day = new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Europe/Istanbul',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).format(shifted);
  return new Date(`${day}T00:00:00+03:00`).toISOString();
}

function createdFrom(created: AdminCatalogInput['created'], now: Date): string | undefined {
  if (created === 'today') {
    return istanbulDayStart(now);
  }
  if (created === 'week') {
    return istanbulDayStart(now, 7);
  }
  if (created === 'month') {
    return istanbulDayStart(now, 30);
  }
  return undefined;
}

function auditNote(status: string, reason?: string): string {
  const clean = reason?.trim();
  return clean ? `${status};reason=${clean}` : status;
}

function slugify(name: string): string {
  const folded = name.toLocaleLowerCase('tr-TR')
    .replaceAll('ç', 'c')
    .replaceAll('ğ', 'g')
    .replaceAll('ı', 'i')
    .replaceAll('ö', 'o')
    .replaceAll('ş', 's')
    .replaceAll('ü', 'u');
  const slug = folded.replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '');
  return slug || 'kategori';
}
