export const maxDeliveryAttempts = 3;
export const staleSendingMs = 10 * 60 * 1000;
const retryDelaysMs = [5 * 60 * 1000, 30 * 60 * 1000];

const invalidTokenCodes = new Set([
  'messaging/registration-token-not-registered',
  'messaging/invalid-registration-token',
  'messaging/installation-id-not-registered',
]);

const temporaryCodes = new Set([
  'messaging/server-unavailable',
  'messaging/internal-error',
  'messaging/unknown-error',
  'messaging/message-rate-exceeded',
  'messaging/device-message-rate-exceeded',
  'messaging/topics-message-rate-exceeded',
  'messaging/topics-subscription-rate-exceeded',
  'fcm_failed',
  'fcm_unconfigured',
]);

export type DeliveryKind = 'sent' | 'retry' | 'invalid' | 'permanent';

export function deliveryKind(ok: boolean, code: string | null): DeliveryKind {
  if (ok) {
    return 'sent';
  }
  const name = (code ?? '').trim();
  if (invalidTokenCodes.has(name)) {
    return 'invalid';
  }
  if (temporaryCodes.has(name)) {
    return 'retry';
  }
  return 'permanent';
}

export function retryDelayMs(attemptCount: number): number | null {
  return retryDelaysMs[attemptCount - 1] ?? null;
}

export function claimAttempt(status: string, attemptCount: number): { owned: boolean; attemptCount: number; send: boolean } {
  if ((status !== 'PENDING' && status !== 'RETRYING') || attemptCount >= maxDeliveryAttempts) {
    return { owned: status === 'PENDING' || status === 'RETRYING', attemptCount, send: false };
  }
  return { owned: true, attemptCount: attemptCount + 1, send: true };
}

export function recoverStaleSending(attemptCount: number, now: Date): { status: 'RETRYING' | 'FAILED'; nextRetryAt: Date | null; attemptCount: number } {
  if (attemptCount >= maxDeliveryAttempts) {
    return { status: 'FAILED', nextRetryAt: null, attemptCount };
  }
  return { status: 'RETRYING', nextRetryAt: now, attemptCount };
}

export type DeliveryPatch = {
  status: 'SENT' | 'RETRYING' | 'FAILED';
  attemptCount: number;
  nextRetryAt: Date | null;
  providerMessageId: string | null;
  lastErrorCode: string | null;
  lastErrorMessage: string | null;
  sentAt: Date | null;
  deactivateDevice: boolean;
};

export function dueRetry(status: string, nextRetryAt: Date | null, now: Date): boolean {
  return status === 'RETRYING' && nextRetryAt !== null && nextRetryAt.getTime() <= now.getTime();
}

export function pairByIndex<T, R>(items: T[], results: R[]): { item: T; result: R | null }[] {
  return items.map((item, index) => ({ item, result: results[index] ?? null }));
}

export function deliveryPatch(input: {
  ok: boolean;
  code: string | null;
  message: string | null;
  messageId: string | null;
  attemptCount: number;
  now: Date;
  token: string;
}): DeliveryPatch | null {
  if (input.attemptCount < 1 || input.attemptCount > maxDeliveryAttempts) {
    return null;
  }
  const kind = deliveryKind(input.ok, input.code);
  if (kind === 'sent') {
    return {
      status: 'SENT',
      attemptCount: input.attemptCount,
      nextRetryAt: null,
      providerMessageId: input.messageId,
      lastErrorCode: null,
      lastErrorMessage: null,
      sentAt: input.now,
      deactivateDevice: false,
    };
  }
  const delay = kind === 'retry' ? retryDelayMs(input.attemptCount) : null;
  const retry = delay !== null;
  return {
    status: retry ? 'RETRYING' : 'FAILED',
    attemptCount: input.attemptCount,
    nextRetryAt: retry ? new Date(input.now.getTime() + delay) : null,
    providerMessageId: null,
    lastErrorCode: input.code,
    lastErrorMessage: maskSecret(input.message ?? input.code ?? 'fcm_failed', input.token),
    sentAt: null,
    deactivateDevice: kind === 'invalid',
  };
}

export function maskSecret(message: string, secret: string): string {
  const hidden = secret.length >= 8 ? message.split(secret).join('[token]') : message;
  return hidden.slice(0, 300);
}

export function deliveryLog(input: {
  notificationId: string;
  deliveryId: string;
  deviceId: string | null;
  attemptCount: number;
  status: string;
  fcmErrorCode: string | null;
  deactivateDevice: boolean;
}): string {
  const event = input.deactivateDevice
    ? 'notification_invalid_token'
    : input.status === 'SENT'
      ? 'notification_sent'
      : input.status === 'RETRYING'
        ? 'notification_retry'
        : 'notification_failed';
  return JSON.stringify({
    event,
    notificationId: input.notificationId,
    deliveryId: input.deliveryId,
    deviceId: input.deviceId,
    attemptCount: input.attemptCount,
    status: input.status,
    fcmErrorCode: input.fcmErrorCode,
  });
}
