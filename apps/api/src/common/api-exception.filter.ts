import {
  type ArgumentsHost,
  Catch,
  type ExceptionFilter,
  HttpException,
  Logger,
} from '@nestjs/common';
import type { Request, Response } from 'express';
import type { ApiErrorBody } from '@yonababy/shared';

@Catch()
export class ApiExceptionFilter implements ExceptionFilter {
  private readonly logger = new Logger(ApiExceptionFilter.name);

  catch(exception: unknown, host: ArgumentsHost): void {
    const http = host.switchToHttp();
    const request = http.getRequest<Request>();
    const response = http.getResponse<Response>();
    const requestId = String(request.headers['x-request-id'] ?? 'unknown');

    if (exception instanceof HttpException) {
      const status = exception.getStatus();
      const body: ApiErrorBody = {
        code: errorCode(exception, status),
        message: readableMessage(exception),
        requestId,
      };
      response.status(status).json(body);
      return;
    }

    this.logger.error(
      `requestId=${requestId}`,
      exception instanceof Error ? exception.stack : undefined,
    );
    const body: ApiErrorBody = {
      code: 'internal_error',
      message: 'Beklenmeyen bir hata oluştu.',
      requestId,
    };
    response.status(500).json(body);
  }
}

function errorCode(exception: HttpException, status: number): string {
  const payload = exception.getResponse();
  if (isRecord(payload) && typeof payload.code === 'string') {
    return payload.code;
  }
  if (status === 400) {
    return 'validation_error';
  }
  if (status === 429) {
    return 'rate_limited';
  }
  return 'http_error';
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null;
}

function readableMessage(exception: HttpException): string {
  const payload = exception.getResponse();
  if (typeof payload === 'string') {
    return payload;
  }
  if (typeof payload === 'object' && payload && 'message' in payload) {
    const message = (payload as { message: unknown }).message;
    if (Array.isArray(message)) {
      return message.map(String).join(', ');
    }
    if (typeof message === 'string') {
      return message;
    }
  }
  return exception.message;
}
