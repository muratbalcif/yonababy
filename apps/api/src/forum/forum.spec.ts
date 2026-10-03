import { ValidationPipe } from '@nestjs/common';
import { describe, expect, it } from 'vitest';
import { ApiError } from '../common/api-error.js';
import { SaveForumTopicDto } from './dto/forum.dto.js';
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

  it('caps a page at 20', async () => {
    const { forum } = harness();
    const page = await forum.topics('guest', undefined, 1, 100);
    expect(page.limit).toBe(20);
  });

  it('rejects an author id sent by the client', async () => {
    const pipe = new ValidationPipe({ whitelist: true, forbidNonWhitelisted: true, transform: true });
    await expect(pipe.transform(
      { categoryId: '66666666-0000-4000-8000-000000000002', title: 'Soru', body: 'Metin', authorUserId: 'member' },
      { type: 'body', metatype: SaveForumTopicDto },
    )).rejects.toThrow();
  });
});
