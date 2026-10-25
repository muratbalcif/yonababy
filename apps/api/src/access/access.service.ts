import { Inject, Injectable } from '@nestjs/common';
import {
  ACCESS_PERMISSIONS,
  SUPER_ADMIN_ROLE,
  allows,
  type AccessPermission,
} from '@yonababy/shared';
import { ApiError } from '../common/api-error.js';
import { ACCESS_STORE, type AccessStore } from './access.store.js';

const reasonLimit = 280;

@Injectable()
export class AccessService {
  constructor(@Inject(ACCESS_STORE) private readonly store: AccessStore) {}

  async session(userId: string) {
    const snapshot = await this.store.snapshot(userId);
    return {
      superAdmin: snapshot.roleKeys.includes(SUPER_ADMIN_ROLE),
      permissions: ACCESS_PERMISSIONS.filter((permission) => allows(snapshot, permission)),
    };
  }

  async roles(actorId: string) {
    await this.assert(actorId, 'permissions.manage');
    return { roles: await this.store.listRoles() };
  }

  async userRoles(actorId: string, userId: string) {
    await this.assert(actorId, 'permissions.manage');
    await this.requireUser(userId);
    return { roles: await this.store.listUserRoles(userId) };
  }

  async assign(actorId: string, userId: string, roleKey: string, reason: string) {
    await this.mutate(actorId, userId, roleKey, reason, 'assign');
  }

  async revoke(actorId: string, userId: string, roleKey: string, reason: string) {
    await this.mutate(actorId, userId, roleKey, reason, 'revoke');
  }

  async bootstrapFirst(email: string) {
    const userId = await this.store.findUserIdByEmail(email.trim().toLowerCase());
    if (!userId) {
      throw new ApiError(404, 'access_user', 'Super-admin için kullanıcı bulunamadı.');
    }
    if (await this.store.superAdminCount() > 0) {
      throw new ApiError(409, 'access_bootstrap', 'Super-admin zaten var. Devir kayıtlı atama ucundan yapılır.');
    }
    await this.store.assignRole({
      userId,
      roleKey: SUPER_ADMIN_ROLE,
      assignedBy: userId,
      reason: 'İlk kurulum',
    });
    await this.record(userId, 'access_super_admin_bootstrapped', userId, 'none', SUPER_ADMIN_ROLE, 'İlk kurulum');
  }

  async setPermissions(actorId: string, roleKey: string, permissions: string[], reason: string) {
    await this.assert(actorId, 'permissions.manage');
    const cleanReason = this.reason(reason);
    const role = (await this.store.listRoles()).find((item) => item.key === roleKey);
    if (!role) {
      throw new ApiError(404, 'access_role', 'Rol bulunamadı.');
    }
    if (role.system) {
      throw new ApiError(409, 'access_role', 'Super-admin izin satırına bağlanmaz.');
    }
    const next = [...new Set(permissions)];
    if (next.some((permission) => !ACCESS_PERMISSIONS.includes(permission as AccessPermission))) {
      throw new ApiError(400, 'access_permission', 'Tanımsız izin atanamaz.');
    }
    const before = role.permissions.join(',') || 'none';
    await this.store.setRolePermissions(roleKey, next);
    await this.record(actorId, 'access_role_permissions', roleKey, before, next.join(',') || 'none', cleanReason);
  }

  async history(actorId: string) {
    await this.assert(actorId, 'permissions.manage');
    return { items: await this.store.history() };
  }

  async completeDeletion(actorId: string, userId: string, reason: string) {
    await this.assert(actorId, 'permissions.manage');
    const cleanReason = this.reason(reason);
    await this.requireUser(userId);
    const result = await this.store.retireAccount(userId);
    if (result.changed) {
      await this.record(actorId, 'account_forum_anonymized', userId, 'profile', RETIRED_NOTE, cleanReason);
    }
    return result;
  }

  private async mutate(actorId: string, userId: string, roleKey: string, reason: string, action: 'assign' | 'revoke') {
    const cleanReason = this.reason(reason);
    await this.requireUser(userId);
    const role = (await this.store.listRoles()).find((item) => item.key === roleKey);
    if (!role) {
      throw new ApiError(404, 'access_role', 'Rol bulunamadı.');
    }
    const actor = await this.store.snapshot(actorId);
    if (roleKey === SUPER_ADMIN_ROLE) {
      if (!actor.roleKeys.includes(SUPER_ADMIN_ROLE)) {
        throw new ApiError(403, 'forbidden', 'Super-admin rolünü yalnız super-admin devredebilir.');
      }
    } else if (!allows(actor, 'permissions.manage')) {
      throw new ApiError(403, 'forbidden', 'Yetki atama izni yok.');
    }
    const current = await this.store.listUserRoles(userId);
    const has = current.some((row) => row.roleKey === roleKey);
    if (action === 'assign') {
      if (has) {
        throw new ApiError(409, 'access_role', 'Rol zaten atanmış.');
      }
      await this.store.assignRole({ userId, roleKey, assignedBy: actorId, reason: cleanReason });
      await this.record(actorId, 'access_role_assigned', userId, 'none', roleKey, cleanReason);
      return;
    }
    if (!has) {
      throw new ApiError(404, 'access_role', 'Kaldırılacak rol yok.');
    }
    if (roleKey === SUPER_ADMIN_ROLE && actorId === userId) {
      throw new ApiError(409, 'access_self', 'Super-admin kendi rolünü kaldıramaz.');
    }
    if (roleKey === SUPER_ADMIN_ROLE && await this.store.superAdminCount() <= 1) {
      throw new ApiError(409, 'access_last_admin', 'Son super-admin kaldırılmaz.');
    }
    await this.store.revokeRole(userId, roleKey);
    await this.record(actorId, 'access_role_revoked', userId, roleKey, 'none', cleanReason);
  }

  private async assert(userId: string, permission: AccessPermission) {
    const snapshot = await this.store.snapshot(userId);
    if (!allows(snapshot, permission)) {
      throw new ApiError(403, 'forbidden', 'Yetki yok.');
    }
  }

  private async requireUser(userId: string) {
    if (!await this.store.userExists(userId)) {
      throw new ApiError(404, 'access_user', 'Kullanıcı bulunamadı.');
    }
  }

  private reason(value: string) {
    const clean = value?.trim() ?? '';
    if (clean.length < 3 || clean.length > reasonLimit) {
      throw new ApiError(400, 'access_reason', 'Gerekçe 3 ile 280 karakter arasında olmalı.');
    }
    return clean;
  }

  private record(actorId: string, action: string, targetId: string, before: string, after: string, reason: string) {
    return this.store.audit({
      actorId,
      action,
      targetType: 'access',
      targetId,
      note: `before=${before};after=${after};reason=${reason}`,
    });
  }
}

const RETIRED_NOTE = 'anonymized';
