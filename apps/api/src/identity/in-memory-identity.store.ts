import { randomUUID } from 'node:crypto';
import {
  ACTIVE_DELETION_STATUSES,
  DELETION_STATUS,
  IDENTITY_PROVIDER,
  USER_STATUS,
} from './identity.constants.js';
import { identityErrors } from './identity.errors.js';
import {
  firebaseIdentityCreates,
  type CreateFirebaseUserInput,
  type CreateGoogleUserInput,
  type CreatePasswordResetInput,
  type CreatePasswordUserInput,
  type CreateSessionInput,
  type IdentityStore,
} from './identity.store.js';
import type {
  DeletionRequestRecord,
  IdentityRecord,
  PasswordResetRecord,
  SessionRecord,
  UserRecord,
} from './identity.types.js';

type Snapshot = {
  users: UserRecord[];
  identities: IdentityRecord[];
  sessions: SessionRecord[];
  deletions: DeletionRequestRecord[];
  resets: PasswordResetRecord[];
  audits: Array<{ actorId: string; action: string }>;
  owned: Array<[string, string[]]>;
};

export class InMemoryIdentityStore implements IdentityStore {
  private users: UserRecord[] = [];
  private identities: IdentityRecord[] = [];
  private sessions: SessionRecord[] = [];
  private deletions: DeletionRequestRecord[] = [];
  private resets: PasswordResetRecord[] = [];
  readonly owned = new Map<string, string[]>();
  readonly audits: Array<{ actorId: string; action: string }> = [];

  attachOwned(userId: string, recordId: string): void {
    const current = this.owned.get(userId) ?? [];
    current.push(recordId);
    this.owned.set(userId, current);
  }

  async findUserById(id: string): Promise<UserRecord | null> {
    return this.users.find((user) => user.id === id) ?? null;
  }

  async findUserByEmail(email: string): Promise<UserRecord | null> {
    return this.users.find((user) => user.email === email) ?? null;
  }

  async findIdentity(
    provider: string,
    providerSubject: string,
  ): Promise<IdentityRecord | null> {
    return (
      this.identities.find(
        (identity) =>
          identity.provider === provider &&
          identity.providerSubject === providerSubject,
      ) ?? null
    );
  }

  async listIdentities(userId: string): Promise<IdentityRecord[]> {
    return this.identities.filter((identity) => identity.userId === userId);
  }

  async findPasswordIdentity(userId: string): Promise<IdentityRecord | null> {
    return (
      this.identities.find(
        (identity) =>
          identity.userId === userId &&
          identity.provider === IDENTITY_PROVIDER.password,
      ) ?? null
    );
  }

  async createGuest(): Promise<UserRecord> {
    return this.addUser(null, USER_STATUS.guest);
  }

  async createPasswordUser(
    input: CreatePasswordUserInput,
  ): Promise<UserRecord> {
    const user = this.addUser(input.email, USER_STATUS.active, input.displayName);
    this.identities.push({
      id: randomUUID(),
      userId: user.id,
      provider: IDENTITY_PROVIDER.password,
      providerSubject: input.email,
      passwordHash: input.passwordHash,
      emailVerified: false,
    });
    return user;
  }

  async createGoogleUser(input: CreateGoogleUserInput): Promise<UserRecord> {
    const user = this.addUser(input.email, USER_STATUS.active);
    this.identities.push({
      id: randomUUID(),
      userId: user.id,
      provider: IDENTITY_PROVIDER.google,
      providerSubject: input.subject,
      passwordHash: null,
      emailVerified: true,
    });
    return user;
  }

  async attachPassword(
    userId: string,
    email: string,
    passwordHash: string,
    displayName?: string | null,
  ): Promise<UserRecord> {
    const user = this.requireUser(userId);
    user.email = email;
    user.status = USER_STATUS.active;
    if (displayName !== undefined) {
      user.displayName = displayName;
    }
    this.identities.push({
      id: randomUUID(),
      userId,
      provider: IDENTITY_PROVIDER.password,
      providerSubject: email,
      passwordHash,
      emailVerified: false,
    });
    return user;
  }

  async createFirebaseUser(input: CreateFirebaseUserInput): Promise<UserRecord> {
    if (this.users.some((user) => user.email === input.email)) {
      throw identityErrors.emailUnavailable();
    }
    const user = this.addUser(input.email, USER_STATUS.active, input.displayName);
    this.addFirebaseIdentities(user.id, input);
    return user;
  }

  async attachFirebase(userId: string, input: CreateFirebaseUserInput): Promise<UserRecord> {
    const user = this.requireUser(userId);
    const owner = this.users.find((item) => item.email === input.email);
    if (owner && owner.id !== userId) {
      throw identityErrors.emailUnavailable();
    }
    user.email = input.email;
    user.status = USER_STATUS.active;
    if (input.displayName) {
      user.displayName = input.displayName;
    }
    this.addFirebaseIdentities(userId, input);
    return user;
  }

  async markIdentityVerified(id: string): Promise<void> {
    const identity = this.identities.find((item) => item.id === id);
    if (identity) {
      identity.emailVerified = true;
    }
  }

  async attachGoogle(
    userId: string,
    email: string,
    subject: string,
  ): Promise<UserRecord> {
    const user = this.requireUser(userId);
    user.email = email;
    user.status = USER_STATUS.active;
    this.identities.push({
      id: randomUUID(),
      userId,
      provider: IDENTITY_PROVIDER.google,
      providerSubject: subject,
      passwordHash: null,
      emailVerified: true,
    });
    return user;
  }

  async createSession(input: CreateSessionInput): Promise<SessionRecord> {
    const session: SessionRecord = {
      id: randomUUID(),
      userId: input.userId,
      tokenHash: input.tokenHash,
      expiresAt: input.expiresAt,
      revokedAt: null,
      replacedById: null,
    };
    this.sessions.push(session);
    return session;
  }

  async findSessionByHash(tokenHash: string): Promise<SessionRecord | null> {
    return (
      this.sessions.find((session) => session.tokenHash === tokenHash) ?? null
    );
  }

  async findSessionById(id: string): Promise<SessionRecord | null> {
    return this.sessions.find((session) => session.id === id) ?? null;
  }

  async revokeSession(id: string, replacedById: string | null): Promise<boolean> {
    const session = this.sessions.find((item) => item.id === id);
    if (!session || session.revokedAt) {
      return false;
    }
    session.revokedAt = new Date();
    session.replacedById = replacedById;
    return true;
  }

  async revokeAllSessions(userId: string): Promise<void> {
    const now = new Date();
    for (const session of this.sessions) {
      if (session.userId === userId && !session.revokedAt) {
        session.revokedAt = now;
      }
    }
  }

  async findOpenDeletionRequest(
    userId: string,
  ): Promise<DeletionRequestRecord | null> {
    return (
      this.deletions.find(
        (request) =>
          request.userId === userId &&
          ACTIVE_DELETION_STATUSES.includes(
            request.status as (typeof ACTIVE_DELETION_STATUSES)[number],
          ),
      ) ?? null
    );
  }

  async createDeletionRequest(userId: string): Promise<DeletionRequestRecord> {
    const request: DeletionRequestRecord = {
      id: randomUUID(),
      userId,
      status: DELETION_STATUS.pending,
      requestedAt: new Date(),
      completedAt: null,
      processedAt: null,
      processedBy: null,
      internalNote: null,
    };
    this.deletions.push(request);
    this.audits.push({ actorId: userId, action: 'account_deletion_requested' });
    return request;
  }

  async cancelDeletionRequest(id: string): Promise<DeletionRequestRecord> {
    const request = this.deletions.find((item) => item.id === id);
    if (!request) {
      throw new Error('Deletion request was not found');
    }
    request.status = DELETION_STATUS.cancelled;
    request.processedAt = new Date();
    this.audits.push({
      actorId: request.userId,
      action: 'account_deletion_cancelled',
    });
    return request;
  }

  async updateProfile(
    userId: string,
    input: { displayName?: string | null; avatarUrl?: string | null },
  ): Promise<UserRecord> {
    const user = this.requireUser(userId);
    if (input.displayName !== undefined) {
      user.displayName = input.displayName;
    }
    if (input.avatarUrl !== undefined) {
      user.avatarUrl = input.avatarUrl;
    }
    user.updatedAt = new Date();
    return user;
  }

  async createPasswordReset(
    input: CreatePasswordResetInput,
  ): Promise<PasswordResetRecord> {
    const record: PasswordResetRecord = {
      id: randomUUID(),
      userId: input.userId,
      tokenHash: input.tokenHash,
      expiresAt: input.expiresAt,
      usedAt: null,
    };
    this.resets.push(record);
    return record;
  }

  async findPasswordResetByHash(
    tokenHash: string,
  ): Promise<PasswordResetRecord | null> {
    return this.resets.find((item) => item.tokenHash === tokenHash) ?? null;
  }

  async consumePasswordReset(id: string): Promise<boolean> {
    const record = this.resets.find((item) => item.id === id);
    if (!record || record.usedAt || record.expiresAt.getTime() <= Date.now()) {
      return false;
    }
    record.usedAt = new Date();
    return true;
  }

  async writeAudit(actorId: string, action: string): Promise<void> {
    this.audits.push({ actorId, action });
  }

  async updatePasswordHash(userId: string, passwordHash: string): Promise<void> {
    const identity = this.identities.find(
      (item) =>
        item.userId === userId && item.provider === IDENTITY_PROVIDER.password,
    );
    if (!identity) {
      return;
    }
    identity.passwordHash = passwordHash;
  }

  async transaction<T>(work: (store: IdentityStore) => Promise<T>): Promise<T> {
    const snapshot = this.snapshot();
    try {
      return await work(this);
    } catch (error) {
      this.restore(snapshot);
      throw error;
    }
  }

  private addFirebaseIdentities(userId: string, input: CreateFirebaseUserInput): void {
    for (const row of firebaseIdentityCreates(input)) {
      this.identities.push({
        id: randomUUID(),
        userId,
        provider: row.provider,
        providerSubject: row.providerSubject,
        passwordHash: null,
        emailVerified: row.emailVerified,
      });
    }
  }

  private addUser(email: string | null, status: string, displayName?: string | null): UserRecord {
    const user: UserRecord = {
      id: randomUUID(),
      email,
      displayName: displayName ?? null,
      avatarUrl: null,
      status,
      createdAt: new Date(),
      updatedAt: new Date(),
    };
    this.users.push(user);
    return user;
  }

  private requireUser(userId: string): UserRecord {
    const user = this.users.find((item) => item.id === userId);
    if (!user) {
      throw new Error('User was not found');
    }
    return user;
  }

  private snapshot(): Snapshot {
    return {
      users: structuredClone(this.users),
      identities: structuredClone(this.identities),
      sessions: structuredClone(this.sessions),
      deletions: structuredClone(this.deletions),
      resets: structuredClone(this.resets),
      audits: structuredClone(this.audits),
      owned: structuredClone([...this.owned.entries()]),
    };
  }

  private restore(snapshot: Snapshot): void {
    this.users = snapshot.users;
    this.identities = snapshot.identities;
    this.sessions = snapshot.sessions;
    this.deletions = snapshot.deletions;
    this.resets = snapshot.resets;
    this.audits.splice(0, this.audits.length, ...snapshot.audits);
    this.owned.clear();
    for (const [userId, records] of snapshot.owned) {
      this.owned.set(userId, records);
    }
  }
}
