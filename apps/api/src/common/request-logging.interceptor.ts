import {
  type CallHandler,
  type ExecutionContext,
  Injectable,
  Logger,
  type NestInterceptor,
} from '@nestjs/common';
import type { Request } from 'express';
import { type Observable, tap } from 'rxjs';

@Injectable()
export class RequestLoggingInterceptor implements NestInterceptor {
  private readonly logger = new Logger(RequestLoggingInterceptor.name);

  intercept(context: ExecutionContext, next: CallHandler): Observable<unknown> {
    const request = context.switchToHttp().getRequest<Request>();
    const startedAt = Date.now();
    const requestId = String(request.headers['x-request-id'] ?? '');

    return next.handle().pipe(
      tap({
        next: () => {
          this.log(request, context, startedAt, requestId);
        },
        error: () => {
          this.log(request, context, startedAt, requestId);
        },
      }),
    );
  }

  private log(
    request: Request,
    context: ExecutionContext,
    startedAt: number,
    requestId: string,
  ): void {
    const response = context
      .switchToHttp()
      .getResponse<{ statusCode: number }>();
    const durationMs = Date.now() - startedAt;
    this.logger.log(
      `${request.method} ${request.path} ${response.statusCode} ${durationMs}ms requestId=${requestId}`,
    );
  }
}
