import { Transform, Type } from 'class-transformer';
import { IsBoolean, IsIn, IsInt, IsOptional, IsString, IsUUID, Max, MaxLength, Min } from 'class-validator';
import {
  FORUM_BODY_MAX,
  FORUM_NOTE_MAX,
  FORUM_PAGE_MAX,
  FORUM_REPORT_REASONS,
  FORUM_TARGET_TYPES,
  FORUM_TITLE_MAX,
} from '@yonababy/shared';

export class ForumPageDto {
  @IsOptional()
  @Type(() => Number)
  @IsInt()
  @Min(1)
  page?: number;

  @IsOptional()
  @Type(() => Number)
  @IsInt()
  @Min(1)
  @Max(FORUM_PAGE_MAX)
  limit?: number;

  @IsOptional()
  @IsUUID()
  categoryId?: string;

  @IsOptional()
  @IsString()
  @MaxLength(80)
  q?: string;

  @IsOptional()
  @IsIn(['latest', 'popular'])
  sort?: 'latest' | 'popular';

  @IsOptional()
  @IsUUID()
  parentReplyId?: string;

  @IsOptional()
  @IsUUID()
  replyId?: string;

  @IsOptional()
  @Transform(({ value }) => asFlag(value))
  @IsBoolean()
  roots?: boolean;
}

export class SaveForumTopicDto {
  @IsUUID()
  categoryId!: string;

  @IsString()
  @MaxLength(FORUM_TITLE_MAX)
  title!: string;

  @IsString()
  @MaxLength(FORUM_BODY_MAX)
  body!: string;
}

export class PatchForumTopicDto {
  @IsOptional()
  @IsString()
  @MaxLength(FORUM_TITLE_MAX)
  title?: string;

  @IsOptional()
  @IsString()
  @MaxLength(FORUM_BODY_MAX)
  body?: string;
}

export class SaveForumReplyDto {
  @IsString()
  @MaxLength(FORUM_BODY_MAX)
  body!: string;

  @IsOptional()
  @IsUUID()
  parentReplyId?: string;
}

export class ForumTargetDto {
  @IsIn(FORUM_TARGET_TYPES)
  targetType!: 'topic' | 'reply';

  @IsUUID()
  targetId!: string;
}

export class SaveForumReportDto extends ForumTargetDto {
  @IsIn(FORUM_REPORT_REASONS)
  reason!: string;

  @IsOptional()
  @IsString()
  @MaxLength(FORUM_NOTE_MAX)
  note?: string;
}

export class SaveForumNicknameDto {
  @IsString()
  @MaxLength(24)
  nickname!: string;
}

function asFlag(value: unknown): boolean {
  return value === true || value === 'true' || value === '1';
}

export class AdminCatalogQueryDto {
  @IsOptional()
  @Type(() => Number)
  @IsInt()
  @Min(1)
  page?: number;

  @IsOptional()
  @Type(() => Number)
  @IsInt()
  @Min(1)
  @Max(FORUM_PAGE_MAX)
  limit?: number;

  @IsOptional()
  @IsUUID()
  categoryId?: string;

  @IsOptional()
  @IsString()
  @MaxLength(80)
  q?: string;

  @IsOptional()
  @IsIn(['visible', 'hidden'])
  status?: 'visible' | 'hidden';

  @IsOptional()
  @IsIn(['today', 'week', 'month'])
  created?: 'today' | 'week' | 'month';

  @IsOptional()
  @Transform(({ value }) => asFlag(value))
  @IsBoolean()
  reported?: boolean;
}

export class AdminTopicQueryDto {
  @IsOptional()
  @Type(() => Number)
  @IsInt()
  @Min(1)
  page?: number;

  @IsOptional()
  @Type(() => Number)
  @IsInt()
  @Min(1)
  @Max(FORUM_PAGE_MAX)
  limit?: number;

  @IsOptional()
  @Transform(({ value }) => asFlag(value))
  @IsBoolean()
  includeHidden?: boolean;
}

export class ModerationReasonDto {
  @IsOptional()
  @IsString()
  @MaxLength(280)
  reason?: string;
}

export class SaveForumCategoryDto {
  @IsOptional()
  @IsString()
  @MaxLength(80)
  name?: string;

  @IsOptional()
  @IsString()
  @MaxLength(280)
  description?: string;

  @IsOptional()
  @Type(() => Number)
  @IsInt()
  @Min(0)
  sortOrder?: number;

  @IsOptional()
  @IsBoolean()
  active?: boolean;
}
