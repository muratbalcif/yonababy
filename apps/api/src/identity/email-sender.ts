export const EMAIL_SENDER = Symbol('EMAIL_SENDER');

export type PasswordResetMessage = {
  to: string;
  token: string;
};

export interface EmailSender {
  readonly configured: boolean;
  sendPasswordReset(message: PasswordResetMessage): Promise<void>;
}

export class UnconfiguredEmailSender implements EmailSender {
  readonly configured = false;

  sendPasswordReset(): Promise<void> {
    return Promise.resolve();
  }
}
