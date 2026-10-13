import {
  RETIRED_DISPLAY_NAME,
  retiredNicknameKey,
  type AccessSnapshot,
} from '@yonababy/shared';
import { ACTIVE_DELETION_STATUSES, DELETION_STATUS } from '../identity/identity.constants.js';
import type {
  AccessAudit,
  AccessStore,
  RetirementResult,
  RoleRecord,
  UserRoleRecord,
} from './access.store.js';

type UserRow = { id: string; email: string | null; displayName: string | null; avatarUrl: string | null };

export class MemoryAccessStore implements AccessStore {
  users: UserRow[] = [];
  direct = new Map<string, string[]>();
  roles: RoleRecord[] = [
    { key: 'super-admin', name: 'Super-admin', system: true, permissions: [] },
    { key: 'forum-viewer', name: 'Forum görüntüleme', system: false, permissions: ['forum.view'] },
    { key: 'forum-moderator', name: 'Forum moderasyon', system: false, permissions: ['forum.moderate'] },
    { key: 'forum-category', name: 'Forum kategori', system: false, permissions: ['forum.category.manage', 'forum.question.manage'] },
    { key: 'forum-questions', name: 'Forum hazır sorular', system: false, permissions: ['forum.question.manage'] },
    { key: 'access-manager', name: 'Yetki yönetimi', system: false, permissions: ['permissions.manage'] },
  ];
  memberships: UserRoleRecord[] = [];
  audits: AccessAudit[] = [];
  profiles: Array<{ userId: string; nickname: string; nicknameKey: string }> = [];
  topics: Array<{ id: string; authorUserId: string }> = [];
  replies: Array<{ id: string; authorUserId: string }> = [];
  likes: Array<{ userId: string }> = [];
  deletionStatus = new Map<string, string>();

  async snapshot(userId: string): Promise<AccessSnapshot> {
    const roleKeys = this.memberships.filter((row) => row.userId === userId).map((row) => row.roleKey);
    const granted = this.roles
      .filter((role) => roleKeys.includes(role.key))
      .flatMap((role) => role.permissions);
    return { direct: this.direct.get(userId) ?? [], roleKeys, granted };
  }

  async userExists(userId: string) {
    return this.users.some((user) => user.id === userId);
  }

  async findUserIdByEmail(email: string) {
    return this.users.find((user) => user.email === email.toLowerCase())?.id ?? null;
  }

  async listRoles() {
    return this.roles.map((role) => ({ ...role, permissions: [...role.permissions] }));
  }

  async listUserRoles(userId: string) {
    return this.memberships.filter((row) => row.userId === userId);
  }

  async superAdminCount() {
    return new Set(this.memberships.filter((row) => row.roleKey === 'super-admin').map((row) => row.userId)).size;
  }

  async assignRole(input: { userId: string; roleKey: string; assignedBy: string; reason: string }) {
    this.memberships.push({ ...input, createdAt: new Date().toISOString() });
  }

  async revokeRole(userId: string, roleKey: string) {
    this.memberships = this.memberships.filter((row) => !(row.userId === userId && row.roleKey === roleKey));
  }

  async setRolePermissions(roleKey: string, permissions: string[]) {
    const role = this.roles.find((item) => item.key === roleKey);
    if (!role || role.system) {
      return;
    }
    role.permissions = [...permissions];
  }

  async audit(entry: Omit<AccessAudit, 'createdAt'>) {
    this.audits.push({ ...entry, createdAt: new Date().toISOString() });
  }

  async history() {
    return [...this.audits];
  }

  async retireAccount(userId: string): Promise<RetirementResult> {
    const user = this.users.find((item) => item.id === userId);
    const profile = this.profiles.find((item) => item.userId === userId);
    const key = retiredNicknameKey(userId);
    let changed = false;
    if (user && (user.displayName !== RETIRED_DISPLAY_NAME || user.avatarUrl !== null)) {
      user.displayName = RETIRED_DISPLAY_NAME;
      user.avatarUrl = null;
      changed = true;
    }
    if (profile && (profile.nickname !== RETIRED_DISPLAY_NAME || profile.nicknameKey !== key)) {
      profile.nickname = RETIRED_DISPLAY_NAME;
      profile.nicknameKey = key;
      changed = true;
    }
    const status = this.deletionStatus.get(userId);
    if (status && (ACTIVE_DELETION_STATUSES as readonly string[]).includes(status)) {
      this.deletionStatus.set(userId, DELETION_STATUS.completed);
      changed = true;
    }
    return {
      changed,
      topicCount: this.topics.filter((row) => row.authorUserId === userId).length,
      replyCount: this.replies.filter((row) => row.authorUserId === userId).length,
      likeCount: this.likes.filter((row) => row.userId === userId).length,
    };
  }
}
