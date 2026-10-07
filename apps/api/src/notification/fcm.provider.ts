import { Injectable } from '@nestjs/common';
import { FcmService } from './fcm.service.js';
import type { PushDelivery, PushMessage, PushProvider } from './push-provider.js';

@Injectable()
export class FcmProvider implements PushProvider {
  constructor(private readonly fcm: FcmService) {}

  send(tokens: string[], message: PushMessage): Promise<PushDelivery[]> {
    return this.fcm.sendToTokens(tokens, message);
  }
}
