import { randomBytes } from 'node:crypto';
import { Inject, Injectable, Logger } from '@nestjs/common';
import { assertEmail, assertPasswordPolicy } from './identity-policy.js';
import { identityErrors } from './identity.errors.js';
import { IDENTITY_STORE, type IdentityStore } from './identity.store.js';
import { AttemptLimiter, LOGIN_ATTEMPTS } from './attempt-limiter.js';
import { CloudflareEmailError } from './cloudflare-email-sender.js';
import { EMAIL_SENDER, type EmailSender } from './email-sender.js';
import { PasswordService } from './password.service.js';
import { hashToken } from './token.service.js';

export const PASSWORD_RESET_ACCEPTED =
  'E-posta adresin kayıtlıysa sıfırlama bağlantısı gönderilir.';

@Injectable()
export class PasswordResetService {
  private readonly logger = new Logger(PasswordResetService.name);

  constructor(
    @Inject(IDENTITY_STORE) private readonly store: IdentityStore,
    private readonly passwords: PasswordService,
    @Inject(EMAIL_SENDER) private readonly email: EmailSender,
    @Inject(LOGIN_ATTEMPTS) private readonly attempts: AttemptLimiter,
    private readonly ttlSeconds: number,
  ) {}

  async requestReset(emailInput: string): Promise<void> {
    if (!this.email.configured) {
      this.logger.warn('Parola sıfırlama e-postası yapılandırılmadı: EmailSender kapalı');
      throw identityErrors.emailNotConfigured();
    }
    const email = assertEmail(emailInput);
    const key = `reset:${email}`;
    this.attempts.assertAllowed(key);
    this.attempts.recordFailure(key);
    const user = await this.store.findUserByEmail(email);
    const identity = user
      ? await this.store.findPasswordIdentity(user.id)
      : null;
    if (!user || !identity?.passwordHash) {
      return;
    }
    const token = randomBytes(32).toString('base64url');
    try {
      await this.store.transaction(async (tx) => {
        await tx.createPasswordReset({
          userId: user.id,
          tokenHash: hashToken(token),
          expiresAt: new Date(Date.now() + this.ttlSeconds * 1000),
        });
        await this.email.sendPasswordReset({ to: email, token });
      });
    } catch (error) {
      const kind = error instanceof CloudflareEmailError ? error.kind : 'unknown';
      this.logger.warn(`Parola sıfırlama e-postası gönderilemedi: ${kind}`);
    }
  }

  async confirmReset(token: string, password: string): Promise<void> {
    const tokenHash = hashToken(token);
    const reset = await this.store.findPasswordResetByHash(tokenHash);
    if (!reset) {
      throw identityErrors.invalidResetToken();
    }
    const user = await this.store.findUserById(reset.userId);
    if (!user?.email) {
      throw identityErrors.invalidResetToken();
    }
    assertPasswordPolicy(password, user.email);
    const passwordHash = await this.passwords.hash(password);
    await this.store.transaction(async (tx) => {
      const consumed = await tx.consumePasswordReset(reset.id);
      if (!consumed) {
        throw identityErrors.invalidResetToken();
      }
      await tx.updatePasswordHash(user.id, passwordHash);
      await tx.revokeAllSessions(user.id);
    });
  }
}
