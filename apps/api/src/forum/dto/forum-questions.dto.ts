import { Transform, Type } from 'class-transformer';
import { IsBoolean, IsInt, IsOptional, IsString, IsUUID, Max, MaxLength, Min } from 'class-validator';

export class ForumQuestionListDto {
  @IsOptional()
  @IsUUID()
  categoryId?: string;

  @IsOptional()
  @IsString()
  @MaxLength(80)
  q?: string;
}

export class ForumQuestionDayRangeDto {
  @IsString()
  @MaxLength(10)
  from!: string;

  @IsString()
  @MaxLength(10)
  to!: string;
}

export class SaveForumQuestionDto {
  @IsUUID()
  categoryId!: string;

  @IsString()
  @MaxLength(120)
  question!: string;

  @IsOptional()
  @IsString()
  @MaxLength(400)
  description?: string;

  @Type(() => Number)
  @IsInt()
  @Min(0)
  @Max(10000)
  sortOrder!: number;

  @Transform(({ value }) => (value == null ? value : value === true || value === 'true'))
  @IsBoolean()
  isActive!: boolean;

  @Transform(({ value }) => (value == null ? value : value === true || value === 'true'))
  @IsBoolean()
  isFeatured!: boolean;
}

export class PatchForumQuestionDto {
  @IsOptional()
  @IsUUID()
  categoryId?: string;

  @IsOptional()
  @IsString()
  @MaxLength(120)
  question?: string;

  @IsOptional()
  @IsString()
  @MaxLength(400)
  description?: string;

  @IsOptional()
  @Type(() => Number)
  @IsInt()
  @Min(0)
  @Max(10000)
  sortOrder?: number;

  @IsOptional()
  @Transform(({ value }) => (value == null ? value : value === true || value === 'true'))
  @IsBoolean()
  isActive?: boolean;

  @IsOptional()
  @Transform(({ value }) => (value == null ? value : value === true || value === 'true'))
  @IsBoolean()
  isFeatured?: boolean;
}

export class AssignForumQuestionDto {
  @IsString()
  @MaxLength(10)
  date!: string;

  @IsUUID()
  templateId!: string;
}
