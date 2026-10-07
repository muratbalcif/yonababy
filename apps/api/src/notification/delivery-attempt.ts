import { mapFcmError, type FcmErrorClass } from './fcm-error-mapper.js';

export const defaultMaxAttempts = 3;
export const defaultRetryDelayFirstMinutes = 5;
export const defaultRetryDelaySecondMinutes = 30;
export const staleSendingMs = 10 * 60 * 1000;

export type DeliveryPolicy = {
  maxAttempts: number;
  retryEnabled: boolean;
  delayFirstMs: number;
  delaySecondMs: number;
};

export const defaultDeliveryPolicy: DeliveryPolicy = {
  maxAttempts: defaultMaxAttempts,
  retryEnabled: true,
  delayFirstMs: defaultRetryDelayFirstMinutes * 60 * 1000,
  delaySecondMs: defaultRetryDelaySecondMinutes * 60 * 1000,
};

export const maxDeliveryAttempts = defaultDeliveryPolicy.maxAttempts;

export type DeliveryKind = 'sent' | 'retry' | 'invalid' | 'permanent';

export function deliveryKind(ok: boolean, code: string | null, message: string | null = null): DeliveryKind {
  if (ok) {
    return 'sent';
  }
  const mapped = mapFcmError(code, message);
  if (mapped.class === 'PERMANENT_TOKEN') {
    return 'invalid';
  }
  if (mapped.retry) {
    return 'retry';
  }
  return 'permanent';
}

export function retryDelayMs(attemptCount: number, policy: DeliveryPolicy = defaultDeliveryPolicy): number | null {
  if (!policy.retryEnabled || attemptCount < 1 || attemptCount >= policy.maxAttempts) {
    return null;
  }
  return attemptCount === 1 ? policy.delayFirstMs : policy.delaySecondMs;
}

export function claimAttempt(
  status: string,
  attemptCount: number,
  maxAttempts = defaultDeliveryPolicy.maxAttempts,
): { owned: boolean; attemptCount: number; send: boolean } {
  const open = status === 'PENDING' || status === 'RETRYING';
  if (!open || attemptCount >= maxAttempts) {
    return { owned: open, attemptCount, send: false };
  }
  return { owned: true, attemptCount: attemptCount + 1, send: true };
}

export function recoverStaleSending(
  attemptCount: number,
  now: Date,
  maxAttempts = defaultDeliveryPolicy.maxAttempts,
): { status: 'RETRYING' | 'FAILED'; nextRetryAt: Date | null; attemptCount: number } {
  if (attemptCount >= maxAttempts) {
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
  errorClass: FcmErrorClass | null;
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
  policy?: DeliveryPolicy;
}): DeliveryPatch | null {
  const policy = input.policy ?? defaultDeliveryPolicy;
  if (input.attemptCount < 1 || input.attemptCount > policy.maxAttempts) {
    return null;
  }
  if (input.ok) {
    return {
      status: 'SENT',
      attemptCount: input.attemptCount,
      nextRetryAt: null,
      providerMessageId: input.messageId,
      lastErrorCode: null,
      lastErrorMessage: null,
      sentAt: input.now,
      deactivateDevice: false,
      errorClass: null,
    };
  }
  const mapped = mapFcmError(input.code, input.message);
  const delay = mapped.retry ? retryDelayMs(input.attemptCount, policy) : null;
  const retry = delay !== null;
  return {
    status: retry ? 'RETRYING' : 'FAILED',
    attemptCount: input.attemptCount,
    nextRetryAt: retry ? new Date(input.now.getTime() + delay) : null,
    providerMessageId: null,
    lastErrorCode: input.code,
    lastErrorMessage: maskSecret(input.message ?? input.code ?? 'fcm_failed', input.token),
    sentAt: null,
    deactivateDevice: mapped.deactivateDevice,
    errorClass: mapped.class,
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
  fcmErrorClass: FcmErrorClass | null;
  deactivateDevice: boolean;
}): string {
  const event = input.deactivateDevice
    ? 'notification_invalid_token'
    : input.fcmErrorClass === 'CONFIG_ERROR'
      ? 'notification_config_error'
      : input.fcmErrorClass === 'UNKNOWN'
        ? 'notification_unknown'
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
    fcmErrorClass: input.fcmErrorClass,
  });
}
