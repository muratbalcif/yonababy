import { Transform, Type } from 'class-transformer';
import { IsBoolean, IsInt, IsOptional, IsString, IsUUID, Max, MaxLength, Min, ValidateIf } from 'class-validator';

function optionalFlag(value: unknown): boolean | undefined {
  if (value === true || value === 'true') {
    return true;
  }
  if (value === false || value === 'false') {
    return false;
  }
  return undefined;
}

export class HadithListQueryDto {
  @IsOptional()
  @Type(() => Number)
  @IsInt()
  @Min(1)
  page?: number;

  @IsOptional()
  @Type(() => Number)
  @IsInt()
  @Min(1)
  @Max(50)
  limit?: number;

  @IsOptional()
  @IsString()
  @MaxLength(80)
  q?: string;

  @IsOptional()
  @IsString()
  @MaxLength(80)
  collection?: string;

  @IsOptional()
  @IsUUID()
  themeId?: string;

  @IsOptional()
  @IsString()
  @MaxLength(40)
  grade?: string;

  @IsOptional()
  @Transform(({ value }) => optionalFlag(value))
  @IsBoolean()
  verified?: boolean;

  @IsOptional()
  @Transform(({ value }) => optionalFlag(value))
  @IsBoolean()
  published?: boolean;

  @IsOptional()
  @IsString()
  @MaxLength(40)
  translationStatus?: string;
}

export class SaveHadithEditorialDto {
  @IsOptional()
  @ValidateIf((_, value) => value !== null)
  @IsUUID()
  themeId?: string | null;

  @IsOptional()
  @ValidateIf((_, value) => value !== null)
  @Type(() => Number)
  @IsInt()
  @Min(0)
  @Max(42)
  weekStart?: number | null;

  @IsOptional()
  @ValidateIf((_, value) => value !== null)
  @Type(() => Number)
  @IsInt()
  @Min(0)
  @Max(42)
  weekEnd?: number | null;

  @IsOptional()
  @Type(() => Number)
  @IsInt()
  @Min(0)
  @Max(100)
  priority?: number;

  @IsOptional()
  @IsString()
  @MaxLength(8000)
  turkishText?: string;

  @IsOptional()
  @ValidateIf((_, value) => value !== null)
  @IsString()
  @MaxLength(160)
  turkishTranslator?: string | null;

  @IsOptional()
  @ValidateIf((_, value) => value !== null)
  @IsString()
  @MaxLength(160)
  translationSource?: string | null;

  @IsOptional()
  @ValidateIf((_, value) => value !== null)
  @IsString()
  @MaxLength(500)
  translationNote?: string | null;
}

export class VerifyHadithDto {
  @IsOptional()
  @IsString()
  @MaxLength(500)
  note?: string;
}

export class PublishHadithDto {
  @IsBoolean()
  published!: boolean;
}

export class TranslationSyncDto {
  @IsOptional()
  @Type(() => Number)
  @IsInt()
  batchSize?: number;

  @IsOptional()
  @Type(() => Number)
  @IsInt()
  concurrency?: number;

  @IsOptional()
  @Type(() => Number)
  @IsInt()
  @Min(1)
  @Max(1000)
  limit?: number;

  @IsOptional()
  @Transform(({ value }) => optionalFlag(value))
  @IsBoolean()
  force?: boolean;

  @IsOptional()
  @Transform(({ value }) => optionalFlag(value))
  @IsBoolean()
  confirm?: boolean;
}
