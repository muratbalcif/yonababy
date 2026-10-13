import { ConfigService } from '@nestjs/config';
import { describe, expect, it } from 'vitest';
import { FcmService, fcmChannel, isPermanentFcmError, tokenBatches } from './fcm.service.js';

describe('FCM provider', () => {
  it('splits tokens at the multicast limit and maps channels', () => {
    const tokens = Array.from({ length: 501 }, (_, index) => `token-${index}`);
    const batches = tokenBatches(tokens);
    expect(batches).toHaveLength(2);
    expect(batches[0]).toHaveLength(500);
    expect(batches[1]).toEqual(['token-500']);
    expect(fcmChannel('SECURITY')).toBe('NUR_HIGH_PRIORITY');
    expect(fcmChannel('DAILY_CONTENT')).toBe('NUR_ALERTS_V2');
    expect(isPermanentFcmError('messaging/registration-token-not-registered')).toBe(true);
    expect(isPermanentFcmError('messaging/invalid-argument')).toBe(false);
  });

  it('does not call Firebase when the service account is missing', async () => {
    const config = { get: () => '' } as unknown as ConfigService;
    const service = new FcmService(config);
    const result = await service.sendToTokens(['device-token'], {
      title: 'Başlık',
      body: 'Gövde',
      link: 'nur://home',
      type: 'SYSTEM',
      notificationId: 'notice-1',
      referenceId: 'system:1',
    });
    expect(result).toEqual([
      { token: 'device-token', ok: false, invalid: false, id: null, errorCode: 'fcm_unconfigured', error: 'fcm_unconfigured' },
    ]);
  });
});