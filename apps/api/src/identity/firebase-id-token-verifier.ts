import { Injectable, Logger } from '@nestjs/common';
import { cert, getApps, initializeApp, type App } from 'firebase-admin/app';
import { getAuth } from 'firebase-admin/auth';
import { ApiError } from '../common/api-error.js';
import { identityErrors } from './identity.errors.js';

export const FIREBASE_VERIFIER = Symbol('FIREBASE_VERIFIER');
const appName = 'yonababy';

export type VerifiedFirebaseIdentity = {
  uid: string;
  email: string;
  emailVerified: boolean;
  signInProvider: string;
};

export type FirebaseAdminCredential = {
  projectId: string;
  clientEmail: string;
  privateKey: string;
};

export interface FirebaseIdTokenVerifier {
  verify(idToken: string): Promise<VerifiedFirebaseIdentity>;
}

@Injectable()
export class FirebaseAdminTokenVerifier implements FirebaseIdTokenVerifier {
  private readonly logger = new Logger(FirebaseAdminTokenVerifier.name);

  constructor(private readonly credential: FirebaseAdminCredential) {}

  async verify(idToken: string): Promise<VerifiedFirebaseIdentity> {
    if (!this.credential.projectId || !this.credential.clientEmail || !this.credential.privateKey) {
      throw identityErrors.identityNotConfigured();
    }
    try {
      const decoded = await getAuth(this.app()).verifyIdToken(idToken, true);
      if (!decoded.uid) {
        throw identityErrors.invalidFirebaseToken();
      }
      return {
        uid: decoded.uid,
        email: (decoded.email ?? '').trim().toLowerCase(),
        emailVerified: decoded.email_verified === true,
        signInProvider: decoded.firebase?.sign_in_provider ?? '',
      };
    } catch (error) {
      if (error instanceof ApiError) {
        throw error;
      }
      this.logger.warn('Firebase kimlik belirteci doğrulanamadı');
      throw identityErrors.invalidFirebaseToken();
    }
  }

  private app(): App {
    const existing = getApps().find((app) => app.name === appName);
    if (existing) {
      return existing;
    }
    try {
      return initializeApp(
        {
          credential: cert({
            projectId: this.credential.projectId,
            clientEmail: this.credential.clientEmail,
            privateKey: this.credential.privateKey,
          }),
        },
        appName,
      );
    } catch {
      const again = getApps().find((app) => app.name === appName);
      if (again) {
        return again;
      }
      throw identityErrors.identityNotConfigured();
    }
  }
}
