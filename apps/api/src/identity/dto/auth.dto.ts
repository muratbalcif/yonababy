import { Transform } from 'class-transformer';
import {
  IsEmail,
  IsIn,
  IsOptional,
  IsString,
  MaxLength,
  MinLength,
  ValidateIf,
} from 'class-validator';

function normalizeEmailInput(value: unknown): unknown {
  return typeof value === 'string' ? value.trim().toLowerCase() : value;
}

export class RegisterDto {
  @Transform(({ value }) => normalizeEmailInput(value))
  @IsEmail()
  @MaxLength(254)
  email!: string;

  @IsString()
  @MinLength(12)
  @MaxLength(128)
  password!: string;

  @IsOptional()
  @IsString()
  @MaxLength(80)
  displayName?: string | null;
}

export class LoginDto {
  @Transform(({ value }) => normalizeEmailInput(value))
  @IsEmail()
  @MaxLength(254)
  email!: string;

  @IsString()
  @MinLength(1)
  @MaxLength(128)
  password!: string;
}

export class GoogleTokenDto {
  @IsString()
  @MinLength(20)
  @MaxLength(4096)
  idToken!: string;
}

export class FirebaseAuthDto {
  @IsString()
  @MinLength(20)
  @MaxLength(8192)
  idToken!: string;

  @IsOptional()
  @IsString()
  @MaxLength(80)
  displayName?: string | null;
}

export class RefreshTokenDto {
  @IsString()
  @MinLength(20)
  @MaxLength(512)
  refreshToken!: string;
}

export class UpgradeGuestDto {
  @IsIn(['password', 'google', 'firebase'])
  method!: 'password' | 'google' | 'firebase';

  @ValidateIf((dto: UpgradeGuestDto) => dto.method === 'password')
  @Transform(({ value }) => normalizeEmailInput(value))
  @IsEmail()
  @MaxLength(254)
  email?: string;

  @ValidateIf((dto: UpgradeGuestDto) => dto.method === 'password')
  @IsString()
  @MinLength(12)
  @MaxLength(128)
  password?: string;

  @ValidateIf((dto: UpgradeGuestDto) => dto.method === 'google' || dto.method === 'firebase')
  @IsString()
  @MinLength(20)
  @MaxLength(8192)
  idToken?: string;

  @IsOptional()
  @IsString()
  @MaxLength(80)
  displayName?: string | null;
}

export class LinkAccountDto {
  @IsIn(['google'])
  method!: 'google';

  @IsString()
  @MinLength(20)
  @MaxLength(4096)
  idToken!: string;
}

export class PasswordResetRequestDto {
  @Transform(({ value }) => normalizeEmailInput(value))
  @IsEmail()
  @MaxLength(254)
  email!: string;
}

export class ChangePasswordDto {
  @IsString()
  @MinLength(1)
  @MaxLength(128)
  currentPassword!: string;

  @IsString()
  @MinLength(12)
  @MaxLength(128)
  password!: string;
}

export class PasswordResetConfirmDto {
  @IsString()
  @MinLength(20)
  @MaxLength(512)
  token!: string;

  @IsString()
  @MinLength(12)
  @MaxLength(128)
  password!: string;
}

export class UpdateProfileDto {
  @IsOptional()
  @IsString()
  @MaxLength(80)
  displayName?: string | null;

  @IsOptional()
  @IsString()
  @MaxLength(500)
  avatarUrl?: string | null;
}
