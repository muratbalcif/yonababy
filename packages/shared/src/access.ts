import { STAFF_PERMISSIONS } from './editorial.js';

export const FORUM_PERMISSIONS = [
  'forum.view',
  'forum.moderate',
  'forum.delete',
  'forum.category.manage',
  'forum.question.manage',
] as const;

export const NOTIFICATION_PERMISSIONS = [
  'notifications.config.view',
  'notifications.config.manage',
  'notifications.devices.view',
  'notifications.send',
] as const;

export const ACCESS_PERMISSIONS = [
  ...FORUM_PERMISSIONS,
  'permissions.manage',
  'analytics.view',
  ...NOTIFICATION_PERMISSIONS,
  ...STAFF_PERMISSIONS,
] as const;

export type AccessPermission = (typeof ACCESS_PERMISSIONS)[number];

export const SUPER_ADMIN_ROLE = 'super-admin';
export const RETIRED_DISPLAY_NAME = 'Eski üye';

export const PERMISSION_IMPLICATIONS: Record<string, readonly string[]> = {
  'forum.moderate': ['forum.view'],
  'forum.delete': ['forum.view'],
  'forum.category.manage': ['forum.question.manage'],
  'notifications.config.manage': ['notifications.config.view'],
};

export type AccessSnapshot = {
  direct: readonly string[];
  roleKeys: readonly string[];
  granted: readonly string[];
};

export function isSuperAdmin(roleKeys: readonly string[]): boolean {
  return roleKeys.includes(SUPER_ADMIN_ROLE);
}

export function allows(snapshot: AccessSnapshot, permission: string): boolean {
  if (isSuperAdmin(snapshot.roleKeys)) {
    return true;
  }
  const held = new Set([...snapshot.direct, ...snapshot.granted]);
  if (held.has(permission)) {
    return true;
  }
  return Object.entries(PERMISSION_IMPLICATIONS).some(
    ([source, implied]) => held.has(source) && implied.includes(permission),
  );
}

export function retiredNicknameKey(userId: string): string {
  return `retired:${userId}`;
}
