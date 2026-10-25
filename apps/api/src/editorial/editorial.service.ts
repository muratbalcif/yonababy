import { randomUUID } from 'node:crypto';
import { Inject, Injectable } from '@nestjs/common';
import {
  canEditStatus,
  contentGaps,
  highestPublished,
  isGestationalWeek,
  isHttpUrl,
  isPlainText,
  allows,
  isSuperAdmin,
  isSourceType,
  type EditorialContent,
  type EditorialSource,
  type EditorialStatus,
  type WeekContentListItem,
} from '@yonababy/shared';
import { ApiError } from '../common/api-error.js';
import type { SaveWeekDraftDto, SourceDto } from './dto/editorial.dto.js';
import { EDITORIAL_STORE, type EditorialStore } from './editorial.store.js';

@Injectable()
export class EditorialService {
  constructor(@Inject(EDITORIAL_STORE) private readonly store: EditorialStore) {}

  async access(actorId: string): Promise<{ permissions: string[] }> {
    const snapshot = await this.store.access(actorId);
    const content = ['content.view', 'content.edit', 'content.review', 'content.approve', 'content.publish', 'content.archive'];
    return { permissions: content.filter((permission) => allows(snapshot, permission)) };
  }

  async list(actorId: string): Promise<{ weeks: WeekContentListItem[] }> {
    await this.require(actorId, 'content.view');
    const rows = await this.store.listContent();
    return {
      weeks: Array.from({ length: 42 }, (_, week) => summarize(week, rows.filter((row) => row.week === week))),
    };
  }

  async read(actorId: string, weekValue: string) {
    await this.require(actorId, 'content.view');
    const week = this.week(weekValue);
    const rows = (await this.store.listContent()).filter((row) => row.week === week);
    const current = workingCopy(rows);
    const published = highestPublished(rows);
    const events = await this.store.events(rows.map((row) => row.id));
    return { week, current, published, events };
  }

  async save(actorId: string, weekValue: string, dto: SaveWeekDraftDto): Promise<EditorialContent> {
    await this.require(actorId, 'content.edit');
    const week = this.week(weekValue);
    const fields = this.fields(dto);
    const rows = (await this.store.listContent()).filter((row) => row.week === week);
    const locked = rows.find((row) =>
      row.status === 'review_requested' || row.status === 'in_review' || row.status === 'approved',
    );
    if (locked) {
      throw new ApiError(409, 'invalid_transition', 'İncelemedeki içerik yerinde değişmez.');
    }
    const editable = rows.find((row) => canEditStatus(row.status));
    const now = new Date().toISOString();
    if (editable) {
      const owned = new Set(editable.sources.map((source) => source.id));
      const next: EditorialContent = {
        ...editable,
        ...fields,
        authorId: editable.authorId.trim() ? editable.authorId : actorId,
        approvedById: editable.approvedById?.trim() ? editable.approvedById : null,
        sources: fields.sources.map((source) =>
          owned.has(source.id) ? source : { ...source, id: randomUUID() },
        ),
        updatedAt: now,
      };
      await this.store.save(next);
      await this.audit(actorId, next.id, 'content.draft_saved', 'Taslak güncellendi. Yayımlanmış sürüm değişmedi.');
      return next;
    }
    const published = highestPublished(rows);
    const created: EditorialContent = {
      id: randomUUID(),
      week,
      ...fields,
      status: 'draft',
      version: (published?.version ?? 0) + 1,
      authorId: actorId,
      approvedById: null,
      publishedAt: null,
      reviewedAt: null,
      updatedAt: now,
      sources: fields.sources.map((source) => ({ ...source, id: randomUUID() })),
    };
    await this.store.save(created);
    await this.audit(
      actorId,
      created.id,
      'content.draft_created',
      published ? 'Yayımlanmış metin duruyor. Yeni taslak açıldı.' : 'Taslak oluşturuldu.',
    );
    return created;
  }

  submit(actorId: string, weekValue: string) {
    return this.move(actorId, weekValue, ['draft', 'revision_requested'], 'review_requested', 'content.edit', {
      action: 'content.submitted',
      note: 'İncelemeye gönderildi.',
      requireComplete: true,
    });
  }

  startReview(actorId: string, weekValue: string) {
    return this.move(actorId, weekValue, ['review_requested'], 'in_review', 'content.review', {
      action: 'content.review_started',
      note: 'İnceleme başladı.',
      markReviewed: true,
    });
  }

  requestRevision(actorId: string, weekValue: string, note: string) {
    return this.move(actorId, weekValue, ['in_review'], 'revision_requested', 'content.review', {
      action: 'content.revision_requested',
      note,
      requireNote: true,
    });
  }

  approve(actorId: string, weekValue: string) {
    return this.move(actorId, weekValue, ['in_review'], 'approved', 'content.approve', {
      action: 'content.approved',
      note: 'Onaylandı.',
      requireComplete: true,
      markApproved: true,
    });
  }

  publish(actorId: string, weekValue: string) {
    return this.move(actorId, weekValue, ['approved'], 'published', 'content.publish', {
      action: 'content.published',
      note: 'Yayımlandı.',
      requireComplete: true,
      markPublished: true,
    });
  }

  archive(actorId: string, weekValue: string) {
    return this.move(
      actorId,
      weekValue,
      ['draft', 'review_requested', 'in_review', 'revision_requested', 'approved', 'published'],
      'archived',
      'content.archive',
      { action: 'content.archived', note: 'Arşivlendi.' },
    );
  }

  async comment(actorId: string, weekValue: string, note: string) {
    await this.require(actorId, 'content.review');
    const week = this.week(weekValue);
    if (!note.trim() || !isPlainText(note)) {
      throw new ApiError(400, 'validation_error', 'Yorum düz metin olmalı.');
    }
    const rows = (await this.store.listContent()).filter((row) => row.week === week);
    const target = workingCopy(rows) ?? highestPublished(rows);
    if (!target) {
      throw new ApiError(404, 'not_found', 'Bu hafta için içerik yok.');
    }
    return this.audit(actorId, target.id, 'content.comment', note.trim());
  }

  private async move(
    actorId: string,
    weekValue: string,
    from: EditorialStatus[],
    to: EditorialStatus,
    permission: string,
    options: {
      action: string;
      note: string;
      requireNote?: boolean;
      requireComplete?: boolean;
      markReviewed?: boolean;
      markApproved?: boolean;
      markPublished?: boolean;
    },
  ): Promise<EditorialContent> {
    const snapshot = await this.require(actorId, permission);
    const week = this.week(weekValue);
    const note = options.note.trim();
    if ((options.requireNote && !note) || !isPlainText(note)) {
      throw new ApiError(400, 'validation_error', 'Açıklama düz metin olmalı.');
    }
    const rows = (await this.store.listContent()).filter((row) => row.week === week);
    const current = workingCopy(rows);
    if (!current || !from.includes(current.status)) {
      throw new ApiError(409, 'invalid_transition', 'Bu durum değişikliği yapılamaz.');
    }
    if (options.requireComplete) {
      const gaps = contentGaps(current);
      if (gaps.length > 0) {
        throw new ApiError(400, 'validation_error', gaps.join(' '));
      }
    }
    if (!isSuperAdmin(snapshot.roleKeys) && to === 'approved' && actorId === current.authorId) {
      throw new ApiError(403, 'forbidden', 'İçeriği yazan kişi onaylayamaz.');
    }
    if (!isSuperAdmin(snapshot.roleKeys) && to === 'published' && (!current.approvedById || actorId === current.approvedById)) {
      throw new ApiError(403, 'forbidden', 'Onaylayan kişi yayımlayamaz.');
    }
    const now = new Date().toISOString();
    const next: EditorialContent = {
      ...current,
      status: to,
      updatedAt: now,
      reviewedAt: options.markReviewed ? now : current.reviewedAt,
      approvedById: options.markApproved ? actorId : current.approvedById,
      publishedAt: options.markPublished ? now : current.publishedAt,
    };
    await this.store.save(next);
    if (to === 'published') {
      for (const row of rows) {
        if (row.id !== next.id && row.status === 'published') {
          await this.store.setStatus(row.id, 'archived');
        }
      }
    }
    await this.audit(actorId, next.id, options.action, note);
    return next;
  }

  private fields(dto: SaveWeekDraftDto): Pick<
    EditorialContent,
    'title' | 'summary' | 'babyDevelopment' | 'motherChanges' | 'notes' | 'sources'
  > {
    const texts = [dto.title, dto.summary, dto.babyDevelopment, dto.motherChanges, dto.notes];
    if (texts.some((value) => !isPlainText(value))) {
      throw new ApiError(400, 'validation_error', 'Metin düz yazı olmalı. HTML kabul edilmez.');
    }
    return {
      title: dto.title.trim(),
      summary: dto.summary.trim(),
      babyDevelopment: dto.babyDevelopment.trim(),
      motherChanges: dto.motherChanges.trim(),
      notes: dto.notes.trim(),
      sources: dto.sources.map((source) => this.source(source)),
    };
  }

  private source(source: SourceDto): EditorialSource {
    if (!isSourceType(source.sourceType)) {
      throw new ApiError(400, 'validation_error', 'Kaynak türü geçersiz.');
    }
    const texts = [source.title, source.organization, source.note];
    if (texts.some((value) => !isPlainText(value)) || !isHttpUrl(source.url)) {
      throw new ApiError(
        400,
        'validation_error',
        'Kaynak adresi http veya https olmalı. Adresin açılması içeriğin doğrulandığı anlamına gelmez.',
      );
    }
    if (!/^\d{4}-\d{2}-\d{2}$/.test(source.accessedOn)) {
      throw new ApiError(400, 'validation_error', 'Erişim tarihi gerekli.');
    }
    return {
      id: source.id ?? randomUUID(),
      title: source.title.trim(),
      organization: source.organization.trim(),
      url: source.url.trim(),
      publishedOn: source.publishedOn ?? null,
      accessedOn: source.accessedOn,
      sourceType: source.sourceType,
      note: source.note.trim(),
    };
  }

  private week(value: string): number {
    if (!isGestationalWeek(Number(value)) || String(Number(value)) !== value) {
      throw new ApiError(400, 'validation_error', 'Hafta 0 ile 41 arasında olmalı.');
    }
    return Number(value);
  }

  private async require(actorId: string, permission: string) {
    const snapshot = await this.store.access(actorId);
    if (!allows(snapshot, permission)) {
      throw new ApiError(403, 'forbidden', 'İçerik yetkisi yok. Sahte inceleyen kimliği açılmaz.');
    }
    return snapshot;
  }

  private audit(actorId: string, targetId: string, action: string, note: string) {
    return this.store.record({ actorId, action, targetId, note });
  }
}

function workingCopy(rows: EditorialContent[]): EditorialContent | null {
  return rows
    .filter((row) => row.status !== 'archived')
    .sort((left, right) => right.version - left.version)[0] ?? null;
}

function summarize(week: number, rows: EditorialContent[]): WeekContentListItem {
  const current = workingCopy(rows);
  if (!current) {
    return {
      week,
      title: null,
      hasBabyText: false,
      hasMotherText: false,
      sourceCount: 0,
      status: null,
      published: false,
      updatedAt: null,
      empty: true,
    };
  }
  return {
    week,
    title: current.title || null,
    hasBabyText: current.babyDevelopment.trim().length > 0,
    hasMotherText: current.motherChanges.trim().length > 0,
    sourceCount: current.sources.length,
    status: current.status,
    published: rows.some((row) => row.status === 'published'),
    updatedAt: current.updatedAt,
    empty: false,
  };
}
