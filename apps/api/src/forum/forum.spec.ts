import { readdirSync, readFileSync } from 'node:fs';
import { type INestApplication, ValidationPipe } from '@nestjs/common';
import { Test } from '@nestjs/testing';
import request from 'supertest';
import { afterAll, beforeAll, describe, expect, it } from 'vitest';
import { ApiError } from '../common/api-error.js';
import { configureApp } from '../configure-app.js';
import { AccessTokenGuard, OptionalAccessTokenGuard } from '../identity/access-token.guard.js';
import { identityErrors } from '../identity/identity.errors.js';
import { IDENTITY_STORE } from '../identity/identity.store.js';
import { TokenService } from '../identity/token.service.js';
import { SaveForumTopicDto } from './dto/forum.dto.js';
import { FORUM_DB } from './forum.db.js';
import { forumUnreadMarks, replyNoticeRecipients, type ForumReplyNotice } from './forum-notices.js';
import { ForumWriteLimit } from './forum-write-limit.js';
import { ForumModerationService } from './forum-moderation.service.js';
import { ForumController } from './forum.controller.js';
import { ForumService } from './forum.service.js';
import { MemoryForumDb } from './memory-forum.db.js';

const now = new Date('2026-10-03T12:00:00.000Z');
const later = new Date('2026-10-03T13:00:00.000Z');

function harness() {
  const db = new MemoryForumDb();
  db.accounts.set('guest', { status: 'guest', email: null });
  db.accounts.set('member', { status: 'active', email: 'member@example.com' });
  db.accounts.set('other', { status: 'active', email: 'other@example.com' });
  db.accounts.set('editor', { status: 'active', email: 'editor@example.com' });
  db.accounts.set('mod', { status: 'active', email: 'mod@example.com' });
  db.grants.set('editor', ['content.view', 'content.publish']);
  db.grants.set('mod', ['forum.view', 'forum.moderate']);
  db.categories.push(
    { id: 'cat-open', slug: 'belirtiler', name: 'Belirtiler', description: null, sortOrder: 1, active: true },
    { id: 'cat-off', slug: 'kapali', name: 'Kapalı', description: null, sortOrder: 2, active: false },
  );
  const forum = new ForumService(db, new ForumWriteLimit());
  const moderation = new ForumModerationService(db);
  return { db, forum, moderation, controller: new ForumController(forum) };
}

async function code(promise: Promise<unknown>) {
  try {
    await promise;
  } catch (error) {
    expect(error).toBeInstanceOf(ApiError);
    return (error as ApiError).getResponse() as { code: string };
  }
  throw new Error('expected failure');
}

describe('forum', () => {
  it('lets a guest read and blocks guest writes', async () => {
    const { forum } = harness();
    const listed = await forum.topics('guest', undefined);
    expect(listed.items).toEqual([]);
    expect((await code(forum.createTopic('guest', 'cat-open', 'Soru', 'Metin', now))).code).toBe('forum_account');
    expect((await code(forum.createReply('guest', 'missing', 'Metin', now))).code).toBe('forum_account');
  });

  it('creates a topic and reply for an account, and keeps counts', async () => {
    const { forum } = harness();
    await forum.saveNickname('member', 'Defne');
    await forum.saveNickname('other', 'Ali');
    const topic = await forum.createTopic('member', 'cat-open', 'Bulantı', 'Bugün zor geçti', now);
    const reply = await forum.createReply('other', topic.id, 'Geçmiş olsun', later);
    const read = await forum.topic('guest', topic.id);
    expect(read.topic?.replyCount).toBe(1);
    expect(read.topic?.lastActivityAt).toBe(later.toISOString());
    expect(read.replies[0]?.id).toBe(reply.id);
    expect(JSON.stringify(read)).not.toContain('member@example.com');
    expect(JSON.stringify(read)).not.toContain('displayName');
    expect(JSON.stringify(read)).not.toContain('dueDate');
    expect((await code(forum.updateTopic('other', topic.id, 'Başka', undefined, now))).code).toBe('forum_not_found');
  });

  it('rejects a closed category and a second like or report', async () => {
    const { forum } = harness();
    await forum.saveNickname('member', 'Defne');
    expect((await code(forum.createTopic('member', 'cat-off', 'Soru', 'Metin', now))).code).toBe('forum_category');
    const topic = await forum.createTopic('member', 'cat-open', 'Soru', 'Metin', now);
    const first = await forum.like('member', 'topic', topic.id);
    const second = await forum.like('member', 'topic', topic.id);
    expect(second.likeCount).toBe(first.likeCount);
    await forum.report('member', 'topic', topic.id, 'spam', 'kısa');
    expect((await code(forum.report('member', 'topic', topic.id, 'spam', 'kısa'))).code).toBe('forum_report');
    expect(JSON.stringify(await forum.topic('guest', topic.id))).not.toContain('kısa');
  });

  it('hides a topic from others and blocks content staff', async () => {
    const { forum, moderation, db } = harness();
    await forum.saveNickname('member', 'Defne');
    await forum.saveNickname('mod', 'Mod');
    const topic = await forum.createTopic('member', 'cat-open', 'Gizli', 'Özel metin', now);
    expect((await code(moderation.hideTopic('editor', topic.id))).code).toBe('forbidden');
    await moderation.hideTopic('mod', topic.id);
    expect((await code(forum.topic('other', topic.id))).code).toBe('forum_not_found');
    const own = await forum.topic('member', topic.id);
    expect(own.topic?.status).toBe('hidden');
    expect(db.audits[0]?.note).toBe('hidden');
    expect(db.audits[0]?.note).not.toContain('Özel metin');
    expect((await code(forum.createReply('mod', topic.id, 'Yanıt', later))).code).toBe('forum_not_found');
  });

  it('lets an anonymous reader see a public topic and hides a removed one', async () => {
    const { forum, moderation } = harness();
    await forum.saveNickname('member', 'Defne');
    const topic = await forum.createTopic('member', 'cat-open', 'Acik konu', 'Herkes okur', now);
    const hidden = await forum.createTopic('member', 'cat-open', 'Gizli konu', 'Moderasyon notu sizmasin', now);
    await moderation.hideTopic('mod', hidden.id, 'gerekce metni');
    const listed = await forum.topics(null, undefined);
    const read = await forum.topic(null, topic.id);
    expect(listed.items.map((item) => item.title)).toContain('Acik konu');
    expect(listed.items.map((item) => item.title)).not.toContain('Gizli konu');
    expect(JSON.stringify(read)).not.toContain('gerekce metni');
    expect(JSON.stringify(read)).not.toContain('member@example.com');
    expect((await code(forum.topic(null, hidden.id))).code).toBe('forum_not_found');
  });

  it('caps a page at 20', async () => {
    const { forum } = harness();
    const page = await forum.topics('guest', undefined, 1, 100);
    expect(page.limit).toBe(20);
  });

  it('searches visible text, filters by category and ranks popular topics on the server', async () => {
    const { forum, moderation, db } = harness();
    db.categories.push({ id: 'cat-two', slug: 'beslenme', name: 'Beslenme', description: null, sortOrder: 3, active: true });
    await forum.saveNickname('member', 'Defne');
    await forum.saveNickname('other', 'Ali');
    const quiet = await forum.createTopic('member', 'cat-open', 'Sakin baslik', 'elma suyu', now);
    const busy = await forum.createTopic('member', 'cat-open', 'Hareketli baslik', 'baska metin', now);
    const hidden = await forum.createTopic('member', 'cat-open', 'Gizli elma', 'gizli govde', now);
    const otherCategory = await forum.createTopic('member', 'cat-two', 'Kapali elma', 'baska kategori', now);
    await moderation.hideTopic('mod', hidden.id);
    await forum.createReply('other', busy.id, 'Yanit', later);
    await forum.like('other', 'topic', quiet.id);
    const found = await forum.topics(null, 'cat-open', 1, 20, 'elma');
    expect(found.items.map((item) => item.title)).toEqual(['Sakin baslik']);
    expect(JSON.stringify(found)).not.toContain('Gizli elma');
    expect(JSON.stringify(found)).not.toContain('Kapali elma');
    const popular = await forum.topics(null, undefined, 1, 20, undefined, 'popular');
    expect(popular.items.map((item) => item.id).slice(0, 2)).toEqual([busy.id, quiet.id]);
    expect((await code(forum.topics(null, undefined, 1, 20, 'a'))).code).toBe('forum_query');
    const dotted = await forum.createTopic('member', 'cat-open', 'Işık ölçüsü', 'İstanbul notu', now);
    expect((await forum.topics(null, undefined, 1, 20, 'ışık')).items.map((item) => item.id)).toContain(dotted.id);
    expect((await forum.topics(null, undefined, 1, 20, 'istanbul')).items.map((item) => item.id)).toContain(dotted.id);
    expect((await forum.topics(null, undefined, 1, 20, 'çiçek')).items.map((item) => item.id)).not.toContain(dotted.id);
    expect(otherCategory.title).toBe('Kapali elma');
    const counts = await forum.categories();
    expect(counts.categories.find((row) => row.id === 'cat-open')?.topicCount).toBe(3);
  });

  it('follows a topic once, lists it by activity and drops it when hidden or deleted', async () => {
    const { forum, moderation, db } = harness();
    await forum.saveNickname('member', 'Defne');
    await forum.saveNickname('other', 'Ali');
    const older = await forum.createTopic('member', 'cat-open', 'Eski', 'Metin', now);
    const newer = await forum.createTopic('member', 'cat-open', 'Yeni', 'Metin', later);
    const hidden = await forum.createTopic('member', 'cat-open', 'Gizli takip', 'Gizli', now);
    expect((await code(forum.follow('guest', older.id))).code).toBe('forum_account');
    await moderation.hideTopic('mod', hidden.id);
    expect((await code(forum.follow('other', hidden.id))).code).toBe('forum_not_found');
    expect(await forum.follow('other', older.id)).toEqual({ following: true });
    expect(await forum.follow('other', older.id)).toEqual({ following: true });
    await Promise.all([forum.follow('other', newer.id), forum.follow('other', newer.id)]);
    expect(db.follows.filter((row) => row.userId === 'other' && row.topicId === newer.id)).toHaveLength(1);
    expect(await forum.followStatus('other', older.id)).toEqual({ following: true });
    expect(await forum.unfollow('member', older.id)).toEqual({ following: false });
    expect(await forum.followStatus('other', older.id)).toEqual({ following: true });
    await forum.createReply('member', newer.id, 'Yeni yanit', new Date('2026-10-03T14:00:00.000Z'));
    const page = await forum.following('other', 1, 1);
    expect(page.items.map((item) => item.id)).toEqual([newer.id]);
    expect(page.items[0]?.followed).toBe(true);
    expect(page.hasMore).toBe(true);
    const rest = await forum.following('other', 2, 1);
    expect(rest.items.map((item) => item.id)).toEqual([older.id]);
    expect(JSON.stringify(page)).not.toContain('Gizli takip');
    await forum.deleteTopic('member', older.id, later);
    const afterDelete = await forum.following('other');
    expect(afterDelete.items.map((item) => item.id)).not.toContain(older.id);
    expect(db.topics.find((row) => row.id === older.id)?.status).toBe('deleted');
    expect(db.replies.some((row) => row.topicId === newer.id)).toBe(true);
    expect(await forum.unfollow('other', older.id)).toEqual({ following: false });
    expect(db.audits.some((row) => row.action === 'forum_topic_followed' && row.actorId === 'other')).toBe(true);
  });

  it('lets only a moderator pin or resolve a topic and keeps pinned topics first', async () => {
    const { forum, moderation } = harness();
    await forum.saveNickname('member', 'Defne');
    const topic = await forum.createTopic('member', 'cat-open', 'Sabitlenecek', 'Metin', now);
    await forum.createTopic('member', 'cat-open', 'Daha yeni', 'Metin', later);
    expect((await code(moderation.pinTopic('editor', topic.id, true))).code).toBe('forbidden');
    expect((await code(moderation.pinTopic('member', topic.id, true))).code).toBe('forbidden');
    expect(await moderation.pinTopic('mod', topic.id, true)).toEqual({ pinned: true });
    expect(await moderation.resolveTopic('mod', topic.id, true)).toEqual({ resolved: true });
    const listed = await forum.topics(null, undefined);
    expect(listed.items[0]?.id).toBe(topic.id);
    expect(listed.items[0]?.pinned).toBe(true);
    expect(listed.items[0]?.resolved).toBe(true);
    await moderation.pinTopic('mod', topic.id, false);
    expect((await forum.topics(null, undefined)).items[0]?.title).toBe('Daha yeni');
  });

  it('keeps another reply, restores a hidden topic and closes a report', async () => {
    const { forum, moderation, db } = harness();
    await forum.saveNickname('member', 'Defne');
    await forum.saveNickname('other', 'Ali');
    const topic = await forum.createTopic('member', 'cat-open', 'Soru', 'a'.repeat(300), now);
    const reply = await forum.createReply('member', topic.id, 'Yanıt metni', later);
    expect((await code(forum.deleteReply('other', reply.id, later))).code).toBe('forum_not_found');
    expect(db.replies.find((row) => row.id === reply.id)?.status).toBe('visible');
    const listed = await forum.topics(null, undefined);
    expect(listed.items[0]?.body).toBeUndefined();
    expect(listed.items[0]?.preview?.endsWith('…')).toBe(true);
    expect((listed.items[0]?.preview?.length ?? 0) < 200).toBe(true);
    const detail = await forum.topic(null, topic.id);
    expect(detail.topic?.body).toBe('a'.repeat(300));
    await moderation.hideTopic('mod', topic.id);
    expect((await code(moderation.restoreTopic('member', topic.id))).code).toBe('forbidden');
    expect(await moderation.restoreTopic('mod', topic.id, 'geri')).toEqual({ status: 'visible' });
    await forum.report('other', 'topic', topic.id, 'spam', 'not');
    const reportId = db.reports[0]?.id ?? '';
    expect((await code(moderation.resolveReport('member', reportId, 'kapat'))).code).toBe('forbidden');
    expect(await moderation.resolveReport('mod', reportId, 'incelendi')).toEqual({ status: 'resolved' });
    expect(JSON.stringify(await forum.topic('guest', topic.id))).not.toContain('member@example.com');
  });

  it('rejects an author id sent by the client', async () => {
    const pipe = new ValidationPipe({ whitelist: true, forbidNonWhitelisted: true, transform: true });
    await expect(pipe.transform(
      { categoryId: '66666666-0000-4000-8000-000000000002', title: 'Soru', body: 'Metin', authorUserId: 'member' },
      { type: 'body', metatype: SaveForumTopicDto },
    )).rejects.toThrow();
  });
});

describe('forum search index migrations', () => {
  it('does not drop the trigram indexes and keeps the Turkish fold function', () => {
    const root = new URL('../../prisma/migrations/', import.meta.url);
    const sql = readdirSync(root)
      .filter((name) => name !== 'migration_lock.toml')
      .map((name) => readFileSync(new URL(`${name}/migration.sql`, root), 'utf8'))
      .join('\n');
    expect(sql).toContain('CREATE INDEX "ForumTopic_title_trgm_idx"');
    expect(sql).toContain('CREATE INDEX "ForumTopic_body_trgm_idx"');
    expect(sql).toContain('CREATE OR REPLACE FUNCTION forum_search_fold');
    expect(sql).not.toMatch(/DROP INDEX[^;]*ForumTopic_(title|body)_trgm_idx/);
    expect(sql).not.toMatch(/DROP FUNCTION[^;]*forum_search_fold/);
  });
});

describe('forum reply threads', () => {
  it('replies to a comment, flattens the next reply, and keeps children after delete', async () => {
    const { db } = harness();
    const notices = {
      events: [] as ForumReplyNotice[],
      async onReply(event: ForumReplyNotice) {
        this.events.push(event);
      },
      async onLike() {
        return undefined;
      },
    };
    const forum = new ForumService(db, new ForumWriteLimit(), notices);
    await forum.saveNickname('member', 'Defne');
    await forum.saveNickname('other', 'Ali');
    await forum.saveNickname('editor', 'Ece');
    const topic = await forum.createTopic('member', 'cat-open', 'Soru', 'Metin', now);
    const root = await forum.createReply('other', topic.id, 'Ilk yorum', later);
    const child = await forum.createReply('editor', topic.id, 'Yoruma yanit', new Date('2026-10-03T13:01:00.000Z'), root.id);
    const nested = await forum.createReply('member', topic.id, 'Yanita yanit', new Date('2026-10-03T13:02:00.000Z'), child.id);
    expect(child?.parentReplyId).toBe(root.id);
    expect(child?.targetNickname).toBe('Ali');
    expect(nested?.parentReplyId).toBe(root.id);
    expect(nested?.targetNickname).toBe('Ece');
    expect(JSON.stringify(nested)).not.toContain('targetUserId');
    const roots = await forum.replies('guest', topic.id, 1, 20, { roots: true });
    expect(roots.items.map((item) => item.id)).toEqual([root.id]);
    expect(roots.items[0]?.replyCount).toBe(2);
    const thread = await forum.replies('guest', topic.id, 1, 1, { parentReplyId: root.id });
    expect(thread.items.map((item) => item.id)).toEqual([child.id]);
    expect(thread.hasMore).toBe(true);
    const rest = await forum.replies('guest', topic.id, 2, 1, { parentReplyId: root.id });
    expect(rest.items).toHaveLength(1);
    expect(rest.hasMore).toBe(false);
    await forum.like('member', 'reply', child.id);
    const liked = await forum.topic('member', topic.id);
    expect(liked.replies.find((item) => item.id === child.id)?.liked).toBe(true);
    await forum.report('member', 'reply', nested.id, 'spam', undefined);
    expect((await code(forum.report('member', 'reply', nested.id, 'spam', undefined))).code).toBe('forum_report');
    const otherTopic = await forum.createTopic('member', 'cat-open', 'Baska', 'Metin', now);
    expect((await code(forum.createReply('editor', otherTopic.id, 'kacak', later, root.id))).code).toBe('forum_not_found');
    expect((await code(forum.createReply('guest', topic.id, 'misafir', later, root.id))).code).toBe('forum_account');
    await forum.deleteReply('other', root.id, later);
    const after = await forum.replies('guest', topic.id, 1, 20, { roots: true });
    expect(after.items[0]?.id).toBe(root.id);
    expect(after.items[0]?.status).toBe('deleted');
    expect(after.items[0]?.body).toBe('');
    const still = await forum.replies('guest', topic.id, 1, 20, { parentReplyId: root.id });
    expect(still.items.map((item) => item.id)).toEqual([child.id, nested.id]);
    const missing = await forum.topic('guest', topic.id, 1, 20, { roots: true, focusReplyId: root.id });
    expect(missing.focus).toBeNull();
    expect(missing.topic?.id).toBe(topic.id);
    const seen = await forum.topic('guest', topic.id, 1, 20, { roots: true, focusReplyId: child.id });
    expect(seen.focus?.id).toBe(child.id);
    expect(seen.focus?.parentReplyId).toBe(root.id);
    expect(replyNoticeRecipients(notices.events[0]!)).toEqual(['member']);
    expect(replyNoticeRecipients(notices.events[1]!)).toEqual(['member', 'other']);
    expect(replyNoticeRecipients(notices.events[2]!)).toEqual(['editor']);
    expect(replyNoticeRecipients({
      replyId: '1',
      topicId: topic.id,
      authorUserId: 'other',
      topicAuthorUserId: 'member',
      parentAuthorUserId: 'other',
      body: 'kendi',
    })).toEqual(['member']);
  });

  it('lists only the signed-in member activity and keeps a direct reply unread until the topic opens', async () => {
    const { db, forum } = harness();
    await forum.saveNickname('member', 'Defne');
    await forum.saveNickname('other', 'Ali');
    const topic = await forum.createTopic('member', 'cat-open', 'Bulantı', 'Bugün zor geçti', now);
    const root = await forum.createReply('other', topic.id, 'Geçmiş olsun', later);
    const answer = await forum.createReply('member', topic.id, 'Sağ ol', new Date('2026-10-03T13:05:00.000Z'), root.id);
    const back = await forum.createReply('other', topic.id, 'Rica ederim', new Date('2026-10-03T13:06:00.000Z'), answer.id);
    expect((await code(forum.summary('guest'))).code).toBe('forum_account');
    const summary = await forum.summary('member');
    expect(summary.topicCount).toBe(1);
    expect(summary.replyCount).toBe(1);
    expect(summary.nickname).toBe('Defne');
    db.notices.push({
      userId: 'member',
      type: 'FORUM_REPLY',
      referenceId: `reply-to:${back.id}`,
      deepLink: `nur://forum/topic/${topic.id}/reply/${back.id}`,
      isRead: false,
    });
    const replies = await forum.directReplies('member');
    expect(replies.items.map((item) => item.id)).toEqual([back.id]);
    expect(replies.items[0]?.read).toBe(false);
    expect(replies.items[0]?.topicTitle).toBe('Bulantı');
    expect((await forum.directReplies('other')).items.map((item) => item.id)).toEqual([answer.id]);
    const own = await forum.createReply('member', topic.id, 'Kendime', new Date('2026-10-03T13:07:00.000Z'), answer.id);
    expect((await forum.directReplies('member')).items.map((item) => item.id)).not.toContain(own.id);
    expect((await forum.myTopics('member')).items[0]?.unread).toBe(true);
    await forum.topic('member', topic.id);
    expect((await forum.summary('member')).unreadReplyCount).toBe(0);
    expect((await forum.directReplies('member')).items[0]?.read).toBe(true);
    expect(forumUnreadMarks([{
      type: 'FORUM_FOLLOWING',
      referenceId: `follow:${back.id}`,
      deepLink: `nur://forum/topic/${topic.id}`,
    }]).followedTopicIds).toEqual([topic.id]);
  });
});

describe('forum admin delete', () => {
  it('deletes a reply and a topic only with forum.delete, for every author, and closes their reports', async () => {
    const { forum, moderation, db } = harness();
    db.grants.set('cleaner', ['forum.delete']);
    await forum.saveNickname('member', 'Defne');
    await forum.saveNickname('other', 'Ali');
    const topic = await forum.createTopic('member', 'cat-open', 'Silinecek konu', 'Govde', now);
    const first = await forum.createReply('other', topic.id, 'Yorum 1', later);
    const second = await forum.createReply('other', topic.id, 'Yorum 2', later);
    await forum.report('member', 'reply', first.id, 'spam', '');
    await forum.report('member', 'reply', second.id, 'spam', '');
    await forum.report('other', 'topic', topic.id, 'spam', '');

    expect((await code(moderation.deleteReply('mod', first.id))).code).toBe('forbidden');
    expect((await code(moderation.deleteTopic('mod', topic.id))).code).toBe('forbidden');
    expect((await code(moderation.hideTopic('cleaner', topic.id))).code).toBe('forbidden');

    expect(await moderation.deleteReply('cleaner', first.id, 'uygunsuz')).toEqual({ status: 'deleted', closedReports: 1 });
    expect(db.topics[0]?.replyCount).toBe(1);
    expect((await forum.topic('guest', topic.id)).replies.map((row) => row.id)).toEqual([second.id]);
    expect((await code(moderation.restoreReply('mod', first.id))).code).toBe('forum_not_found');

    await moderation.hideTopic('mod', topic.id);
    expect(await moderation.deleteTopic('cleaner', topic.id)).toEqual({ status: 'deleted', closedReports: 2 });
    expect((await code(forum.topic('member', topic.id))).code).toBe('forum_not_found');
    expect((await moderation.catalog('cleaner', {}, now)).items).toEqual([]);
    expect((await code(moderation.deleteTopic('cleaner', topic.id))).code).toBe('forum_not_found');
    expect((await moderation.board('cleaner', now)).openReports).toBe(0);
    expect(db.audits.filter((row) => row.action.endsWith('_deleted')).map((row) => [row.action, row.actorId, row.note])).toEqual([
      ['forum_reply_deleted', 'cleaner', 'deleted;reason=uygunsuz'],
      ['forum_topic_deleted', 'cleaner', 'deleted'],
    ]);
  });
});

describe('forum admin catalog', () => {
  it('lists a topic with visible replies and drops a hidden reply from the public count', async () => {
    const { forum, moderation, db } = harness();
    await forum.saveNickname('member', 'Defne');
    await forum.saveNickname('other', 'Ali');
    const topic = await forum.createTopic('member', 'cat-open', 'TEST ADMIN FORUM KONUSU', 'Govde', now);
    const first = await forum.createReply('other', topic.id, 'Yorum 1', new Date('2026-10-03T13:00:00.000Z'));
    const second = await forum.createReply('other', topic.id, 'Yorum 2', new Date('2026-10-03T13:01:00.000Z'));
    const third = await forum.createReply('other', topic.id, 'Yorum 3', new Date('2026-10-03T13:02:00.000Z'));
    const listed = await moderation.catalog('mod', {}, now);
    expect(listed.items.map((item) => item.title)).toEqual(['TEST ADMIN FORUM KONUSU']);
    expect(listed.items[0]?.replyCount).toBe(3);
    expect(listed.items[0]?.author.nickname).toBe('Defne');
    expect(listed.items[0]).not.toHaveProperty('replies');
    const detail = await moderation.catalogTopic('mod', topic.id, {});
    expect(detail.replies.map((item) => item.body)).toEqual(['Yorum 1', 'Yorum 2', 'Yorum 3']);
    await moderation.hideReply('mod', second.id, 'uygunsuz');
    const after = await moderation.catalogTopic('mod', topic.id, {});
    expect(after.replies.map((item) => item.id)).toEqual([first.id, third.id]);
    expect(after.topic.replyCount).toBe(2);
    const again = await moderation.catalog('mod', {}, now);
    expect(again.items[0]?.replyCount).toBe(2);
    const publicRead = await forum.topic('guest', topic.id);
    expect(publicRead.replies.map((item) => item.id)).not.toContain(second.id);
    expect(publicRead.topic?.replyCount).toBe(2);
    const hidden = await moderation.catalogTopic('mod', topic.id, { includeHidden: true });
    expect(hidden.replies.find((item) => item.id === second.id)?.status).toBe('hidden');
    expect((await code(moderation.catalog('editor', {}))).code).toBe('forbidden');
    expect((await code(moderation.hideReply('editor', first.id, ''))).code).toBe('forbidden');
    expect(db.audits.some((item) => item.action === 'forum_reply_hidden' && item.targetId === second.id && item.actorId === 'mod')).toBe(true);
    const profile = db.profiles.find((item) => item.userId === 'member');
    if (profile) {
      profile.nickname = 'Eski üye';
    }
    const retired = await moderation.catalog('mod', {}, now);
    expect(retired.items[0]?.id).toBe(topic.id);
    expect(retired.items[0]?.author.nickname).toBe('Eski üye');
    expect(db.topics.some((item) => item.id === topic.id)).toBe(true);
    expect(db.replies.some((item) => item.id === third.id)).toBe(true);
    await forum.report('other', 'reply', third.id, 'spam', 'kısa');
    const reported = await moderation.catalog('mod', { reported: true }, now);
    expect(reported.items.map((item) => item.id)).toEqual([topic.id]);
    expect(reported.items[0]?.reportCount).toBe(1);
    const reports = await moderation.catalogReports('mod', topic.id, 'reply', third.id);
    expect(reports.items).toHaveLength(1);
    expect(JSON.stringify(reports)).not.toContain('other@example.com');
    const board = await moderation.board('mod', now);
    expect(board.topics).toBe(1);
    expect(board.replies).toBe(2);
    expect(board.todayTopics).toBe(1);
    expect(board.openReports).toBe(1);
  });
});

describe('forum public http', () => {
  let app: INestApplication;
  const db = new MemoryForumDb();
  let visibleId = '';
  let hiddenId = '';

  beforeAll(async () => {
    db.accounts.set('member', { status: 'active', email: 'member@example.com' });
    db.accounts.set('mod', { status: 'active', email: 'mod@example.com' });
    db.grants.set('mod', ['forum.moderate']);
    db.categories.push({ id: 'cat-open', slug: 'belirtiler', name: 'Belirtiler', description: null, sortOrder: 1, active: true });
    const forum = new ForumService(db, new ForumWriteLimit());
    const moderation = new ForumModerationService(db);
    await forum.saveNickname('member', 'Defne');
    visibleId = (await forum.createTopic('member', 'cat-open', 'Acik konu', 'Herkes okur', now)).id;
    hiddenId = (await forum.createTopic('member', 'cat-open', 'Gizli konu', 'Gizli govde', now)).id;
    await moderation.hideTopic('mod', hiddenId, 'gerekce metni');
    const moduleRef = await Test.createTestingModule({
      controllers: [ForumController],
      providers: [
        { provide: FORUM_DB, useValue: db },
        ForumWriteLimit,
        ForumService,
        AccessTokenGuard,
        OptionalAccessTokenGuard,
        { provide: TokenService, useValue: { readAccess: () => Promise.reject(identityErrors.invalidAccessToken()) } },
        { provide: IDENTITY_STORE, useValue: {} },
      ],
    }).compile();
    app = moduleRef.createNestApplication();
    configureApp(app, ['http://localhost:3000']);
    await app.init();
  });

  afterAll(async () => {
    await app.close();
  });

  it('reads categories, topics and a public topic without a token', async () => {
    const server = app.getHttpServer();
    const categories = await request(server).get('/api/v1/forum/categories');
    const topics = await request(server).get('/api/v1/forum/topics');
    const detail = await request(server).get(`/api/v1/forum/topics/${visibleId}`);
    expect(categories.status).toBe(200);
    expect(topics.status).toBe(200);
    expect(detail.status).toBe(200);
    expect(JSON.stringify(topics.body)).not.toContain('Gizli konu');
    expect(JSON.stringify(detail.body)).not.toContain('gerekce metni');
    expect(JSON.stringify(detail.body)).not.toContain('member@example.com');
  });

  it('requires a session for writes and hides a removed topic', async () => {
    const server = app.getHttpServer();
    expect((await request(server).post('/api/v1/forum/topics').send({})).status).toBe(401);
    expect((await request(server).post(`/api/v1/forum/topics/${visibleId}/replies`).send({ body: 'Yanıt' })).status).toBe(401);
    expect((await request(server).post('/api/v1/forum/likes').send({})).status).toBe(401);
    expect((await request(server).post('/api/v1/forum/reports').send({})).status).toBe(401);
    expect((await request(server).post(`/api/v1/forum/topics/${visibleId}/follow`)).status).toBe(401);
    expect((await request(server).delete(`/api/v1/forum/topics/${visibleId}/follow`)).status).toBe(401);
    expect((await request(server).get('/api/v1/forum/following')).status).toBe(401);
    const hidden = await request(server).get(`/api/v1/forum/topics/${hiddenId}`);
    expect(hidden.status).toBe(404);
    expect(JSON.stringify(hidden.body)).not.toContain('Gizli govde');
    expect(JSON.stringify(hidden.body)).not.toContain('gerekce metni');
    expect((await request(server).get('/api/v1/forum/topics').set('Authorization', 'Bearer bozuk')).status).toBe(401);
  });
});
