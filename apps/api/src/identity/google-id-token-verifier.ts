import { Injectable, Logger } from '@nestjs/common';
import { OAuth2Client } from 'google-auth-library';
import { ApiError } from '../common/api-error.js';
import { identityErrors } from './identity.errors.js';

export const GOOGLE_VERIFIER = Symbol('GOOGLE_VERIFIER');

export type VerifiedGoogleIdentity = {
  subject: string;
  email: string;
  emailVerified: boolean;
};

export interface GoogleIdTokenVerifier {
  verify(idToken: string): Promise<VerifiedGoogleIdentity>;
}

@Injectable()
export class GoogleAuthLibraryVerifier implements GoogleIdTokenVerifier {
  private readonly logger = new Logger(GoogleAuthLibraryVerifier.name);
  private readonly client = new OAuth2Client();

  constructor(private readonly clientIds: string[]) {}

  async verify(idToken: string): Promise<VerifiedGoogleIdentity> {
    if (this.clientIds.length === 0) {
      throw identityErrors.identityNotConfigured();
    }

    try {
      const ticket = await this.client.verifyIdToken({
        idToken,
        audience: this.clientIds,
      });
      const payload = ticket.getPayload();
      const issuerAllowed =
        payload?.iss === 'accounts.google.com' ||
        payload?.iss === 'https://accounts.google.com';
      if (!payload?.sub || !issuerAllowed) {
        throw identityErrors.invalidGoogleToken();
      }
      return {
        subject: payload.sub,
        email: payload.email ?? '',
        emailVerified: payload.email_verified === true,
      };
    } catch (error) {
      if (error instanceof ApiError) {
        throw error;
      }
      this.logger.warn('Google kimlik belirteci doğrulanamadı');
      throw identityErrors.invalidGoogleToken();
    }
  }
}
