import { IsOptional, IsString, Matches, MaxLength } from 'class-validator';

export class BabyNameQueryDto {
  @IsOptional()
  @IsString()
  @Matches(/^[1-9]\d{0,2}$/)
  limit?: string;

  @IsOptional()
  @IsString()
  @MaxLength(80)
  cursor?: string;

  @IsOptional()
  @IsString()
  @Matches(/^(female|male|unisex|unknown)$/)
  gender?: 'female' | 'male' | 'unisex' | 'unknown';

  @IsOptional()
  @IsString()
  @MaxLength(200)
  traits?: string;

  @IsOptional()
  @IsString()
  @MaxLength(40)
  search?: string;

  @IsOptional()
  @IsString()
  @Matches(/^[a-zA-Z0-9]{8,64}$/)
  seed?: string;

  @IsOptional()
  @IsString()
  @Matches(/^true$/)
  favorites?: 'true';
}
