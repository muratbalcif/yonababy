import { IsBoolean, IsIn, IsString, Matches } from 'class-validator';

export class SavePregnancyDto {
  @IsIn(['lastPeriod', 'due'])
  kind!: 'lastPeriod' | 'due';

  @IsString()
  @Matches(/^\d{4}-\d{2}-\d{2}$/)
  date!: string;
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
}
