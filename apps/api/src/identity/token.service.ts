import { createHash, randomBytes } from 'node:crypto';
import { Injectable } from '@nestjs/common';
import { jwtVerify, SignJWT } from 'jose';
import { ApiError } from '../common/api-error.js';
import { identityErrors } from './identity.errors.js';
import type { IdentityStore } from './identity.store.js';
import {
  type AuthResponse,
  toPublicUser,
  type UserRecord,
} from './identity.types.js';

export type TokenOptions = {
  secret: string;
  accessTtlSeconds: number;
  refreshTtlSeconds: number;
};

export type IssuedSession = {
  response: AuthResponse;
  sessionId: string;
};

export type AccessPrincipal = {
  userId: string;
  sessionId: string;
};

@Injectable()
export class TokenService {
  private readonly key: Uint8Array;

  constructor(private readonly options: TokenOptions) {
    this.key = new TextEncoder().encode(options.secret);
  }

  async issue(store: IdentityStore, user: UserRecord): Promise<IssuedSession> {
    const refreshToken = randomBytes(32).toString('base64url');
    const session = await store.createSession({
      userId: user.id,
      tokenHash: hashToken(refreshToken),
      expiresAt: new Date(Date.now() + this.options.refreshTtlSeconds * 1000),
    });
    const accessToken = await new SignJWT({ typ: 'access' })
      .setProtectedHeader({ alg: 'HS256' })
      .setSubject(user.id)
      .setJti(session.id)
      .setIssuedAt()
      .setExpirationTime(`${this.options.accessTtlSeconds}s`)
      .sign(this.key);

    return {
      sessionId: session.id,
      response: {
        user: toPublicUser(user),
        tokens: {
          accessToken,
          refreshToken,
          expiresIn: this.options.accessTtlSeconds,
        },
      },
    };
  }

  async readAccess(
    store: IdentityStore,
    accessToken: string,
  ): Promise<AccessPrincipal> {
    const payload = await this.verifyAccessToken(accessToken);
    const session = await store.findSessionById(payload.sessionId);
    const expired = !session || session.expiresAt.getTime() <= Date.now();
    const revoked = !session || session.revokedAt !== null;
    const ownerMismatch = !session || session.userId !== payload.userId;
    if (expired || revoked || ownerMismatch) {
      throw identityErrors.invalidAccessToken();
    }
    return payload;
  }

  private async verifyAccessToken(
    accessToken: string,
  ): Promise<AccessPrincipal> {
    try {
      const { payload } = await jwtVerify(accessToken, this.key, {
        algorithms: ['HS256'],
      });
      if (payload.typ !== 'access' || !payload.sub || !payload.jti) {
        throw identityErrors.invalidAccessToken();
      }
      return { userId: payload.sub, sessionId: payload.jti };
    } catch (error) {
      if (error instanceof ApiError) {
        throw error;
      }
      throw identityErrors.invalidAccessToken();
    }
  }
}

export function hashToken(token: string): string {
  return createHash('sha256').update(token).digest('hex');
}
