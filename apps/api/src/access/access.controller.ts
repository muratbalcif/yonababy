import { Body, Controller, Delete, Get, HttpCode, Param, ParseUUIDPipe, Post, Put, UseGuards } from '@nestjs/common';
import { IsArray, IsIn, IsString, MaxLength, MinLength } from 'class-validator';
import { ACCESS_PERMISSIONS } from '@yonababy/shared';
import { AccessTokenGuard } from '../identity/access-token.guard.js';
import { CurrentAuth } from '../identity/current-auth.decorator.js';
import type { AccessPrincipal } from '../identity/token.service.js';
import { AccessService } from './access.service.js';

class ReasonBody {
  @IsString()
  @MinLength(3)
  @MaxLength(280)
  reason!: string;
}

class AssignRoleBody extends ReasonBody {
  @IsString()
  @MaxLength(64)
  roleKey!: string;
}

class PermissionsBody extends ReasonBody {
  @IsArray()
  @IsIn(ACCESS_PERMISSIONS, { each: true })
  permissions!: string[];
}

@Controller('admin/access')
@UseGuards(AccessTokenGuard)
export class AccessController {
  constructor(private readonly access: AccessService) {}

  @Get('session')
  session(@CurrentAuth() principal: AccessPrincipal) {
    return this.access.session(principal.userId);
  }

  @Get('roles')
  roles(@CurrentAuth() principal: AccessPrincipal) {
    return this.access.roles(principal.userId);
  }

  @Get('users/:userId/roles')
  userRoles(@CurrentAuth() principal: AccessPrincipal, @Param('userId', ParseUUIDPipe) userId: string) {
    return this.access.userRoles(principal.userId, userId);
  }

  @Post('users/:userId/roles')
  @HttpCode(201)
  assign(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('userId', ParseUUIDPipe) userId: string,
    @Body() body: AssignRoleBody,
  ) {
    return this.access.assign(principal.userId, userId, body.roleKey, body.reason);
  }

  @Delete('users/:userId/roles/:roleKey')
  @HttpCode(200)
  revoke(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('userId', ParseUUIDPipe) userId: string,
    @Param('roleKey') roleKey: string,
    @Body() body: ReasonBody,
  ) {
    return this.access.revoke(principal.userId, userId, roleKey, body.reason);
  }

  @Put('roles/:roleKey/permissions')
  setPermissions(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('roleKey') roleKey: string,
    @Body() body: PermissionsBody,
  ) {
    return this.access.setPermissions(principal.userId, roleKey, body.permissions, body.reason);
  }

  @Get('history')
  history(@CurrentAuth() principal: AccessPrincipal) {
    return this.access.history(principal.userId);
  }
}

@Controller('admin/account-deletions')
@UseGuards(AccessTokenGuard)
export class AccountRetirementController {
  constructor(private readonly access: AccessService) {}

  @Post(':userId/complete')
  @HttpCode(200)
  complete(
    @CurrentAuth() principal: AccessPrincipal,
    @Param('userId', ParseUUIDPipe) userId: string,
    @Body() body: ReasonBody,
  ) {
    return this.access.completeDeletion(principal.userId, userId, body.reason);
  }
}
