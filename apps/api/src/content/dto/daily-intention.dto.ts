import { Type } from 'class-transformer';
import { IsInt, IsOptional, IsString, Max, Min } from 'class-validator';

export class SaveDailyIntentionDto {
  @IsString()
  title!: string;

  @IsString()
  text!: string;

  @IsOptional()
  @IsString()
  publishDate?: string | null;

  @IsOptional()
  @Type(() => Number)
  @IsInt()
  @Min(0)
  @Max(100)
  priority?: number;

  @IsOptional()
  @IsString()
  source?: string | null;
}
