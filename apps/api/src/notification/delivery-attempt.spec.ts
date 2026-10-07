import { describe, expect, it } from 'vitest';
import { claimAttempt, deliveryKind, deliveryPatch, dueRetry, maskSecret, pairByIndex, recoverStaleSending } from './delivery-attempt.js';

const now = new Date('2026-10-07T07:00:00.000Z');

describe('FCM delivery attempts', () => {
  it('maps Firebase Admin 14.5.0 codes without guessing names', () => {
    expect(deliveryKind(true, null)).toBe('sent');
    expect(deliveryKind(false, 'messaging/server-unavailable')).toBe('retry');
    expect(deliveryKind(false, 'messaging/internal-error')).toBe('retry');
    expect(deliveryKind(false, 'messaging/unknown-error')).toBe('retry');
    expect(deliveryKind(false, 'messaging/message-rate-exceeded')).toBe('retry');
    expect(deliveryKind(false, 'fcm_failed')).toBe('retry');
    expect(deliveryKind(false, 'messaging/registration-token-not-registered')).toBe('invalid');
    expect(deliveryKind(false, 'messaging/invalid-registration-token')).toBe('invalid');
    expect(deliveryKind(false, 'messaging/installation-id-not-registered')).toBe('invalid');
    expect(deliveryKind(false, 'messaging/invalid-argument')).toBe('permanent');
  });

  it('retries the same delivery twice then stops', () => {
    const first = deliveryPatch({
      ok: false,
      code: 'messaging/server-unavailable',
      message: 'unavailable',
      messageId: null,
      attemptCount: 1,
      now,
      token: 'device-token',
    });
    expect(first?.status).toBe('RETRYING');
    expect(first?.nextRetryAt?.toISOString()).toBe('2026-10-07T07:05:00.000Z');
    expect(first?.deactivateDevice).toBe(false);

    const second = deliveryPatch({
      ok: false,
      code: 'messaging/internal-error',
      message: 'internal',
      messageId: null,
      attemptCount: 2,
      now,
      token: 'device-token',
    });
    expect(second?.status).toBe('RETRYING');
    expect(second?.nextRetryAt?.toISOString()).toBe('2026-10-07T07:30:00.000Z');

    const third = deliveryPatch({
      ok: false,
      code: 'messaging/server-unavailable',
      message: 'unavailable',
      messageId: null,
      attemptCount: 3,
      now,
      token: 'device-token',
    });
    expect(third?.status).toBe('FAILED');
    expect(third?.nextRetryAt).toBeNull();
  });

  it('accepts a later success and closes an invalid token', () => {
    const sent = deliveryPatch({
      ok: true,
      code: null,
      message: null,
      messageId: 'fcm-1',
      attemptCount: 2,
      now,
      token: 'device-token',
    });
    expect(sent).toMatchObject({ status: 'SENT', providerMessageId: 'fcm-1', nextRetryAt: null, deactivateDevice: false });

    const invalid = deliveryPatch({
      ok: false,
      code: 'messaging/registration-token-not-registered',
      message: 'token device-token is gone',
      messageId: null,
      attemptCount: 1,
      now,
      token: 'device-token',
    });
    expect(invalid?.status).toBe('FAILED');
    expect(invalid?.deactivateDevice).toBe(true);
    expect(invalid?.lastErrorMessage).not.toContain('device-token');
    expect(maskSecret('see device-token', 'device-token')).toBe('see [token]');
  });

  it('counts each FCM start and stops at three', () => {
    expect(claimAttempt('PENDING', 0)).toEqual({ owned: true, attemptCount: 1, send: true });
    expect(deliveryPatch({
      ok: false,
      code: 'messaging/server-unavailable',
      message: 'unavailable',
      messageId: null,
      attemptCount: 1,
      now,
      token: 'device-token',
    })?.status).toBe('RETRYING');
    expect(claimAttempt('RETRYING', 1)).toEqual({ owned: true, attemptCount: 2, send: true });
    expect(deliveryPatch({
      ok: false,
      code: 'messaging/server-unavailable',
      message: 'unavailable',
      messageId: null,
      attemptCount: 2,
      now,
      token: 'device-token',
    })?.status).toBe('RETRYING');
    expect(claimAttempt('RETRYING', 2)).toEqual({ owned: true, attemptCount: 3, send: true });
    expect(deliveryPatch({
      ok: false,
      code: 'messaging/server-unavailable',
      message: 'unavailable',
      messageId: null,
      attemptCount: 3,
      now,
      token: 'device-token',
    })).toMatchObject({ status: 'FAILED', nextRetryAt: null, attemptCount: 3 });
    expect(claimAttempt('RETRYING', 3)).toEqual({ owned: true, attemptCount: 3, send: false });
    expect(claimAttempt('SENDING', 1).owned).toBe(false);
  });

  it('returns a crashed send to the queue without a new attempt', () => {
    expect(recoverStaleSending(1, now)).toEqual({ status: 'RETRYING', nextRetryAt: now, attemptCount: 1 });
    expect(recoverStaleSending(3, now)).toEqual({ status: 'FAILED', nextRetryAt: null, attemptCount: 3 });
  });

  it('keeps each batch index on its own delivery', () => {
    const paired = pairByIndex(
      [{ id: 'A', token: 'token-aaaa' }, { id: 'B', token: 'token-bbbb' }, { id: 'C', token: 'token-cccc' }],
      [
        { ok: true, code: null, message: null, messageId: 'm-a' },
        { ok: false, code: 'messaging/server-unavailable', message: 'unavailable', messageId: null },
        { ok: false, code: 'messaging/registration-token-not-registered', message: 'gone token-cccc', messageId: null },
      ],
    );
    const patches = paired.map(({ item, result }) => deliveryPatch({
      ok: result?.ok === true,
      code: result?.code ?? 'fcm_failed',
      message: result?.message ?? null,
      messageId: result?.messageId ?? null,
      attemptCount: 1,
      now,
      token: item.token,
    }));
    expect(patches.map((patch) => patch?.status)).toEqual(['SENT', 'RETRYING', 'FAILED']);
    expect(patches[0]?.providerMessageId).toBe('m-a');
    expect(patches[2]?.deactivateDevice).toBe(true);
    expect(patches[2]?.lastErrorMessage).not.toContain('token-cccc');
    expect(dueRetry('SENT', now, now)).toBe(false);
    expect(dueRetry('FAILED', now, now)).toBe(false);
    expect(dueRetry('RETRYING', new Date('2026-10-07T07:05:00.000Z'), now)).toBe(false);
    expect(dueRetry('RETRYING', now, now)).toBe(true);
    expect(deliveryPatch({
      ok: false,
      code: 'messaging/server-unavailable',
      message: 'unavailable',
      messageId: null,
      attemptCount: 4,
      now,
      token: 'device-token',
    })).toBeNull();
  });

  it('applies one batch of 100 responses to the matching delivery', () => {
    const items = Array.from({ length: 100 }, (_, index) => ({ id: `d-${index}` }));
    const results = items.map((_, index) => {
      if (index < 96) {
        return { ok: true, code: null, messageId: `m-${index}` };
      }
      if (index < 99) {
        return { ok: false, code: 'messaging/server-unavailable', messageId: null };
      }
      return { ok: false, code: 'messaging/registration-token-not-registered', messageId: null };
    });
    const patches = pairByIndex(items, results).map(({ item, result }, index) => deliveryPatch({
      ok: result?.ok === true,
      code: result?.code ?? 'fcm_failed',
      message: 'gone',
      messageId: result?.messageId ?? null,
      attemptCount: 1,
      now,
      token: `token-${String(index).padStart(4, '0')}`,
    }));
    expect(patches.filter((patch) => patch?.status === 'SENT')).toHaveLength(96);
    expect(patches.filter((patch) => patch?.status === 'RETRYING')).toHaveLength(3);
    expect(patches.filter((patch) => patch?.status === 'FAILED' && patch.deactivateDevice)).toHaveLength(1);
    expect(patches[0]?.providerMessageId).toBe('m-0');
    expect(patches[98]?.status).toBe('RETRYING');
    expect(patches[99]?.status).toBe('FAILED');
    expect(dueRetry('SENT', now, now)).toBe(false);
    expect(dueRetry('FAILED', null, now)).toBe(false);
    expect(dueRetry('PENDING', now, now)).toBe(false);
  });

  it('uses the admin attempt cap and delays', () => {
    const policy = { maxAttempts: 4, retryEnabled: true, delayFirstMs: 60_000, delaySecondMs: 90_000 };
    const third = deliveryPatch({
      ok: false,
      code: 'messaging/server-unavailable',
      message: 'unavailable',
      messageId: null,
      attemptCount: 3,
      now,
      token: 'device-token',
      policy,
    });
    expect(third?.status).toBe('RETRYING');
    expect(third?.nextRetryAt?.toISOString()).toBe('2026-10-07T07:01:30.000Z');
    expect(claimAttempt('RETRYING', 3, policy.maxAttempts)).toEqual({ owned: true, attemptCount: 4, send: true });
    const fourth = deliveryPatch({
      ok: false,
      code: 'messaging/internal-error',
      message: 'internal',
      messageId: null,
      attemptCount: 4,
      now,
      token: 'device-token',
      policy,
    });
    expect(fourth).toMatchObject({ status: 'FAILED', nextRetryAt: null, attemptCount: 4, deactivateDevice: false });
    expect(deliveryPatch({
      ok: false,
      code: 'messaging/server-unavailable',
      message: 'unavailable',
      messageId: null,
      attemptCount: 5,
      now,
      token: 'device-token',
      policy,
    })).toBeNull();
    expect(claimAttempt('SENT', 1, 5).owned).toBe(false);
    expect(claimAttempt('FAILED', 1, 5).owned).toBe(false);
  });

  it('does not retry a payload, configuration, or exhausted unknown error', () => {
    const payload = deliveryPatch({
      ok: false,
      code: 'messaging/invalid-argument',
      message: 'Request contains an invalid argument.',
      messageId: null,
      attemptCount: 1,
      now,
      token: 'device-token',
    });
    expect(payload).toMatchObject({ status: 'FAILED', deactivateDevice: false, errorClass: 'PERMANENT_REQUEST' });
    const token = deliveryPatch({
      ok: false,
      code: 'messaging/invalid-argument',
      message: 'The registration token is not a valid FCM registration token',
      messageId: null,
      attemptCount: 1,
      now,
      token: 'device-token',
    });
    expect(token).toMatchObject({ status: 'FAILED', deactivateDevice: true, errorClass: 'PERMANENT_TOKEN' });
    const config = deliveryPatch({
      ok: false,
      code: 'messaging/mismatched-credential',
      message: 'sender',
      messageId: null,
      attemptCount: 1,
      now,
      token: 'device-token',
    });
    expect(config).toMatchObject({ status: 'FAILED', deactivateDevice: false, errorClass: 'CONFIG_ERROR' });
    const unknown = deliveryPatch({
      ok: false,
      code: 'messaging/not-a-documented-code',
      message: 'later',
      messageId: null,
      attemptCount: 1,
      now,
      token: 'device-token',
    });
    expect(unknown?.status).toBe('RETRYING');
    expect(unknown?.errorClass).toBe('UNKNOWN');
    const closed = deliveryPatch({
      ok: false,
      code: 'messaging/unknown-error',
      message: 'later',
      messageId: null,
      attemptCount: 3,
      now,
      token: 'device-token',
    });
    expect(closed).toMatchObject({ status: 'FAILED', nextRetryAt: null, errorClass: 'UNKNOWN' });
  });
});
