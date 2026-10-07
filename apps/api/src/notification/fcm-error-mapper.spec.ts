import { describe, expect, it } from 'vitest';
import { mapFcmError } from './fcm-error-mapper.js';

describe('FCM error mapper', () => {
  it('closes an invalid token and deactivates the device', () => {
    expect(mapFcmError('messaging/registration-token-not-registered', 'gone')).toMatchObject({
      class: 'PERMANENT_TOKEN',
      retry: false,
      deactivateDevice: true,
    });
    expect(mapFcmError('messaging/invalid-registration-token', 'gone').deactivateDevice).toBe(true);
    expect(mapFcmError('UNREGISTERED', 'gone')).toMatchObject({ class: 'PERMANENT_TOKEN', deactivateDevice: true, retry: false });
    expect(mapFcmError('InvalidRegistration', 'gone').class).toBe('PERMANENT_TOKEN');
  });

  it('keeps the device when the payload is invalid', () => {
    for (const code of [
      'messaging/invalid-payload',
      'messaging/invalid-data-payload-key',
      'messaging/payload-size-limit-exceeded',
      'messaging/invalid-options',
      'messaging/invalid-package-name',
    ]) {
      expect(mapFcmError(code, 'bad payload')).toMatchObject({
        class: 'PERMANENT_REQUEST',
        retry: false,
        deactivateDevice: false,
      });
    }
  });

  it('splits INVALID_ARGUMENT into a token failure or a request failure', () => {
    const payload = mapFcmError('messaging/invalid-argument', 'Request contains an invalid argument.');
    expect(payload).toMatchObject({ class: 'PERMANENT_REQUEST', retry: false, deactivateDevice: false });
    const token = mapFcmError('INVALID_ARGUMENT', 'The registration token is not a valid FCM registration token');
    expect(token).toMatchObject({ class: 'PERMANENT_TOKEN', retry: false, deactivateDevice: true });
    const field = mapFcmError('messaging/invalid-argument', 'Invalid argument at message.token');
    expect(field.deactivateDevice).toBe(true);
  });

  it('retries temporary errors and alerts on configuration or unknown errors', () => {
    expect(mapFcmError('messaging/server-unavailable', 'down')).toMatchObject({ class: 'TEMPORARY', retry: true, deactivateDevice: false });
    expect(mapFcmError('DEADLINE_EXCEEDED', 'slow').class).toBe('TEMPORARY');
    expect(mapFcmError('QUOTA_EXCEEDED', 'slow').class).toBe('TEMPORARY');
    expect(mapFcmError('messaging/mismatched-credential', 'sender')).toMatchObject({
      class: 'CONFIG_ERROR',
      retry: false,
      deactivateDevice: false,
      alert: true,
    });
    expect(mapFcmError('SENDER_ID_MISMATCH', 'sender').class).toBe('CONFIG_ERROR');
    expect(mapFcmError('messaging/third-party-auth-error', 'apns').class).toBe('CONFIG_ERROR');
    expect(mapFcmError('invalid-apns-credentials', 'apns').class).toBe('CONFIG_ERROR');
    expect(mapFcmError('fcm_unconfigured', 'missing')).toMatchObject({ class: 'CONFIG_ERROR', retry: false, deactivateDevice: false });
    expect(mapFcmError('messaging/unknown-error', 'later')).toMatchObject({ class: 'UNKNOWN', retry: true, alert: true, deactivateDevice: false });
    expect(mapFcmError('messaging/not-a-documented-code', 'later').class).toBe('UNKNOWN');
  });
});
