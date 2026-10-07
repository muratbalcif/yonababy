import { Injectable } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { fcmPriority } from '@yonababy/shared';
import { cert, getApps, initializeApp, type App } from 'firebase-admin/app';
import { getMessaging, type Messaging } from 'firebase-admin/messaging';
import { mapFcmError } from './fcm-error-mapper.js';
import type { PushDelivery, PushMessage } from './push-provider.js';

export const fcmMulticastLimit = 500;
const appName = 'yonababy';

export function fcmChannel(type: string): string {
  return fcmPriority(type) === 'high' ? 'NUR_HIGH_PRIORITY' : 'NUR_DEFAULT';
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
  constructor(private readonly config: ConfigService) {}

  async sendToToken(token: string, message: PushMessage): Promise<PushDelivery> {
    const [result] = await this.sendToTokens([token], message);
    return result ?? { token, ok: false, invalid: false, id: null, errorCode: 'fcm_failed', error: 'fcm_failed' };
  }

  async sendToTokens(tokens: string[], message: PushMessage): Promise<PushDelivery[]> {
    if (tokens.length === 0) {
      return [];
    }
    const messaging = this.messaging();
    if (!messaging) {
      return tokens.map((token) => ({ token, ok: false, invalid: false, id: null, errorCode: 'fcm_unconfigured', error: 'fcm_unconfigured' }));
    }
    const priority = fcmPriority(message.type);
    const results: PushDelivery[] = [];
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
            results.push({ token, ok: true, invalid: false, id: item.messageId ?? null, errorCode: null, error: null });
            return;
          }
          const code = item.error?.code ?? '';
          results.push({
            token,
            ok: false,
            invalid: isPermanentFcmError(code, item.error?.message ?? null),
            id: null,
            errorCode: code || 'fcm_failed',
            error: item.error?.message ?? (code || 'fcm_failed'),
          });
        });
      } catch (error) {
        const reason = error instanceof Error ? error.message : 'fcm_failed';
        for (const token of slice) {
          results.push({ token, ok: false, invalid: false, id: null, errorCode: 'fcm_failed', error: reason });
        }
      }
    }
    return results;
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
