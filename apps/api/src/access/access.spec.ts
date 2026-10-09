import { allows, SUPER_ADMIN_ROLE } from '@yonababy/shared';
import { describe, expect, it } from 'vitest';
import { ApiError } from '../common/api-error.js';
import { ForumWriteLimit } from '../forum/forum-write-limit.js';
import { ForumModerationService } from '../forum/forum-moderation.service.js';
import { ForumService } from '../forum/forum.service.js';
import { MemoryForumDb } from '../forum/memory-forum.db.js';
import { AccessService } from './access.service.js';
import { MemoryAccessStore } from './memory-access.store.js';

const now = new Date('2026-10-04T12:00:00.000Z');

function world() {
  const store = new MemoryAccessStore();
  for (const user of [
    ['member', 'member@example.com', 'Ada'],
    ['viewer', 'viewer@example.com', 'Goren'],
    ['mod', 'mod@example.com', 'Mod'],
    ['cats', 'cats@example.com', 'Kat'],
    ['clerk', 'clerk@example.com', 'Clerk'],
    ['root', 'root@example.com', 'Root'],
    ['root2', 'root2@example.com', 'Root2'],
  ] as const) {
    store.users.push({ id: user[0], email: user[1], displayName: user[2], avatarUrl: 'avatar' });
  }
  const access = new AccessService(store);
  const db = new MemoryForumDb();
  db.accounts.set('guest', { status: 'guest', email: null });
  db.accounts.set('member', { status: 'active', email: 'member@example.com' });
  db.grants.set('viewer', ['forum.view']);
  db.grants.set('mod', ['forum.moderate']);
  db.grants.set('cats', ['forum.category.manage']);
  db.categories.push({ id: 'cat', slug: 'genel', name: 'Genel', description: null, sortOrder: 1, active: true });
  const forum = new ForumService(db, new ForumWriteLimit());
  const moderation = new ForumModerationService(db);
  return { store, access, db, forum, moderation };
}

async function code(promise: Promise<unknown>): Promise<{ code: string }> {
  try {
    await promise;
    return { code: '' };
  } catch (error) {
    expect(error).toBeInstanceOf(ApiError);
    return (error as ApiError).getResponse() as { code: string };
  }
}

describe('access control', () => {
  it('gives super-admin every current and future permission without permission rows', () => {
    const snapshot = { direct: [], roleKeys: [SUPER_ADMIN_ROLE], granted: [] };
    expect(allows(snapshot, 'forum.view')).toBe(true);
    expect(allows(snapshot, 'permissions.manage')).toBe(true);
    expect(allows(snapshot, 'future.flag')).toBe(true);
    expect(allows({ direct: [], roleKeys: [], granted: ['forum.moderate'] }, 'forum.view')).toBe(true);
    expect(allows({ direct: ['forum.view'], roleKeys: [], granted: [] }, 'forum.moderate')).toBe(false);
  });

  it('blocks a normal user from moderation data and from granting super-admin', async () => {
    const { access, moderation, forum } = world();
    await forum.saveNickname('member', 'Ada');
    const topic = await forum.createTopic('member', 'cat', 'Konu', 'Metin', now);
    expect((await code(moderation.reports('member'))).code).toBe('forbidden');
    expect((await code(access.assign('member', 'member', 'super-admin', 'kendime'))).code).toBe('forbidden');
    expect((await forum.topic('guest', topic.id)).topic?.title).toBe('Konu');
    expect((await code(forum.createTopic('guest', 'cat', 'Yok', 'Metin', now))).code).toBe('forum_account');
  });

  it('lets forum.view read and blocks changes, while moderate can hide without leaking the reason', async () => {
    const { moderation, forum, db } = world();
    await forum.saveNickname('member', 'Ada');
    const topic = await forum.createTopic('member', 'cat', 'Konu', 'Metin', now);
    await forum.report('member', 'topic', topic.id, 'spam', 'gizli not');
    expect((await moderation.reports('viewer')).items).toHaveLength(1);
    expect((await code(moderation.hideTopic('viewer', topic.id, 'küfür'))).code).toBe('forbidden');
    expect((await code(moderation.createCategory('mod', 'Yeni', undefined, 3))).code).toBe('forbidden');
    await moderation.hideTopic('mod', topic.id, 'küfür');
    expect((await moderation.reports('mod')).items).toHaveLength(1);
    const publicRead = await forum.topic('member', topic.id);
    expect(JSON.stringify(publicRead)).not.toContain('küfür');
    expect((await code(forum.topic('guest', topic.id))).code).toBe('forum_not_found');
    expect(db.audits.some((row) => row.action === 'forum_topic_hidden' && row.note.includes('küfür'))).toBe(true);
  });

  it('lets category managers edit categories and clerks assign roles', async () => {
    const { access, moderation, store } = world();
    const created = await moderation.createCategory('cats', 'Yeni', 'Açıklama', 4);
    expect(created.name).toBe('Yeni');
    await store.assignRole({ userId: 'clerk', roleKey: 'access-manager', assignedBy: 'root', reason: 'test' });
    expect((await store.snapshot('clerk')).granted).toContain('permissions.manage');
    await access.assign('clerk', 'member', 'forum-moderator', 'moderasyon');
    expect((await access.userRoles('clerk', 'member')).roles.map((row) => row.roleKey)).toContain('forum-moderator');
    expect(store.audits.some((row) => row.action === 'access_role_assigned' && row.note.includes('before=none'))).toBe(true);
  });

  it('protects the last super-admin and records bootstrap', async () => {
    const { access, store } = world();
    await access.bootstrapFirst('root@example.com');
    expect((await code(access.bootstrapFirst('root2@example.com'))).code).toBe('access_bootstrap');
    expect((await code(access.revoke('root', 'root', 'super-admin', 'kendim'))).code).toBe('access_self');
    await access.assign('root', 'root2', 'super-admin', 'devir');
    await access.revoke('root', 'root2', 'super-admin', 'geri');
    expect((await code(access.revoke('root', 'root', 'super-admin', 'son'))).code).toBe('access_self');
    expect(await store.superAdminCount()).toBe(1);
    const bootstraps = store.audits.filter((row) => row.action === 'access_super_admin_bootstrapped');
    expect(bootstraps).toHaveLength(1);
    expect(bootstraps[0]?.note).toBe('before=none;after=super-admin;reason=İlk kurulum');
  });

  it('keeps forum rows and anonymizes a deleted account once', async () => {
    const { access, store } = world();
    store.direct.set('clerk', ['permissions.manage']);
    store.profiles.push({ userId: 'member', nickname: 'Ada', nicknameKey: 'ada' });
    store.topics.push({ id: 'topic-1', authorUserId: 'member' });
    store.replies.push({ id: 'reply-1', authorUserId: 'member' });
    store.likes.push({ userId: 'member' });
    store.deletionStatus.set('member', 'pending');
    const first = await access.completeDeletion('clerk', 'member', 'hesap kapandı');
    const second = await access.completeDeletion('clerk', 'member', 'hesap kapandı');
    expect(first.changed).toBe(true);
    expect(first.topicCount).toBe(1);
    expect(first.replyCount).toBe(1);
    expect(second.changed).toBe(false);
    expect(second.likeCount).toBe(1);
    expect(store.profiles[0]?.nickname).toBe('Eski üye');
    expect(store.users.find((user) => user.id === 'member')?.displayName).toBe('Eski üye');
    expect(store.deletionStatus.get('member')).toBe('completed');
    expect(store.audits.filter((row) => row.action === 'account_forum_anonymized')).toHaveLength(1);
    expect(store.topics.map((row) => row.id)).toEqual(['topic-1']);
    expect(store.replies.map((row) => row.id)).toEqual(['reply-1']);
    expect(store.users.find((user) => user.id === 'member')?.email).toBe('member@example.com');
  });

  it('closes an in-progress request and leaves another member untouched', async () => {
    const { access, store } = world();
    store.direct.set('clerk', ['permissions.manage']);
    store.profiles.push(
      { userId: 'member', nickname: 'Ada', nicknameKey: 'ada' },
      { userId: 'viewer', nickname: 'Goren', nicknameKey: 'goren' },
    );
    store.topics.push({ id: 'topic-1', authorUserId: 'member' }, { id: 'topic-2', authorUserId: 'viewer' });
    store.deletionStatus.set('member', 'in_progress');
    store.deletionStatus.set('viewer', 'pending');
    await access.completeDeletion('clerk', 'member', 'hesap kapandı');
    expect(store.profiles.find((row) => row.userId === 'viewer')?.nickname).toBe('Goren');
    expect(store.deletionStatus.get('viewer')).toBe('pending');
    expect(store.deletionStatus.get('member')).toBe('completed');
    expect(store.topics).toHaveLength(2);
  });

  it('keeps the account unchanged when completion fails, then succeeds on retry', async () => {
    const store = new MemoryAccessStore();
    store.users.push({ id: 'member', email: 'member@example.com', displayName: 'Ada', avatarUrl: 'avatar' });
    store.profiles.push({ userId: 'member', nickname: 'Ada', nicknameKey: 'ada' });
    store.topics.push({ id: 'topic-1', authorUserId: 'member' });
    store.deletionStatus.set('member', 'pending');
    store.direct.set('clerk', ['permissions.manage']);
    let fails = 1;
    const flaky = Object.assign(store, {
      retireAccount: async (userId: string) => {
        if (fails > 0) {
          fails -= 1;
          throw new Error('db down');
        }
        return MemoryAccessStore.prototype.retireAccount.call(store, userId);
      },
    });
    const access = new AccessService(flaky);
    await expect(access.completeDeletion('clerk', 'member', 'hesap kapandı')).rejects.toThrow('db down');
    expect(store.profiles[0]?.nickname).toBe('Ada');
    expect(store.deletionStatus.get('member')).toBe('pending');
    expect(store.audits.filter((row) => row.action === 'account_forum_anonymized')).toHaveLength(0);
    const second = await access.completeDeletion('clerk', 'member', 'hesap kapandı');
    expect(second.changed).toBe(true);
    expect(store.profiles[0]?.nickname).toBe('Eski üye');
    expect(store.deletionStatus.get('member')).toBe('completed');
    expect(store.topics[0]?.id).toBe('topic-1');
  });
});
