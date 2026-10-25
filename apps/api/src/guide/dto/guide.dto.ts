import { IsArray, IsBoolean, IsInt, IsOptional, IsString, IsUUID, Max, MaxLength, Min, ValidateNested } from 'class-validator';
import { Type } from 'class-transformer';

export class SaveGuideSourceDto {
  @IsString()
  @MaxLength(200)
  sourceTitle!: string;

  @IsString()
  @MaxLength(200)
  publisher!: string;

  @IsString()
  @MaxLength(400)
  sourceUrl!: string;

  @IsInt()
  @Min(1900)
  @Max(2100)
  publicationYear!: number;

  @IsString()
  @MaxLength(40)
  publicationNumber!: string;

  @IsInt()
  @Min(1)
  @Max(2000)
  sourcePageStart!: number;

  @IsInt()
  @Min(1)
  @Max(2000)
  sourcePageEnd!: number;

  @IsString()
  @MaxLength(10)
  verifiedAt!: string;
}

export class SaveGuideCategoryDto {
  @IsString()
  @MaxLength(80)
  slug!: string;

  @IsString()
  @MaxLength(120)
  titleTr!: string;

  @IsString()
  @MaxLength(120)
  titleEn!: string;

  @IsOptional()
  @IsString()
  @MaxLength(400)
  description?: string;

  @IsInt()
  @Min(0)
  @Max(999)
  sortOrder!: number;

  @IsOptional()
  @IsBoolean()
  isActive?: boolean;
}

export class SaveGuideArticleDto {
  @IsUUID()
  categoryId!: string;

  @IsString()
  @MaxLength(80)
  slug!: string;

  @IsString()
  @MaxLength(180)
  titleTr!: string;

  @IsString()
  @MaxLength(600)
  summaryTr!: string;

  @IsString()
  @MaxLength(20000)
  bodyTr!: string;

  @IsOptional()
  @IsString()
  @MaxLength(400)
  coverImageKey?: string;

  @IsOptional()
  @IsInt()
  @Min(0)
  @Max(293)
  minPregnancyDay?: number;

  @IsOptional()
  @IsInt()
  @Min(0)
  @Max(293)
  maxPregnancyDay?: number;

  @IsInt()
  @Min(0)
  @Max(999)
  sortOrder!: number;

  @IsArray()
  @ValidateNested({ each: true })
  @Type(() => SaveGuideSourceDto)
  sources!: SaveGuideSourceDto[];
}

export class GuideTransitionDto {
  @IsString()
  @MaxLength(40)
  action!: string;
}
