import { IsBoolean, IsIn, IsOptional, IsString, Matches } from 'class-validator';

export class SavePregnancyDto {
  @IsIn(['lastPeriod', 'due'])
  kind!: 'lastPeriod' | 'due';

  @IsString()
  @Matches(/^\d{4}-\d{2}-\d{2}$/)
  date!: string;
}

export class SaveBabyNameDto {
  @IsOptional()
  @IsString()
  babyName?: string | null;
}

export class RecordBirthDto {
  @IsString()
  @Matches(/^\d{4}-\d{2}-\d{2}$/)
  birthDate!: string;

  @IsOptional()
  @IsString()
  babyName?: string | null;
}

export class SavePreferencesDto {
  @IsBoolean()
  growth!: boolean;

  @IsBoolean()
  spirit!: boolean;

  @IsBoolean()
  care!: boolean;

  @IsBoolean()
  journal!: boolean;

  @IsOptional()
  @IsString()
  @Matches(/^[a-z0-9-]{2,40}$/)
  spiritTheme?: string | null;
}
