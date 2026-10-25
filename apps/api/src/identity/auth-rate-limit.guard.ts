import {
  CanActivate,
  type ExecutionContext,
  Inject,
  Injectable,
} from '@nestjs/common';
import type { Request } from 'express';
import { AttemptLimiter, IP_ATTEMPTS } from './attempt-limiter.js';

@Injectable()
export class AuthRateLimitGuard implements CanActivate {
  constructor(@Inject(IP_ATTEMPTS) private readonly limiter: AttemptLimiter) {}

  canActivate(context: ExecutionContext): boolean {
    const request = context.switchToHttp().getRequest<Request>();
    const ip = request.ip || request.socket.remoteAddress || 'unknown';
    const key = `${ip}:${request.method}:${request.path}`;
    this.limiter.assertAllowed(key);
    this.limiter.recordFailure(key);
    return true;
  }
}
