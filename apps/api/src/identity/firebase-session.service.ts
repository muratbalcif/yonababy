import { Inject, Injectable } from '@nestjs/common';
import { ApiError } from '../common/api-error.js';
import { firebaseAccountAction, googleEmailLinkDecision } from '@yonababy/shared';
import { assertEmail } from './identity-policy.js';
import { IDENTITY_PROVIDER, USER_STATUS } from './identity.constants.js';
import { identityErrors } from './identity.errors.js';
import { registrationDisplayName } from './profile-policy.js';
import {
  FIREBASE_VERIFIER,
  type FirebaseIdTokenVerifier,
  type VerifiedFirebaseIdentity,
} from './firebase-id-token-verifier.js';
import { IDENTITY_STORE, type CreateFirebaseUserInput, type IdentityStore } from './identity.store.js';
import type { AuthResponse, UserRecord } from './identity.types.js';
import { TokenService } from './token.service.js';

@Injectable()
export class FirebaseSessionService {
  constructor(
    @Inject(IDENTITY_STORE) private readonly store: IdentityStore,
    private readonly tokens: TokenService,
    @Inject(FIREBASE_VERIFIER) private readonly firebase: FirebaseIdTokenVerifier,
  ) {}

  async signIn(idToken: string, displayName?: string | null): Promise<AuthResponse> {
    const identity = await this.requireIdentity(idToken);
    return this.open(identity, null, false, displayName);
  }

  async upgradeGuest(
    userId: string,
    idToken: string,
    displayName?: string | null,
  ): Promise<AuthResponse> {
    const identity = await this.requireIdentity(idToken);
    return this.open(identity, userId, true, displayName);
  }

  async link(userId: string, idToken: string): Promise<AuthResponse> {
    const identity = await this.requireIdentity(idToken);
    if (!identity.emailVerified) {
      throw identityErrors.linkRejected();
    }
    return this.store.transaction(async (tx) => {
      const user = await this.requireUser(tx, userId);
      if (user.status === USER_STATUS.guest || !user.email) {
        throw identityErrors.linkRejected();
      }
      const decision = googleEmailLinkDecision(user.email, identity.email, identity.emailVerified);
      if (decision !== 'ok') {
        throw identityErrors.linkRejected();
      }
      const linked = await tx.findIdentity(IDENTITY_PROVIDER.firebase, identity.uid);
      if (linked && linked.userId !== user.id) {
        throw identityErrors.linkRejected();
      }
      if (linked) {
        return (await this.tokens.issue(tx, user)).response;
      }
      const upgraded = await tx.attachFirebase(user.id, this.input(identity, user.displayName));
      return (await this.tokens.issue(tx, upgraded)).response;
    });
  }

  private async open(
    identity: VerifiedFirebaseIdentity,
    sessionUserId: string | null,
    sessionIsGuest: boolean,
    displayName?: string | null,
  ): Promise<AuthResponse> {
    const name = registrationDisplayName(displayName);
    return this.store.transaction(async (tx) => {
      const linked = await tx.findIdentity(IDENTITY_PROVIDER.firebase, identity.uid);
      const owner = await tx.findUserByEmail(identity.email);
      // Never transfer an existing identity or merge a guest's data into another account.
      // A verified provider email can resume an already verified account, but an
      // unverified password account must be linked from an authenticated session.
      if (!linked && owner && !sessionIsGuest && owner.status === USER_STATUS.active &&
          identity.emailVerified &&
          (identity.signInProvider === 'apple.com' ||
            (identity.signInProvider === 'google.com' && identity.email.endsWith('@gmail.com')))) {
        const existing = await tx.listIdentities(owner.id);
        if (existing.some((row) => row.emailVerified)) {
          const attached = await tx.attachFirebase(owner.id, this.input(identity, owner.displayName));
          return (await this.tokens.issue(tx, attached)).response;
        }
      }
      const action = firebaseAccountAction({
        linkedUserId: linked?.userId ?? null,
        emailOwnerId: owner?.id ?? null,
        sessionUserId,
        sessionIsGuest,
        displayNameReady: name != null,
      });
      if (action === 'conflict') {
        throw identityErrors.googleAccountNotLinked();
      }
      if (action === 'reject') {
        throw identityErrors.upgradeRejected();
      }
      if (action === 'registration') {
        throw identityErrors.registrationRequired();
      }
      if (action === 'resume') {
        const user = await tx.findUserById(linked?.userId ?? '');
        if (!user) {
          throw identityErrors.invalidFirebaseToken();
        }
        if (identity.emailVerified && linked && !linked.emailVerified) {
          await tx.markIdentityVerified(linked.id);
        }
        return (await this.tokens.issue(tx, user)).response;
      }
      if (action === 'upgrade') {
        const user = await this.requireUser(tx, sessionUserId ?? '');
        if (user.status !== USER_STATUS.guest) {
          throw identityErrors.upgradeRejected();
        }
        const upgraded = await tx.attachFirebase(user.id, this.input(identity, name));
        return (await this.tokens.issue(tx, upgraded)).response;
      }
      const created = await tx.createFirebaseUser(this.input(identity, name));
      return (await this.tokens.issue(tx, created)).response;
    });
  }

  private input(identity: VerifiedFirebaseIdentity, displayName?: string | null): CreateFirebaseUserInput {
    return {
      email: identity.email,
      uid: identity.uid,
      emailVerified: identity.emailVerified,
      displayName,
      google: identity.signInProvider === 'google.com',
    };
  }

  private async requireIdentity(idToken: string): Promise<VerifiedFirebaseIdentity> {
    let identity: VerifiedFirebaseIdentity;
    try {
      identity = await this.firebase.verify(idToken);
    } catch (error) {
      if (error instanceof ApiError) {
        throw error;
      }
      throw identityErrors.invalidFirebaseToken();
    }
    if (!identity.uid || !identity.email) {
      throw identityErrors.invalidFirebaseToken();
    }
    return { ...identity, email: assertEmail(identity.email) };
  }

  private async requireUser(store: IdentityStore, userId: string): Promise<UserRecord> {
    const user = await store.findUserById(userId);
    if (!user) {
      throw identityErrors.invalidAccessToken();
    }
    return user;
  }
}
