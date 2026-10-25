import { describe, expect, it } from 'vitest';
import { forumTextMatches } from './forum.db.js';
import { FORUM_EDITORIAL_ACCOUNTS } from './forum-editorial.js';
import { FORUM_STARTER_CATEGORIES, FORUM_STARTER_TOPICS, type ForumStarterCategorySlug } from './forum-starter.content.js';
import {
  applyForumStarter,
  assertForumStarterContent,
  describeForumStarter,
  forumStarterMode,
  planForumStarter,
  type ForumStarterStore,
} from './forum-starter.js';
import { ForumService } from './forum.service.js';
import { ForumWriteLimit } from './forum-write-limit.js';
import { ForumModerationService } from './forum-moderation.service.js';
import { MemoryForumDb } from './memory-forum.db.js';
import { ApiError } from '../common/api-error.js';

const categoryIds = new Map<ForumStarterCategorySlug, string>([
  ['belirtiler', '66666666-0000-4000-8000-000000000002'],
  ['gebelik-haftalari', '66666666-0000-4000-8000-000000000001'],
  ['beslenme-ve-gunluk-yasam', '66666666-0000-4000-8000-000000000003'],
  ['doktor-kontrolleri', '66666666-0000-4000-8000-000000000004'],
  ['doguma-hazirlik', '66666666-0000-4000-8000-000000000005'],
  ['duygular', '66666666-0000-4000-8000-000000000006'],
  ['genel-sohbet', '66666666-0000-4000-8000-000000000007'],
]);

function emptyExisting() {
  return {
    topicIds: new Set<string>(),
    replyIds: new Set<string>(),
    userIds: new Set<string>(),
    categoryIds,
  };
}

describe('forum starter', () => {
  it('prepares 30 topics and two to four replies on the existing categories', () => {
    assertForumStarterContent();
    const replies = FORUM_STARTER_TOPICS.reduce((sum, topic) => sum + topic.replies.length, 0);
    expect(replies).toBeGreaterThanOrEqual(90);
    expect(replies).toBeLessThanOrEqual(120);
    expect(new Set(FORUM_STARTER_TOPICS.map((topic) => topic.slug))).toEqual(new Set(Object.keys(FORUM_STARTER_CATEGORIES)));
    const labels = Object.values(FORUM_STARTER_CATEGORIES).join(' ');
    for (const name of ['Gebelik belirtileri', 'İlk trimester', 'ikinci trimester', 'üçüncü trimester', 'bebek gelişimi', 'Gebelikte beslenme', 'Doğum hazırlığı', 'Bebek isimleri', 'Manevi destek', 'eş ve aile']) {
      expect(labels).toContain(name);
    }
    const text = FORUM_STARTER_TOPICS.flatMap((topic) => [topic.title, topic.body, ...topic.replies.map((reply) => reply.body)]).join('\n');
    expect(text).toMatch(/[çğıöşüÇĞİÖŞÜ]/);
    for (const phrase of ['ben hamileyim', 'doğum yaptım', 'bebeğim', 'benim gebeliğim', 'kesin tedavi']) {
      expect(text.toLocaleLowerCase('tr-TR')).not.toContain(phrase);
    }
    const lengths = FORUM_STARTER_TOPICS.flatMap((topic) => topic.replies.map((reply) => reply.body.length));
    expect(Math.min(...lengths)).toBeLessThan(Math.max(...lengths));
  });

  it('skips an existing starter row and leaves a member topic untouched', async () => {
    const first = planForumStarter(emptyExisting());
    expect(first.topics).toHaveLength(30);
    expect(first.replies.length).toBeGreaterThanOrEqual(90);
    expect(first.accounts.map((account) => account.nickname)).toEqual(['Yonababy Editör', 'Yonababy Rehber', 'Yonababy Ekibi']);
    const again = planForumStarter({
      ...emptyExisting(),
      topicIds: new Set(first.topics.map((topic) => topic.id)),
      replyIds: new Set(first.replies.map((reply) => reply.id)),
      userIds: new Set(FORUM_EDITORIAL_ACCOUNTS.map((account) => account.id)),
    });
    expect(again.topics).toEqual([]);
    expect(again.replies).toEqual([]);
    expect(again.accounts).toEqual([]);
    const store = new MemoryStarter();
    store.topics.set('member-topic', { id: 'member-topic', body: 'Üyenin kendi konusu', likeCount: 4 });
    store.replies.set('member-reply', { id: 'member-reply', body: 'Üyenin kendi cevabı' });
    await applyForumStarter(store);
    await applyForumStarter(store);
    expect(store.topics.get('member-topic')).toEqual({ id: 'member-topic', body: 'Üyenin kendi konusu', likeCount: 4 });
    expect(store.replies.get('member-reply')?.body).toBe('Üyenin kendi cevabı');
    expect(store.insertedTopics).toBe(30);
    expect(store.topics.size).toBe(31);
    expect([...store.topics.values()].filter((topic) => topic.id !== 'member-topic').every((topic) => topic.likeCount === 0)).toBe(true);
  });

  it('lists, searches and pages the editorial topics without writing production', async () => {
    expect(forumStarterMode({})).toEqual({ mode: 'dry-run' });
    expect(forumStarterMode({ FORUM_STARTER_CONFIRM: 'yes', NODE_ENV: 'production' }).mode).toBe('refused');
    expect(forumStarterMode({ FORUM_STARTER_CONFIRM: 'yes', DATABASE_URL: 'postgresql://yonababy:yonababy@127.0.0.1:55432/yonababy' }).mode).toBe('write');
    expect(describeForumStarter()).toContain('Yonababy Editör');
    const db = new MemoryForumDb();
    for (const [slug, id] of categoryIds) {
      db.categories.push({ id, slug, name: slug, description: null, sortOrder: 1, active: true });
    }
    db.accounts.set('member', { status: 'active', email: 'member@example.com' });
    db.topics.push({
      id: 'member-topic',
      categoryId: categoryIds.get('genel-sohbet') ?? '',
      authorUserId: 'member',
      title: 'Üyenin sorusu',
      body: 'Bu satır silinmesin',
      status: 'visible',
      replyCount: 0,
      likeCount: 2,
      pinned: false,
      resolved: false,
      lastActivityAt: '2026-10-13T08:00:00.000Z',
      createdAt: '2026-10-13T08:00:00.000Z',
      updatedAt: '2026-10-13T08:00:00.000Z',
    });
    const applied = await applyForumStarter(new MemoryForumStarter(db));
    const forum = new ForumService(db, new ForumWriteLimit());
    const page = await forum.topics(null, undefined, 1, 20, undefined, 'latest');
    expect(page.items).toHaveLength(20);
    expect(page.hasMore).toBe(true);
    const next = await forum.topics(null, undefined, 2, 20);
    expect(next.items.length).toBeGreaterThan(0);
    const found = await forum.topics(null, undefined, 1, 20, 'ışık');
    expect(found.items.some((item) => item.title.includes('Işık'))).toBe(true);
    expect(forumTextMatches({ title: 'Işık', body: '' }, 'ışık')).toBe(true);
    const sample = applied.topics[0];
    expect(sample).toBeDefined();
    const detail = await forum.topic(null, sample?.id ?? '');
    expect(detail.topic?.author.nickname).toBe(FORUM_STARTER_TOPICS.find((topic) => topic.id === sample?.id)?.nickname);
    expect(detail.topic?.author.editorial).toBe(true);
    expect(detail.replies.length).toBeGreaterThanOrEqual(2);
    expect(detail.replies.every((reply) => reply.author.editorial)).toBe(true);
    expect(db.topics.find((topic) => topic.id === 'member-topic')?.body).toBe('Bu satır silinmesin');
    expect(db.topics.find((topic) => topic.id === 'member-topic')?.likeCount).toBe(2);
  });

  it('lets a moderator edit only editorial text', async () => {
    const db = new MemoryForumDb();
    db.accounts.set('mod', { status: 'active', email: 'mod@example.com' });
    db.accounts.set('editor', { status: 'active', email: 'editor@example.com' });
    db.grants.set('mod', ['forum.moderate']);
    db.grants.set('editor', ['content.publish']);
    for (const [slug, id] of categoryIds) {
      db.categories.push({ id, slug, name: slug, description: null, sortOrder: 1, active: true });
    }
    await applyForumStarter(new MemoryForumStarter(db));
    const moderation = new ForumModerationService(db);
    const topicId = FORUM_STARTER_TOPICS[0]?.id ?? '';
    await moderation.editTopic('mod', topicId, 'Düzenlenmiş başlık', 'Düzenlenmiş editoryal metin yeterince açık kalsın.');
    expect(db.topics.find((topic) => topic.id === topicId)?.title).toBe('Düzenlenmiş başlık');
    db.topics.push({
      id: 'member-topic',
      categoryId: categoryIds.get('belirtiler') ?? '',
      authorUserId: 'member',
      title: 'Üye',
      body: 'Dokunulmaz',
      status: 'visible',
      replyCount: 0,
      likeCount: 0,
      pinned: false,
      resolved: false,
      lastActivityAt: '2026-10-13T08:00:00.000Z',
      createdAt: '2026-10-13T08:00:00.000Z',
      updatedAt: '2026-10-13T08:00:00.000Z',
    });
    await expect(moderation.editTopic('mod', 'member-topic', 'Başka', 'Bu metin değişmemeli ve yeterince uzun.')).rejects.toBeInstanceOf(ApiError);
    await expect(moderation.editTopic('editor', topicId, 'Yetkisiz', 'Bu metin de değişmemeli ve yeterince uzun.')).rejects.toBeInstanceOf(ApiError);
    expect(db.topics.find((topic) => topic.id === 'member-topic')?.body).toBe('Dokunulmaz');
    const replyId = FORUM_STARTER_TOPICS[0]?.replies[0]?.id ?? '';
    await moderation.editReply('mod', replyId, 'Kısa ve genel bir düzenleme.');
    expect(db.replies.find((reply) => reply.id === replyId)?.body).toBe('Kısa ve genel bir düzenleme.');
    await moderation.hideTopic('mod', topicId);
    expect(db.topics.find((topic) => topic.id === topicId)?.status).toBe('hidden');
    await moderation.restoreTopic('mod', topicId);
    expect(db.topics.find((topic) => topic.id === topicId)?.status).toBe('visible');
  });
});

class MemoryStarter implements ForumStarterStore {
  topics = new Map<string, { id: string; body: string; likeCount: number }>();
  replies = new Map<string, { id: string; body: string }>();
  users = new Set<string>();
  insertedTopics = 0;

  categoryIds() {
    return Promise.resolve(new Map(categoryIds));
  }

  userIds(ids: string[]) {
    return Promise.resolve(new Set(ids.filter((id) => this.users.has(id))));
  }

  topicIds(ids: string[]) {
    return Promise.resolve(new Set(ids.filter((id) => this.topics.has(id))));
  }

  replyIds(ids: string[]) {
    return Promise.resolve(new Set(ids.filter((id) => this.replies.has(id))));
  }

  insertAccount(account: { id: string }) {
    this.users.add(account.id);
    return Promise.resolve();
  }

  insertTopic(topic: { id: string; body: string }) {
    this.topics.set(topic.id, { id: topic.id, body: topic.body, likeCount: 0 });
    this.insertedTopics += 1;
    return Promise.resolve();
  }

  insertReply(reply: { id: string; body: string }) {
    this.replies.set(reply.id, { id: reply.id, body: reply.body });
    return Promise.resolve();
  }

  incrementReplyCount() {
    return Promise.resolve();
  }
}

class MemoryForumStarter implements ForumStarterStore {
  constructor(private readonly db: MemoryForumDb) {}

  categoryIds() {
    const map = new Map<ForumStarterCategorySlug, string>();
    for (const [slug, id] of categoryIds) {
      if (this.db.categories.some((category) => category.id === id && category.slug === slug)) {
        map.set(slug, id);
      }
    }
    return Promise.resolve(map);
  }

  userIds(ids: string[]) {
    return Promise.resolve(new Set(ids.filter((id) => this.db.accounts.has(id))));
  }

  topicIds(ids: string[]) {
    const known = new Set(this.db.topics.map((topic) => topic.id));
    return Promise.resolve(new Set(ids.filter((id) => known.has(id))));
  }

  replyIds(ids: string[]) {
    const known = new Set(this.db.replies.map((reply) => reply.id));
    return Promise.resolve(new Set(ids.filter((id) => known.has(id))));
  }

  insertAccount(account: { id: string; nickname: string; nicknameKey: string }) {
    this.db.accounts.set(account.id, { status: 'active', email: null });
    this.db.profiles.push({ userId: account.id, nickname: account.nickname, nicknameKey: account.nicknameKey });
    return Promise.resolve();
  }

  insertTopic(topic: { id: string; categoryId: string; authorUserId: string; title: string; body: string; replyCount: number; createdAt: string }) {
    this.db.topics.push({
      id: topic.id,
      categoryId: topic.categoryId,
      authorUserId: topic.authorUserId,
      title: topic.title,
      body: topic.body,
      status: 'visible',
      replyCount: topic.replyCount,
      likeCount: 0,
      pinned: false,
      resolved: false,
      lastActivityAt: topic.createdAt,
      createdAt: topic.createdAt,
      updatedAt: topic.createdAt,
    });
    return Promise.resolve();
  }

  insertReply(reply: { id: string; topicId: string; authorUserId: string; body: string; createdAt: string }) {
    this.db.replies.push({
      id: reply.id,
      topicId: reply.topicId,
      authorUserId: reply.authorUserId,
      parentReplyId: null,
      targetUserId: null,
      targetNickname: null,
      body: reply.body,
      status: 'visible',
      likeCount: 0,
      createdAt: reply.createdAt,
      updatedAt: reply.createdAt,
    });
    return Promise.resolve();
  }

  incrementReplyCount(topicId: string) {
    const topic = this.db.topics.find((item) => item.id === topicId);
    if (topic) topic.replyCount += 1;
    return Promise.resolve();
  }
}
