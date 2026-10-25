import { Injectable } from '@nestjs/common';
import {
  RETIRED_DISPLAY_NAME,
  retiredNicknameKey,
  type AccessSnapshot,
} from '@yonababy/shared';
import { PrismaClient } from '../generated/prisma/client.js';
import { ACTIVE_DELETION_STATUSES, DELETION_STATUS } from '../identity/identity.constants.js';
import type { AccessAudit, AccessStore, RetirementResult } from './access.store.js';

export async function loadAccess(prisma: PrismaClient, userId: string): Promise<AccessSnapshot> {
  const [directRows, memberships] = await Promise.all([
    prisma.staffPermission.findMany({ where: { userId } }),
    prisma.userRole.findMany({ where: { userId }, include: { role: { include: { permissions: true } } } }),
  ]);
  return {
    direct: directRows.map((row) => row.permission),
    roleKeys: memberships.map((row) => row.role.key),
    granted: memberships.flatMap((row) => row.role.permissions.map((item) => item.permission)),
  };
}

@Injectable()
export class PrismaAccessStore implements AccessStore {
  constructor(private readonly prisma: PrismaClient) {}

  snapshot(userId: string) {
    return loadAccess(this.prisma, userId);
  }

  async userExists(userId: string) {
    const user = await this.prisma.user.findUnique({ where: { id: userId }, select: { id: true } });
    return user !== null;
  }

  async findUserIdByEmail(email: string) {
    const user = await this.prisma.user.findUnique({ where: { email }, select: { id: true } });
    return user?.id ?? null;
  }

  async listRoles() {
    const rows = await this.prisma.role.findMany({ include: { permissions: true }, orderBy: { key: 'asc' } });
    return rows.map((row) => ({
      key: row.key,
      name: row.name,
      system: row.system,
      permissions: row.permissions.map((item) => item.permission),
    }));
  }

  async listUserRoles(userId: string) {
    const rows = await this.prisma.userRole.findMany({
      where: { userId },
      include: { role: true },
      orderBy: { createdAt: 'asc' },
    });
    return rows.map((row) => ({
      userId: row.userId,
      roleKey: row.role.key,
      assignedBy: row.assignedBy,
      reason: row.reason,
      createdAt: row.createdAt.toISOString(),
    }));
  }

  async superAdminCount() {
    return this.prisma.userRole.count({ where: { role: { key: 'super-admin' } } });
  }

  async assignRole(input: { userId: string; roleKey: string; assignedBy: string; reason: string }) {
    const role = await this.prisma.role.findUniqueOrThrow({ where: { key: input.roleKey } });
    await this.prisma.userRole.create({
      data: { userId: input.userId, roleId: role.id, assignedBy: input.assignedBy, reason: input.reason },
    });
  }

  async revokeRole(userId: string, roleKey: string) {
    const role = await this.prisma.role.findUniqueOrThrow({ where: { key: roleKey } });
    await this.prisma.userRole.delete({ where: { userId_roleId: { userId, roleId: role.id } } });
  }

  async setRolePermissions(roleKey: string, permissions: string[]) {
    const role = await this.prisma.role.findUniqueOrThrow({ where: { key: roleKey } });
    await this.prisma.$transaction([
      this.prisma.rolePermission.deleteMany({ where: { roleId: role.id } }),
      this.prisma.rolePermission.createMany({ data: permissions.map((permission) => ({ roleId: role.id, permission })) }),
    ]);
  }

  async audit(entry: Omit<AccessAudit, 'createdAt'>) {
    await this.prisma.auditLog.create({ data: entry });
  }

  async history() {
    const rows = await this.prisma.auditLog.findMany({
      where: { action: { startsWith: 'access_' } },
      orderBy: { createdAt: 'desc' },
      take: 100,
    });
    return rows.map((row) => ({
      actorId: row.actorId,
      action: row.action,
      targetType: row.targetType ?? 'access',
      targetId: row.targetId ?? '',
      note: row.note ?? '',
      createdAt: row.createdAt.toISOString(),
    }));
  }

  async retireAccount(userId: string): Promise<RetirementResult> {
    const key = retiredNicknameKey(userId);
    return this.prisma.$transaction(async (tx) => {
      const user = await tx.user.findUnique({ where: { id: userId } });
      const profile = await tx.forumProfile.findUnique({ where: { userId } });
      const [topicCount, replyCount, likeCount] = await Promise.all([
        tx.forumTopic.count({ where: { authorUserId: userId } }),
        tx.forumReply.count({ where: { authorUserId: userId } }),
        tx.forumLike.count({ where: { userId } }),
      ]);
      let changed = false;
      if (user && (user.displayName !== RETIRED_DISPLAY_NAME || user.avatarUrl !== null)) {
        await tx.user.update({ where: { id: userId }, data: { displayName: RETIRED_DISPLAY_NAME, avatarUrl: null } });
        changed = true;
      }
      if (profile && (profile.nickname !== RETIRED_DISPLAY_NAME || profile.nicknameKey !== key)) {
        await tx.forumProfile.update({ where: { userId }, data: { nickname: RETIRED_DISPLAY_NAME, nicknameKey: key } });
        changed = true;
      }
      const closed = await tx.accountDeletionRequest.updateMany({
        where: { userId, status: { in: [...ACTIVE_DELETION_STATUSES] } },
        data: {
          status: DELETION_STATUS.completed,
          completedAt: new Date(),
          processedAt: new Date(),
        },
      });
      if (closed.count > 0) {
        changed = true;
      }
      return { changed, topicCount, replyCount, likeCount };
    });
  }
}
