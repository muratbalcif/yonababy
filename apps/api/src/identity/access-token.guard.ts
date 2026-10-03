import {
  CanActivate,
  type ExecutionContext,
  Inject,
  Injectable,
} from '@nestjs/common';
import type { Request } from 'express';
import { identityErrors } from './identity.errors.js';
import { IDENTITY_STORE, type IdentityStore } from './identity.store.js';
import { type AccessPrincipal, TokenService } from './token.service.js';

type AuthenticatedRequest = Request & { user?: AccessPrincipal };

@Injectable()
export class AccessTokenGuard implements CanActivate {
  constructor(
    private readonly tokens: TokenService,
    @Inject(IDENTITY_STORE) private readonly store: IdentityStore,
  ) {}

  async canActivate(context: ExecutionContext): Promise<boolean> {
    const request = context.switchToHttp().getRequest<AuthenticatedRequest>();
    const header = request.header('authorization') ?? '';
    const [scheme, token] = header.split(' ');
    if (scheme !== 'Bearer' || !token) {
      throw identityErrors.invalidAccessToken();
    }
    request.user = await this.tokens.readAccess(this.store, token);
    return true;
  }
}

@Injectable()
export class OptionalAccessTokenGuard extends AccessTokenGuard {
  override async canActivate(context: ExecutionContext): Promise<boolean> {
    const request = context.switchToHttp().getRequest<AuthenticatedRequest>();
    const header = request.header('authorization') ?? '';
    if (!header.trim()) {
      return true;
    }
    return super.canActivate(context);
  }
}
