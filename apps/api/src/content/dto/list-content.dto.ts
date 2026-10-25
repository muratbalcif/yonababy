import { Type } from 'class-transformer';
import { IsIn, IsInt, IsOptional, IsString, Max, MaxLength, Min } from 'class-validator';
import { SPIRIT_TYPES, type SpiritType } from '@yonababy/shared';

export class ListContentQuery {
  @IsOptional()
  @IsIn(SPIRIT_TYPES)
  type?: SpiritType;

  @IsOptional()
  @IsString()
  theme?: string;

  @IsOptional()
  @Type(() => Number)
  @IsInt()
  @Min(0)
  @Max(1000)
  offset?: number;
}

export class RefreshJourneyQuery {
  @IsIn(['intention', 'prayer', 'reading', 'reflection'])
  role!: 'intention' | 'prayer' | 'reading' | 'reflection';

  @IsOptional()
  @IsString()
  @MaxLength(500)
  exclude?: string;
}
