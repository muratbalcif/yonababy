import { Type } from 'class-transformer';
import {
  IsArray,
  IsIn,
  IsOptional,
  IsString,
  Matches,
  MaxLength,
  ValidateNested,
} from 'class-validator';
import { SOURCE_TYPES } from '@yonababy/shared';

export class SourceDto {
  @IsOptional()
  @IsString()
  id?: string;

  @IsString()
  @MaxLength(200)
  title!: string;

  @IsString()
  @MaxLength(200)
  organization!: string;

  @IsString()
  @MaxLength(500)
  url!: string;

  @IsOptional()
  @IsString()
  @Matches(/^\d{4}-\d{2}-\d{2}$/)
  publishedOn?: string;

  @IsString()
  @Matches(/^\d{4}-\d{2}-\d{2}$/)
  accessedOn!: string;

  @IsIn(SOURCE_TYPES)
  sourceType!: (typeof SOURCE_TYPES)[number];

  @IsString()
  @MaxLength(1000)
  note!: string;
}

export class SaveWeekDraftDto {
  @IsString()
  @MaxLength(200)
  title!: string;

  @IsString()
  @MaxLength(500)
  summary!: string;

  @IsString()
  @MaxLength(8000)
  babyDevelopment!: string;

  @IsString()
  @MaxLength(8000)
  motherChanges!: string;

  @IsString()
  @MaxLength(4000)
  notes!: string;

  @IsArray()
  @ValidateNested({ each: true })
  @Type(() => SourceDto)
  sources!: SourceDto[];
}

export class NoteDto {
  @IsString()
  @MaxLength(2000)
  note!: string;
}
