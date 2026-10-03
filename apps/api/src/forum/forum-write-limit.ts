import { Injectable } from '@nestjs/common';
import { ApiError } from '../common/api-error.js';

const WINDOW_MS = 60_000;
const MAX_WRITES = 8;

@Injectable()
export class ForumWriteLimit {
  private readonly hits = new Map<string, number[]>();

  assert(userId: string, now = Date.now()): void {
    const recent = (this.hits.get(userId) ?? []).filter((stamp) => stamp > now - WINDOW_MS);
    if (recent.length >= MAX_WRITES) {
      throw new ApiError(429, 'rate_limited', 'Kısa süre içinde çok fazla yazma denendi.');
    }
    recent.push(now);
    this.hits.set(userId, recent);
  }
}
