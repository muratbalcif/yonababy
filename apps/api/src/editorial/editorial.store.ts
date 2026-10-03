import type { AccessSnapshot, EditorialContent, EditorialStatus } from '@yonababy/shared';

export const EDITORIAL_STORE = Symbol('EDITORIAL_STORE');
export const editorialContentType = 'week_development';

export type AuditEntry = {
  id: string;
  actorId: string;
  action: string;
  targetId: string;
  note: string | null;
  createdAt: string;
};

export interface EditorialStore {
  permissions(userId: string): Promise<string[]>;
  access(userId: string): Promise<AccessSnapshot>;
  grant(userId: string, permissions: string[]): Promise<void>;
  listContent(): Promise<EditorialContent[]>;
  save(content: EditorialContent): Promise<void>;
  setStatus(id: string, status: EditorialStatus): Promise<void>;
  record(entry: Omit<AuditEntry, 'id' | 'createdAt'>): Promise<AuditEntry>;
  events(targetIds: string[]): Promise<AuditEntry[]>;
}
