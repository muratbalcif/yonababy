import type {
  DeletionRequestRecord,
  IdentityRecord,
  PasswordResetRecord,
  SessionRecord,
  UserRecord,
} from './identity.types.js';

export const IDENTITY_STORE = Symbol('IDENTITY_STORE');

export type CreatePasswordUserInput = {
  email: string;
  passwordHash: string;
  displayName?: string | null;
};

export type CreateGoogleUserInput = {
  email: string;
  subject: string;
};

export type CreateSessionInput = {
  userId: string;
  tokenHash: string;
  expiresAt: Date;
};

export type CreatePasswordResetInput = {
  userId: string;
  tokenHash: string;
  expiresAt: Date;
};

export interface IdentityStore {
  findUserById(id: string): Promise<UserRecord | null>;
  findUserByEmail(email: string): Promise<UserRecord | null>;
  findIdentity(
    provider: string,
    providerSubject: string,
  ): Promise<IdentityRecord | null>;
  findPasswordIdentity(userId: string): Promise<IdentityRecord | null>;
  listIdentities(userId: string): Promise<IdentityRecord[]>;
  createGuest(): Promise<UserRecord>;
  createPasswordUser(input: CreatePasswordUserInput): Promise<UserRecord>;
  createGoogleUser(input: CreateGoogleUserInput): Promise<UserRecord>;
  attachPassword(
    userId: string,
    email: string,
    passwordHash: string,
    displayName?: string | null,
  ): Promise<UserRecord>;
  attachGoogle(
    userId: string,
    email: string,
    subject: string,
  ): Promise<UserRecord>;
  createSession(input: CreateSessionInput): Promise<SessionRecord>;
  findSessionByHash(tokenHash: string): Promise<SessionRecord | null>;
  findSessionById(id: string): Promise<SessionRecord | null>;
  revokeSession(id: string, replacedById: string | null): Promise<boolean>;
  revokeAllSessions(userId: string): Promise<void>;
  findOpenDeletionRequest(
    userId: string,
  ): Promise<DeletionRequestRecord | null>;
  createDeletionRequest(userId: string): Promise<DeletionRequestRecord>;
  cancelDeletionRequest(id: string): Promise<DeletionRequestRecord>;
  updateProfile(
    userId: string,
    input: { displayName?: string | null; avatarUrl?: string | null },
  ): Promise<UserRecord>;
  createPasswordReset(
    input: CreatePasswordResetInput,
  ): Promise<PasswordResetRecord>;
  findPasswordResetByHash(tokenHash: string): Promise<PasswordResetRecord | null>;
  consumePasswordReset(id: string): Promise<boolean>;
  updatePasswordHash(userId: string, passwordHash: string): Promise<void>;
  writeAudit(actorId: string, action: string): Promise<void>;
  transaction<T>(work: (store: IdentityStore) => Promise<T>): Promise<T>;
}
