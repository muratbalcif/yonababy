import type { AccessSnapshot } from '@yonababy/shared';

export const ACCESS_STORE = Symbol('ACCESS_STORE');

export type RoleRecord = {
  key: string;
  name: string;
  system: boolean;
  permissions: string[];
};

export type UserRoleRecord = {
  userId: string;
  roleKey: string;
  assignedBy: string;
  reason: string;
  createdAt: string;
};

export type AccessAudit = {
  actorId: string;
  action: string;
  targetType: string;
  targetId: string;
  note: string;
  createdAt: string;
};

export type RetirementResult = {
  changed: boolean;
  topicCount: number;
  replyCount: number;
  likeCount: number;
};

export interface AccessStore {
  snapshot(userId: string): Promise<AccessSnapshot>;
  userExists(userId: string): Promise<boolean>;
  findUserIdByEmail(email: string): Promise<string | null>;
  listRoles(): Promise<RoleRecord[]>;
  listUserRoles(userId: string): Promise<UserRoleRecord[]>;
  superAdminCount(): Promise<number>;
  assignRole(input: { userId: string; roleKey: string; assignedBy: string; reason: string }): Promise<void>;
  revokeRole(userId: string, roleKey: string): Promise<void>;
  setRolePermissions(roleKey: string, permissions: string[]): Promise<void>;
  audit(entry: Omit<AccessAudit, 'createdAt'>): Promise<void>;
  history(): Promise<AccessAudit[]>;
  retireAccount(userId: string): Promise<RetirementResult>;
}
