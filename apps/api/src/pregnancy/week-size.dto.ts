import { IsIn, IsNumber, IsOptional, IsString, Matches, Max, MaxLength, Min } from 'class-validator';
import { WEEK_SIZE_MEASUREMENTS, type WeekSizeMeasurement } from '@yonababy/shared';

/** Boy santimetre, ağırlık gramdır. Taslakta boş kalabilen alanlar incelemeye gönderirken zorunludur. */
export class SaveWeekSizeDto {
  @IsString()
  @MaxLength(120)
  comparisonName!: string;

  @IsOptional()
  @IsNumber({ maxDecimalPlaces: 2 })
  @Min(0.01)
  @Max(100)
  lengthValue?: number | null;

  @IsIn(WEEK_SIZE_MEASUREMENTS)
  lengthMeasurementType!: WeekSizeMeasurement;

  @IsOptional()
  @IsNumber({ maxDecimalPlaces: 2 })
  @Min(0.01)
  @Max(10000)
  weightValue?: number | null;

  @IsString()
  @MaxLength(200)
  sourceName!: string;

  @IsString()
  @MaxLength(500)
  sourceUrl!: string;

  @IsOptional()
  @Matches(/^\d{4}-\d{2}-\d{2}$/)
  accessedOn?: string | null;
}
