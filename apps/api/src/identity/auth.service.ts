import { Inject, Injectable } from '@nestjs/common';
import { googleEmailLinkDecision } from '@yonababy/shared';
import { assertEmail, assertPasswordPolicy } from './identity-policy.js';
import { DELETION_STATUS, IDENTITY_PROVIDER, USER_STATUS } from './identity.constants.js';
import { identityErrors } from './identity.errors.js';
import { emailVerifiedStatus, registrationDisplayName, signInMethods } from './profile-policy.js';
import { IDENTITY_STORE, type IdentityStore } from './identity.store.js';
import {
  type AuthResponse,
  type DeletionRequestResponse,
  type MeResponse,
  type ProfileView,
  toDeletionResponse,
  toPublicUser,
  type UserRecord,
} from './identity.types.js';
import { AttemptLimiter, LOGIN_ATTEMPTS } from './attempt-limiter.js';
import {
  GOOGLE_VERIFIER,
  type GoogleIdTokenVerifier,
  type VerifiedGoogleIdentity,
} from './google-id-token-verifier.js';
import { PasswordService } from './password.service.js';
import { notifyPasswordChanged } from '../notification/notice-bus.js';
import { hashToken, TokenService } from './token.service.js';

@Injectable()
export class AuthService {
  constructor(
    @Inject(IDENTITY_STORE) private readonly store: IdentityStore,
    private readonly passwords: PasswordService,
    private readonly tokens: TokenService,
    @Inject(GOOGLE_VERIFIER) private readonly google: GoogleIdTokenVerifier,
    @Inject(LOGIN_ATTEMPTS) private readonly loginAttempts: AttemptLimiter,
  ) {}

  async register(
    emailInput: string,
    password: string,
    displayName?: string | null,
  ): Promise<AuthResponse> {
    const email = assertEmail(emailInput);
    assertPasswordPolicy(password, email);
    const name = registrationDisplayName(displayName);
    const passwordHash = await this.passwords.hash(password);
    return this.store.transaction(async (tx) => {
      const existing = await tx.findUserByEmail(email);
      if (existing) {
        throw identityErrors.emailUnavailable();
      }
      const user = await tx.createPasswordUser({ email, passwordHash, displayName: name });
      return (await this.tokens.issue(tx, user)).response;
    });
  }

  async login(emailInput: string, password: string): Promise<AuthResponse> {
    const email = assertEmail(emailInput);
    this.loginAttempts.assertAllowed(email);
    const user = await this.store.findUserByEmail(email);
    const identity = user
      ? await this.store.findPasswordIdentity(user.id)
      : null;
    const valid = await this.passwords.verify(
      identity?.passwordHash ?? null,
      password,
    );
    if (!user || !identity || !valid) {
      this.loginAttempts.recordFailure(email);
      throw identityErrors.invalidCredentials();
    }
    this.loginAttempts.clear(email);
    return this.store.transaction(async (tx) => {
      return (await this.tokens.issue(tx, user)).response;
    });
  }

  async signInWithGoogle(idToken: string): Promise<AuthResponse> {
    const identity = await this.requireVerifiedGoogle(idToken);
    return this.store.transaction(async (tx) => {
      const linked = await tx.findIdentity(
        IDENTITY_PROVIDER.google,
        identity.subject,
      );
      if (linked) {
        const user = await tx.findUserById(linked.userId);
        if (!user) {
          throw identityErrors.invalidGoogleToken();
        }
        return (await this.tokens.issue(tx, user)).response;
      }

      const existing = await tx.findUserByEmail(identity.email);
      if (existing) {
        throw identityErrors.googleAccountNotLinked();
      }
      const user = await tx.createGoogleUser({
        email: identity.email,
        subject: identity.subject,
      });
      return (await this.tokens.issue(tx, user)).response;
    });
  }

  createGuest(): Promise<AuthResponse> {
    return this.store.transaction(async (tx) => {
      const user = await tx.createGuest();
      return (await this.tokens.issue(tx, user)).response;
    });
  }

  upgradeGuestWithPassword(
    userId: string,
    emailInput: string,
    password: string,
    displayName?: string | null,
  ): Promise<AuthResponse> {
    const email = assertEmail(emailInput);
    assertPasswordPolicy(password, email);
    const name = registrationDisplayName(displayName);
    return this.store.transaction(async (tx) => {
      const user = await this.requireUser(tx, userId);
      const owner = await tx.findUserByEmail(email);
      if (owner && owner.id !== user.id) {
        throw identityErrors.upgradeRejected();
      }
      const passwordIdentity = await tx.findPasswordIdentity(user.id);
      if (user.status !== USER_STATUS.guest) {
        return this.repeatPasswordUpgrade(
          tx,
          user,
          passwordIdentity,
          password,
          email,
        );
      }
      const passwordHash = await this.passwords.hash(password);
      const upgraded = await tx.attachPassword(user.id, email, passwordHash, name);
      return (await this.tokens.issue(tx, upgraded)).response;
    });
  }

  async upgradeGuestWithGoogle(
    userId: string,
    idToken: string,
  ): Promise<AuthResponse> {
    const identity = await this.requireVerifiedGoogle(idToken);
    return this.store.transaction(async (tx) => {
      const user = await this.requireUser(tx, userId);
      const linked = await tx.findIdentity(
        IDENTITY_PROVIDER.google,
        identity.subject,
      );
      if (linked && linked.userId !== user.id) {
        throw identityErrors.upgradeRejected();
      }
      const owner = await tx.findUserByEmail(identity.email);
      if (owner && owner.id !== user.id) {
        throw identityErrors.upgradeRejected();
      }
      if (linked && linked.userId === user.id) {
        return (await this.tokens.issue(tx, user)).response;
      }
      if (user.status !== USER_STATUS.guest) {
        throw identityErrors.upgradeRejected();
      }
      const upgraded = await tx.attachGoogle(
        user.id,
        identity.email,
        identity.subject,
      );
      return (await this.tokens.issue(tx, upgraded)).response;
    });
  }

  async refresh(refreshToken: string): Promise<AuthResponse> {
    const tokenHash = hashToken(refreshToken);
    await this.rejectReusedSession(tokenHash);
    try {
      return await this.store.transaction(async (tx) => {
        const session = await tx.findSessionByHash(tokenHash);
        if (
          !session ||
          session.revokedAt ||
          session.expiresAt.getTime() <= Date.now()
        ) {
          throw identityErrors.invalidRefreshToken();
        }
        const user = await this.requireUser(tx, session.userId);
        const issued = await this.tokens.issue(tx, user);
        const revoked = await tx.revokeSession(session.id, issued.sessionId);
        if (!revoked) {
          throw identityErrors.invalidRefreshToken();
        }
        return issued.response;
      });
    } catch (error) {
      await this.rejectReusedSession(tokenHash);
      throw error;
    }
  }

  private async rejectReusedSession(tokenHash: string): Promise<void> {
    const session = await this.store.findSessionByHash(tokenHash);
    if (!session?.revokedAt) {
      return;
    }
    if (session.replacedById) {
      await this.store.revokeAllSessions(session.userId);
    }
    throw identityErrors.invalidRefreshToken();
  }

  async changePassword(
    userId: string,
    currentPassword: string,
    nextPassword: string,
  ): Promise<AuthResponse> {
    const key = `password:${userId}`;
    this.loginAttempts.assertAllowed(key);
    return this.store.transaction(async (tx) => {
      const user = await this.requireUser(tx, userId);
      const identity = user.email
        ? await tx.findPasswordIdentity(user.id)
        : null;
      if (!user.email || !identity?.passwordHash) {
        throw identityErrors.passwordUnavailable();
      }
      const valid = await this.passwords.verify(
        identity.passwordHash,
        currentPassword,
      );
      if (!valid) {
        this.loginAttempts.recordFailure(key);
        throw identityErrors.currentPasswordRejected();
      }
      assertPasswordPolicy(nextPassword, user.email);
      this.loginAttempts.clear(key);
      await tx.updatePasswordHash(
        user.id,
        await this.passwords.hash(nextPassword),
      );
      await tx.revokeAllSessions(user.id);
      await tx.writeAudit(user.id, 'account_password_changed');
      return (await this.tokens.issue(tx, user)).response;
    }).then((response) => {
      notifyPasswordChanged(userId);
      return response;
    });
  }

  logout(refreshToken: string): Promise<void> {
    return this.store.transaction(async (tx) => {
      const session = await tx.findSessionByHash(hashToken(refreshToken));
      if (!session || session.revokedAt) {
        return;
      }
      await tx.revokeSession(session.id, null);
    });
  }

  async me(userId: string): Promise<MeResponse> {
    const user = await this.requireUser(this.store, userId);
    const deletion = await this.store.findOpenDeletionRequest(userId);
    return {
      ...(await this.presentProfile(user)),
      deletionRequest: deletion ? toDeletionResponse(deletion) : null,
    };
  }

  requestDeletion(userId: string): Promise<DeletionRequestResponse> {
    return this.store.transaction(async (tx) => {
      await this.requireUser(tx, userId);
      const existing = await tx.findOpenDeletionRequest(userId);
      if (existing) {
        return toDeletionResponse(existing);
      }
      const created = await tx.createDeletionRequest(userId);
      return toDeletionResponse(created);
    });
  }

  async linkGoogle(userId: string, idToken: string): Promise<AuthResponse> {
    const identity = await this.requireVerifiedGoogle(idToken);
    return this.store.transaction(async (tx) => {
      const user = await this.requireUser(tx, userId);
      const decision = googleEmailLinkDecision(
        user.email,
        identity.email,
        true,
      );
      if (decision !== 'ok') {
        throw identityErrors.linkRejected();
      }
      const linked = await tx.findIdentity(
        IDENTITY_PROVIDER.google,
        identity.subject,
      );
      if (linked && linked.userId !== user.id) {
        throw identityErrors.linkRejected();
      }
      if (linked) {
        return (await this.tokens.issue(tx, user)).response;
      }
      const upgraded = await tx.attachGoogle(
        user.id,
        identity.email,
        identity.subject,
      );
      return (await this.tokens.issue(tx, upgraded)).response;
    });
  }

  async profile(userId: string): Promise<ProfileView> {
    return this.presentProfile(await this.requireUser(this.store, userId));
  }

  async updateProfile(
    userId: string,
    input: { displayName?: string | null; avatarUrl?: string | null },
  ): Promise<ProfileView> {
    const updated = await this.store.updateProfile(userId, input);
    return this.presentProfile(updated);
  }

  private async presentProfile(user: UserRecord): Promise<ProfileView> {
    const identities = await this.store.listIdentities(user.id);
    return {
      ...toPublicUser(user),
      emailVerified: emailVerifiedStatus(user.email, identities),
      ...signInMethods(identities),
    };
  }

  async ownDeletion(
    userId: string,
  ): Promise<DeletionRequestResponse | null> {
    const deletion = await this.store.findOpenDeletionRequest(userId);
    return deletion ? toDeletionResponse(deletion) : null;
  }

  cancelDeletion(userId: string): Promise<DeletionRequestResponse> {
    return this.store.transaction(async (tx) => {
      const existing = await tx.findOpenDeletionRequest(userId);
      if (!existing) {
        throw identityErrors.deletionNotFound();
      }
      if (existing.status !== DELETION_STATUS.pending) {
        throw identityErrors.deletionLocked();
      }
      const cancelled = await tx.cancelDeletionRequest(existing.id);
      return toDeletionResponse(cancelled);
    });
  }

  private async requireVerifiedGoogle(
    idToken: string,
  ): Promise<VerifiedGoogleIdentity> {
    const identity = await this.google.verify(idToken);
    if (!identity.emailVerified || !identity.email) {
      throw identityErrors.googleEmailUnverified();
    }
    return { ...identity, email: assertEmail(identity.email) };
  }

  private async requireUser(
    store: IdentityStore,
    userId: string,
  ): Promise<UserRecord> {
    const user = await store.findUserById(userId);
    if (!user) {
      throw identityErrors.invalidAccessToken();
    }
    return user;
  }

  private async repeatPasswordUpgrade(
    tx: IdentityStore,
    user: UserRecord,
    passwordIdentity: Awaited<
      ReturnType<IdentityStore['findPasswordIdentity']>
    >,
    password: string,
    email: string,
  ): Promise<AuthResponse> {
    const sameAccount =
      passwordIdentity?.providerSubject === email && user.email === email;
    const valid = await this.passwords.verify(
      passwordIdentity?.passwordHash ?? null,
      password,
    );
    if (!sameAccount || !valid) {
      throw identityErrors.upgradeRejected();
    }
    return (await this.tokens.issue(tx, user)).response;
  }
}
