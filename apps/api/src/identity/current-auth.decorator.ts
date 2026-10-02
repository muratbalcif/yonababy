import { createParamDecorator, type ExecutionContext } from '@nestjs/common';
import { identityErrors } from './identity.errors.js';
import type { AccessPrincipal } from './token.service.js';

type AuthenticatedRequest = { user?: AccessPrincipal };

export const CurrentAuth = createParamDecorator(
  (_data: unknown, context: ExecutionContext): AccessPrincipal => {
    const request = context.switchToHttp().getRequest<AuthenticatedRequest>();
    if (!request.user) {
      throw identityErrors.invalidAccessToken();
    }
    return request.user;
  },
);
