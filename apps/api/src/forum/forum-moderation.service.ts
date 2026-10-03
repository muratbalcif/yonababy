import { randomUUID } from 'node:crypto';
import { Inject, Injectable } from '@nestjs/common';
import { ApiError } from '../common/api-error.js';
import { FORUM_DB, type ForumDb } from './forum.db.js';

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

  async createCategory(actorId: string, name: string | undefined, description: string | undefined, sortOrder: number) {
    await this.permit(actorId, 'forum.moderate');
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
    await this.permit(actorId, 'forum.moderate');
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

  async hideTopic(actorId: string, id: string) {
    return this.setTopic(actorId, id, 'hidden', 'forum_topic_hidden');
  }

  async restoreTopic(actorId: string, id: string) {
    return this.setTopic(actorId, id, 'visible', 'forum_topic_restored');
  }

  async hideReply(actorId: string, id: string) {
    return this.setReply(actorId, id, 'hidden', 'forum_reply_hidden');
  }

  async restoreReply(actorId: string, id: string) {
    return this.setReply(actorId, id, 'visible', 'forum_reply_restored');
  }

  private async setTopic(actorId: string, id: string, status: 'hidden' | 'visible', action: string) {
    await this.permit(actorId, 'forum.moderate');
    const row = await this.db.findTopic(id);
    if (!row || row.status === 'deleted') {
      throw new ApiError(404, 'forum_not_found', 'Konu bulunamadı.');
    }
    row.status = status;
    await this.db.saveTopic(row);
    await this.db.audit({ actorId, action, targetType: 'forum_topic', targetId: id, note: status });
    return { status };
  }

  private async setReply(actorId: string, id: string, status: 'hidden' | 'visible', action: string) {
    await this.permit(actorId, 'forum.moderate');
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
    await this.db.audit({ actorId, action, targetType: 'forum_reply', targetId: id, note: status });
    return { status };
  }

  private async permit(actorId: string, permission: string) {
    const permissions = await this.db.permissions(actorId);
    if (!permissions.includes(permission)) {
      throw new ApiError(403, 'forbidden', 'Forum yetkisi yok.');
    }
  }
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
