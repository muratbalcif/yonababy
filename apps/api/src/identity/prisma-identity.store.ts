import { Injectable } from '@nestjs/common';
import { Prisma } from '../generated/prisma/client.js';
import { ApiError } from '../common/api-error.js';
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
import type { PrismaService } from '../prisma/prisma.service.js';

type IdentityDb = PrismaService | Prisma.TransactionClient;

@Injectable()
export class PrismaIdentityStore implements IdentityStore {
  constructor(private readonly db: IdentityDb) {}

  async findUserById(id: string): Promise<UserRecord | null> {
    const user = await this.db.user.findUnique({
      where: { id },
      select: userSelect,
    });
    return user;
  }

  async findUserByEmail(email: string): Promise<UserRecord | null> {
    return this.db.user.findUnique({ where: { email }, select: userSelect });
  }

  async findIdentity(
    provider: string,
    providerSubject: string,
  ): Promise<IdentityRecord | null> {
    return this.db.identityProviderAccount.findUnique({
      where: { provider_providerSubject: { provider, providerSubject } },
      select: identitySelect,
    });
  }

  async listIdentities(userId: string): Promise<IdentityRecord[]> {
    return this.db.identityProviderAccount.findMany({
      where: { userId },
      select: identitySelect,
    });
  }

  async findPasswordIdentity(userId: string): Promise<IdentityRecord | null> {
    return this.db.identityProviderAccount.findFirst({
      where: { userId, provider: IDENTITY_PROVIDER.password },
      select: identitySelect,
    });
  }

  async createGuest(): Promise<UserRecord> {
    return this.db.user.create({
      data: { email: null, status: USER_STATUS.guest },
      select: userSelect,
    });
  }

  async createPasswordUser(
    input: CreatePasswordUserInput,
  ): Promise<UserRecord> {
    try {
      return await this.db.user.create({
        data: {
          email: input.email,
          status: USER_STATUS.active,
          ...(input.displayName != null ? { displayName: input.displayName } : {}),
          identities: {
            create: {
              provider: IDENTITY_PROVIDER.password,
              providerSubject: input.email,
              passwordHash: input.passwordHash,
              emailVerified: false,
            },
          },
        },
        select: userSelect,
      });
    } catch (error) {
      throw mapUnique(error);
    }
  }

  async createGoogleUser(input: CreateGoogleUserInput): Promise<UserRecord> {
    try {
      return await this.db.user.create({
        data: {
          email: input.email,
          status: USER_STATUS.active,
          identities: {
            create: {
              provider: IDENTITY_PROVIDER.google,
              providerSubject: input.subject,
              emailVerified: true,
            },
          },
        },
        select: userSelect,
      });
    } catch (error) {
      throw mapUnique(error);
    }
  }

  async attachPassword(
    userId: string,
    email: string,
    passwordHash: string,
    displayName?: string | null,
  ): Promise<UserRecord> {
    try {
      return await this.db.user.update({
        where: { id: userId },
        data: {
          email,
          status: USER_STATUS.active,
          ...(displayName !== undefined ? { displayName } : {}),
          identities: {
            create: {
              provider: IDENTITY_PROVIDER.password,
              providerSubject: email,
              passwordHash,
              emailVerified: false,
            },
          },
        },
        select: userSelect,
      });
    } catch (error) {
      throw mapUnique(error);
    }
  }

  async createFirebaseUser(input: CreateFirebaseUserInput): Promise<UserRecord> {
    try {
      return await this.db.user.create({
        data: {
          email: input.email,
          status: USER_STATUS.active,
          ...(input.displayName ? { displayName: input.displayName } : {}),
          identities: { create: firebaseIdentityCreates(input) },
        },
        select: userSelect,
      });
    } catch (error) {
      throw mapUnique(error);
    }
  }

  async attachFirebase(userId: string, input: CreateFirebaseUserInput): Promise<UserRecord> {
    try {
      return await this.db.user.update({
        where: { id: userId },
        data: {
          email: input.email,
          status: USER_STATUS.active,
          ...(input.displayName ? { displayName: input.displayName } : {}),
          identities: { create: firebaseIdentityCreates(input) },
        },
        select: userSelect,
      });
    } catch (error) {
      throw mapUnique(error);
    }
  }

  async markIdentityVerified(id: string): Promise<void> {
    await this.db.identityProviderAccount.update({
      where: { id },
      data: { emailVerified: true },
    });
  }

  async attachGoogle(
    userId: string,
    email: string,
    subject: string,
  ): Promise<UserRecord> {
    try {
      return await this.db.user.update({
        where: { id: userId },
        data: {
          email,
          status: USER_STATUS.active,
          identities: {
            create: {
              provider: IDENTITY_PROVIDER.google,
              providerSubject: subject,
              emailVerified: true,
            },
          },
        },
        select: userSelect,
      });
    } catch (error) {
      throw mapUnique(error);
    }
  }

  async createSession(input: CreateSessionInput): Promise<SessionRecord> {
    return this.db.refreshSession.create({
      data: input,
      select: sessionSelect,
    });
  }

  async findSessionByHash(tokenHash: string): Promise<SessionRecord | null> {
    return this.db.refreshSession.findUnique({
      where: { tokenHash },
      select: sessionSelect,
    });
  }

  async findSessionById(id: string): Promise<SessionRecord | null> {
    return this.db.refreshSession.findUnique({
      where: { id },
      select: sessionSelect,
    });
  }

  async revokeSession(id: string, replacedById: string | null): Promise<boolean> {
    const revoked = await this.db.refreshSession.updateMany({
      where: { id, revokedAt: null },
      data: { revokedAt: new Date(), replacedById },
    });
    return revoked.count === 1;
  }

  async revokeAllSessions(userId: string): Promise<void> {
    await this.db.refreshSession.updateMany({
      where: { userId, revokedAt: null },
      data: { revokedAt: new Date() },
    });
  }

  async findOpenDeletionRequest(
    userId: string,
  ): Promise<DeletionRequestRecord | null> {
    return this.db.accountDeletionRequest.findFirst({
      where: { userId, status: { in: [...ACTIVE_DELETION_STATUSES] } },
      select: deletionSelect,
    });
  }

  async createDeletionRequest(userId: string): Promise<DeletionRequestRecord> {
    const created = await this.db.accountDeletionRequest.create({
      data: { userId, status: DELETION_STATUS.pending },
      select: deletionSelect,
    });
    await this.db.auditLog.create({
      data: { actorId: userId, action: 'account_deletion_requested' },
    });
    return created;
  }

  async cancelDeletionRequest(id: string): Promise<DeletionRequestRecord> {
    const cancelled = await this.db.accountDeletionRequest.update({
      where: { id },
      data: { status: DELETION_STATUS.cancelled, processedAt: new Date() },
      select: deletionSelect,
    });
    await this.db.auditLog.create({
      data: { actorId: cancelled.userId, action: 'account_deletion_cancelled' },
    });
    return cancelled;
  }

  async updateProfile(
    userId: string,
    input: { displayName?: string | null; avatarUrl?: string | null },
  ): Promise<UserRecord> {
    return this.db.user.update({
      where: { id: userId },
      data: input,
      select: userSelect,
    });
  }

  async createPasswordReset(
    input: CreatePasswordResetInput,
  ): Promise<PasswordResetRecord> {
    return this.db.passwordResetToken.create({
      data: input,
      select: resetSelect,
    });
  }

  async findPasswordResetByHash(
    tokenHash: string,
  ): Promise<PasswordResetRecord | null> {
    return this.db.passwordResetToken.findUnique({
      where: { tokenHash },
      select: resetSelect,
    });
  }

  async consumePasswordReset(id: string): Promise<boolean> {
    const consumed = await this.db.passwordResetToken.updateMany({
      where: { id, usedAt: null, expiresAt: { gt: new Date() } },
      data: { usedAt: new Date() },
    });
    return consumed.count === 1;
  }

  async writeAudit(actorId: string, action: string): Promise<void> {
    await this.db.auditLog.create({
      data: { actorId, action },
    });
  }

  async updatePasswordHash(userId: string, passwordHash: string): Promise<void> {
    await this.db.identityProviderAccount.updateMany({
      where: { userId, provider: IDENTITY_PROVIDER.password },
      data: { passwordHash },
    });
  }

  async transaction<T>(work: (store: IdentityStore) => Promise<T>): Promise<T> {
    return this.db.$transaction((tx) =>
      work(new PrismaIdentityStore(tx as PrismaService)),
    );
  }
}

const userSelect = {
  id: true,
  email: true,
  displayName: true,
  avatarUrl: true,
  status: true,
  createdAt: true,
  updatedAt: true,
} as const;

const identitySelect = {
  id: true,
  userId: true,
  provider: true,
  providerSubject: true,
  passwordHash: true,
  emailVerified: true,
} as const;

const sessionSelect = {
  id: true,
  userId: true,
  tokenHash: true,
  expiresAt: true,
  revokedAt: true,
  replacedById: true,
} as const;

const resetSelect = {
  id: true,
  userId: true,
  tokenHash: true,
  expiresAt: true,
  usedAt: true,
} as const;

const deletionSelect = {
  id: true,
  userId: true,
  status: true,
  requestedAt: true,
  completedAt: true,
  processedAt: true,
  processedBy: true,
  internalNote: true,
} as const;

function mapUnique(error: unknown): Error {
  if (
    error instanceof Prisma.PrismaClientKnownRequestError &&
    error.code === 'P2002'
  ) {
    return identityErrors.emailUnavailable();
  }
  if (error instanceof ApiError) {
    return error;
  }
  return error instanceof Error ? error : new Error('Identity store failed');
}
