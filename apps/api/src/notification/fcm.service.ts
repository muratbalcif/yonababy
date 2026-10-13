import { Injectable, Logger } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { fcmPriority } from '@yonababy/shared';
import { cert, getApps, initializeApp, type App } from 'firebase-admin/app';
import { getMessaging, type Messaging } from 'firebase-admin/messaging';
import { mapFcmError } from './fcm-error-mapper.js';
import type { PushDelivery, PushMessage } from './push-provider.js';

export const fcmMulticastLimit = 500;
const appName = 'yonababy';

export function fcmChannel(type: string): string {
  return fcmPriority(type) === 'high' ? 'NUR_HIGH_PRIORITY' : 'NUR_ALERTS_V2';
}

export function isPermanentFcmError(code: string, message: string | null = null): boolean {
  return mapFcmError(code, message).deactivateDevice;
}

export function tokenBatches(tokens: string[], size = fcmMulticastLimit): string[][] {
  const batches: string[][] = [];
  for (let index = 0; index < tokens.length; index += size) {
    batches.push(tokens.slice(index, index + size));
  }
  return batches;
}

@Injectable()
export class FcmService {
  private readonly logger = new Logger('FcmService');

  constructor(private readonly config: ConfigService) {}

  async sendToToken(token: string, message: PushMessage): Promise<PushDelivery> {
    const [result] = await this.sendToTokens([token], message);
    return result ?? { token, ok: false, invalid: false, id: null, errorCode: 'fcm_failed', error: 'fcm_failed' };
  }

  async sendToTokens(tokens: string[], message: PushMessage): Promise<PushDelivery[]> {
    if (tokens.length === 0) {
      return [];
    }
    this.logger.log(`FCM_SEND_STARTED type=${message.type} notificationId=${message.notificationId} tokens=${tokens.length}`);
    const messaging = this.messaging();
    if (!messaging) {
      this.logger.error('FCM_SEND_ERROR errorCode=fcm_unconfigured message=fcm_unconfigured');
      this.logger.log(`FCM_SEND_RESULT accepted=0 failed=${tokens.length} invalidTokens=0 temporaryErrors=0 permanentErrors=${tokens.length}`);
      return tokens.map((token) => ({ token, ok: false, invalid: false, id: null, errorCode: 'fcm_unconfigured', error: 'fcm_unconfigured' }));
    }
    const priority = fcmPriority(message.type);
    const results: PushDelivery[] = [];
    const tally = { accepted: 0, failed: 0, invalidTokens: 0, temporaryErrors: 0, permanentErrors: 0 };
    for (const slice of tokenBatches(tokens)) {
      try {
        const response = await messaging.sendEachForMulticast({
          tokens: slice,
          notification: { title: message.title, body: message.body },
          data: {
            type: message.type,
            notificationId: message.notificationId,
            title: message.title,
            body: message.body,
            deepLink: message.link,
            referenceId: message.referenceId,
          },
          android: {
            priority,
            notification: { channelId: fcmChannel(message.type) },
          },
          apns: { headers: { 'apns-priority': priority === 'high' ? '10' : '5' } },
        });
        response.responses.forEach((item, index) => {
          const token = slice[index] ?? '';
          if (item.success) {
            tally.accepted += 1;
            results.push({ token, ok: true, invalid: false, id: item.messageId ?? null, errorCode: null, error: null });
            return;
          }
          const code = item.error?.code ?? '';
          const text = item.error?.message ?? (code || 'fcm_failed');
          const invalid = isPermanentFcmError(code, text);
          this.recordFcmFailure(tally, code || 'fcm_failed', text, invalid);
          results.push({
            token,
            ok: false,
            invalid,
            id: null,
            errorCode: code || 'fcm_failed',
            error: text,
          });
        });
      } catch (error) {
        const reason = error instanceof Error ? error.message : 'fcm_failed';
        for (const token of slice) {
          this.recordFcmFailure(tally, 'fcm_failed', reason, false);
          results.push({ token, ok: false, invalid: false, id: null, errorCode: 'fcm_failed', error: reason });
        }
      }
    }
    this.logger.log(
      `FCM_SEND_RESULT accepted=${tally.accepted} failed=${tally.failed} invalidTokens=${tally.invalidTokens} temporaryErrors=${tally.temporaryErrors} permanentErrors=${tally.permanentErrors}`,
    );
    return results;
  }

  private recordFcmFailure(
    tally: { failed: number; invalidTokens: number; temporaryErrors: number; permanentErrors: number },
    code: string,
    message: string,
    invalid: boolean,
  ): void {
    const safe = message.replace(/[A-Za-z0-9_:-]{20,}/g, '***');
    tally.failed += 1;
    if (invalid) {
      tally.invalidTokens += 1;
      this.logger.error(`INVALID_TOKEN errorCode=${code} message=${safe}`);
    } else if (mapFcmError(code, message).class === 'TEMPORARY' || mapFcmError(code, message).class === 'UNKNOWN') {
      tally.temporaryErrors += 1;
    } else {
      tally.permanentErrors += 1;
    }
    this.logger.error(`FCM_SEND_ERROR errorCode=${code} message=${safe}`);
  }

  private messaging(): Messaging | null {
    const projectId = this.config.get<string>('FCM_PROJECT_ID') ?? '';
    const clientEmail = this.config.get<string>('FCM_CLIENT_EMAIL') ?? '';
    const privateKey = this.config.get<string>('FCM_PRIVATE_KEY') ?? '';
    if (!projectId || !clientEmail || !privateKey) {
      return null;
    }
    try {
      return getMessaging(this.app(projectId, clientEmail, privateKey));
    } catch {
      return null;
    }
  }

  private app(projectId: string, clientEmail: string, privateKey: string): App {
    const existing = getApps().find((app) => app.name === appName);
    if (existing) {
      return existing;
    }
    return initializeApp({ credential: cert({ projectId, clientEmail, privateKey }) }, appName);
  }
}
