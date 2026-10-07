export const fcmErrorClasses = [
  'PERMANENT_TOKEN',
  'PERMANENT_REQUEST',
  'TEMPORARY',
  'CONFIG_ERROR',
  'UNKNOWN',
] as const;

export type FcmErrorClass = (typeof fcmErrorClasses)[number];

export type FcmErrorDecision = {
  class: FcmErrorClass;
  retry: boolean;
  deactivateDevice: boolean;
  alert: boolean;
};

const tokenCodes = new Set([
  'registration-token-not-registered',
  'invalid-registration-token',
  'installation-id-not-registered',
  'UNREGISTERED',
  'UNREGISTERED_FID',
  'NOT_FOUND',
  'NotRegistered',
  'InvalidRegistration',
]);

const requestCodes = new Set([
  'invalid-payload',
  'invalid-data-payload-key',
  'payload-size-limit-exceeded',
  'invalid-options',
  'invalid-package-name',
  'invalid-recipient',
  'too-many-topics',
  'InvalidParameters',
  'InvalidPackageName',
  'MessageTooBig',
  'InvalidDataKey',
  'InvalidTtl',
]);

const temporaryCodes = new Set([
  'server-unavailable',
  'internal-error',
  'message-rate-exceeded',
  'device-message-rate-exceeded',
  'topics-message-rate-exceeded',
  'topics-subscription-rate-exceeded',
  'fcm_failed',
  'UNAVAILABLE',
  'INTERNAL',
  'QUOTA_EXCEEDED',
  'DEADLINE_EXCEEDED',
  'RESOURCE_EXHAUSTED',
  'Unavailable',
  'InternalServerError',
  'DeviceMessageRateExceeded',
  'TopicsMessageRateExceeded',
]);

const configCodes = new Set([
  'mismatched-credential',
  'third-party-auth-error',
  'authentication-error',
  'invalid-apns-credentials',
  'fcm_unconfigured',
  'SENDER_ID_MISMATCH',
  'MismatchSenderId',
  'THIRD_PARTY_AUTH_ERROR',
  'PERMISSION_DENIED',
  'UNAUTHENTICATED',
  'APNS_AUTH_ERROR',
  'InvalidApnsCredential',
]);

function bare(code: string): string {
  const trimmed = code.trim();
  return trimmed.startsWith('messaging/') ? trimmed.slice('messaging/'.length) : trimmed;
}

function decision(kind: FcmErrorClass): FcmErrorDecision {
  if (kind === 'PERMANENT_TOKEN') {
    return { class: kind, retry: false, deactivateDevice: true, alert: false };
  }
  if (kind === 'CONFIG_ERROR') {
    return { class: kind, retry: false, deactivateDevice: false, alert: true };
  }
  if (kind === 'UNKNOWN') {
    return { class: kind, retry: true, deactivateDevice: false, alert: true };
  }
  if (kind === 'TEMPORARY') {
    return { class: kind, retry: true, deactivateDevice: false, alert: false };
  }
  return { class: 'PERMANENT_REQUEST', retry: false, deactivateDevice: false, alert: false };
}

export function tokenConfirmed(message: string | null): boolean {
  const text = (message ?? '').toLowerCase();
  if (text.includes('registration token is not a valid')) {
    return true;
  }
  if (text.includes('invalid registration token')) {
    return true;
  }
  return text.includes('message.token') && (text.includes('invalid') || text.includes('not a valid'));
}

export function mapFcmError(code: string | null, message: string | null): FcmErrorDecision {
  const name = bare(code ?? '');
  if (!name || name === 'unknown-error' || name === 'UNSPECIFIED_ERROR' || name === 'UNKNOWN') {
    return decision('UNKNOWN');
  }
  if (name === 'invalid-argument' || name === 'INVALID_ARGUMENT') {
    return decision(tokenConfirmed(message) ? 'PERMANENT_TOKEN' : 'PERMANENT_REQUEST');
  }
  if (tokenCodes.has(name)) {
    return decision('PERMANENT_TOKEN');
  }
  if (requestCodes.has(name)) {
    return decision('PERMANENT_REQUEST');
  }
  if (configCodes.has(name)) {
    return decision('CONFIG_ERROR');
  }
  if (temporaryCodes.has(name)) {
    return decision('TEMPORARY');
  }
  return decision('UNKNOWN');
}
