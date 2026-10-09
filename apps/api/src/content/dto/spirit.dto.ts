import { Type } from 'class-transformer';
import { IsArray, IsBoolean, IsIn, IsInt, IsOptional, IsString, IsUUID, Max, Min, ValidateNested } from 'class-validator';
import { SPIRIT_PURPOSES, SPIRIT_TYPES, type SpiritPurpose, type SpiritType } from '@yonababy/shared';
import { DailySourceDto } from './daily.dto.js';

export class SaveSpiritDto {
  @IsIn(SPIRIT_TYPES)
  type!: SpiritType;

  @IsString()
  title!: string;

  @IsString()
  body!: string;

  @IsOptional()
  @IsString()
  summary?: string;

  @IsOptional()
  @IsString()
  arabicText?: string;

  @IsOptional()
  @IsString()
  transliteration?: string;

  @IsOptional()
  @IsString()
  mealSource?: string;

  @IsOptional()
  @IsString()
  surahName?: string;

  @IsOptional()
  @IsInt()
  @Min(1)
  @Max(114)
  surahNumber?: number;

  @IsOptional()
  @IsInt()
  @Min(1)
  ayahNumber?: number;

  @IsOptional()
  @IsUUID()
  themeId?: string;

  @IsOptional()
  @IsUUID()
  quranVerseId?: string;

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
  @IsIn(SPIRIT_PURPOSES)
  purpose?: SpiritPurpose;

  @IsOptional()
  @IsString()
  publishDate?: string | null;

  @IsOptional()
  @IsInt()
  @Min(0)
  @Max(100)
  priority?: number;

  @IsOptional()
  @IsArray()
  @ValidateNested({ each: true })
  @Type(() => DailySourceDto)
  sources?: DailySourceDto[];
}

export class SpiritTransitionDto {
  @IsIn(['submit', 'review', 'revise', 'approve', 'publish', 'archive'])
  action!: string;

  @IsOptional()
  @IsString()
  note?: string;
}

export class SaveSpiritThemeDto {
  @IsString()
  slug!: string;

  @IsString()
  label!: string;

  @IsIn(['ayet', 'dua', 'editorial', 'any'])
  kind!: string;

  @IsOptional()
  @IsBoolean()
  active?: boolean;
}
