import { Type } from 'class-transformer';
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
