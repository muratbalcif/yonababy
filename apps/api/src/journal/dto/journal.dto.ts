import { Type } from 'class-transformer';
import { IsIn, IsInt, IsOptional, IsString, Matches, Max, MaxLength, Min } from 'class-validator';
import { JOURNAL_BODY_MAX, JOURNAL_ENTRY_TYPES, JOURNAL_MOODS, JOURNAL_PAGE_MAX, JOURNAL_TITLE_MAX } from '@yonababy/shared';

const day = /^\d{4}-\d{2}-\d{2}$/;

export class ListJournalQueryDto {
  @IsOptional()
  @Matches(day, { message: 'Başlangıç tarihi geçerli bir gün olmalıdır.' })
  from?: string;

  @IsOptional()
  @Matches(day, { message: 'Bitiş tarihi geçerli bir gün olmalıdır.' })
  to?: string;

  @IsOptional()
  @IsIn(JOURNAL_ENTRY_TYPES, { message: 'Anı türü geçerli değil.' })
  type?: string;

  @IsOptional()
  @Type(() => Number)
  @IsInt()
  @Min(0)
  @Max(41)
  week?: number;

  @IsOptional()
  @Type(() => Number)
  @IsInt()
  @Min(1)
  page?: number;

  @IsOptional()
  @Type(() => Number)
  @IsInt()
  @Min(1)
  @Max(JOURNAL_PAGE_MAX)
  limit?: number;
}

export class SaveJournalDto {
  @IsOptional()
  @IsString()
  @MaxLength(JOURNAL_TITLE_MAX, { message: 'Başlık en fazla 120 karakter olabilir.' })
  title?: string;

  @IsOptional()
  @IsString()
  @MaxLength(JOURNAL_BODY_MAX, { message: 'Not en fazla 4000 karakter olabilir.' })
  body?: string;

  @IsOptional()
  @Matches(day, { message: 'Anı tarihi geçerli bir gün olmalıdır.' })
  entryDate?: string;

  @IsOptional()
  @IsIn(JOURNAL_MOODS, { message: 'Duygu etiketi geçerli değil.' })
  mood?: string;

  @IsOptional()
  @IsIn(JOURNAL_ENTRY_TYPES, { message: 'Anı türü geçerli değil.' })
  entryType?: string;
}
