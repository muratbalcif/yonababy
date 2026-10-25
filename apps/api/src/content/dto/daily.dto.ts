import { Type } from 'class-transformer';
import { IsArray, IsBoolean, IsIn, IsInt, IsObject, IsOptional, IsString, Matches, Max, Min, ValidateNested } from 'class-validator';
import { DAILY_CATEGORIES, type DailyCategory } from '@yonababy/shared';

export class DailySourceDto {
  @IsString()
  title!: string;

  @IsOptional()
  @IsString()
  url?: string;

  @IsOptional()
  @IsString()
  organization?: string;

  @IsString()
  reference!: string;

  @IsIn(['peer_reviewed', 'health_organization', 'academic', 'guideline', 'other'])
  sourceType!: string;
}

export class SaveDailyDto {
  @IsIn(DAILY_CATEGORIES)
  category!: DailyCategory;

  @IsOptional()
  @IsString()
  linkedContentId?: string;

  @IsOptional()
  @IsString()
  title?: string;

  @IsOptional()
  @IsString()
  body?: string;

  @IsOptional()
  @IsString()
  summary?: string;

  @Matches(/^\d{4}-\d{2}-\d{2}$/)
  publishDate!: string;

  @IsOptional()
  @IsInt()
  @Min(0)
  @Max(41)
  weekStart?: number;

  @IsOptional()
  @IsInt()
  @Min(0)
  @Max(41)
  weekEnd?: number;

  @IsOptional()
  @IsInt()
  @Min(0)
  @Max(6)
  dayStart?: number;

  @IsOptional()
  @IsInt()
  @Min(0)
  @Max(6)
  dayEnd?: number;

  @IsInt()
  @Min(0)
  @Max(100)
  priority!: number;

  @IsOptional()
  @IsString()
  imageKey?: string;

  @IsOptional()
  @IsArray()
  @ValidateNested({ each: true })
  @Type(() => DailySourceDto)
  sources?: DailySourceDto[];
}

export class DailyCategoriesDto {
  @IsObject()
  categories!: Record<string, boolean>;
}

export class DailyNotificationDto {
  @IsBoolean()
  enabled!: boolean;

  @IsOptional()
  @IsString()
  time?: string | null;
}
