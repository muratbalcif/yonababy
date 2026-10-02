import { Injectable } from '@nestjs/common';
import { identityErrors } from './identity.errors.js';

export const LOGIN_ATTEMPTS = Symbol('LOGIN_ATTEMPTS');
export const IP_ATTEMPTS = Symbol('IP_ATTEMPTS');

type AttemptWindow = {
  count: number;
  resetAt: number;
};

@Injectable()
export class AttemptLimiter {
  private readonly attempts = new Map<string, AttemptWindow>();

  constructor(
    private readonly maxAttempts: number,
    private readonly windowMs: number,
  ) {}

  assertAllowed(key: string): void {
    const current = this.attempts.get(key);
    if (!current || current.resetAt <= Date.now()) {
      return;
    }
    if (current.count >= this.maxAttempts) {
      throw identityErrors.rateLimited();
    }
  }

  recordFailure(key: string): void {
    const now = Date.now();
    const current = this.attempts.get(key);
    if (!current || current.resetAt <= now) {
      this.attempts.set(key, { count: 1, resetAt: now + this.windowMs });
      return;
    }
    current.count += 1;
  }

  clear(key: string): void {
    this.attempts.delete(key);
  }
}
