import { IsBoolean, IsInt, IsISO8601, IsOptional, IsString, IsUUID, Max, MaxLength, Min, ValidateIf } from 'class-validator';

export class SavePrenatalDto {
  @IsOptional()
  @IsUUID()
  definitionId?: string;

  @IsOptional()
  @IsString()
  @MaxLength(120)
  customTitle?: string;

  @IsOptional()
  @IsString()
  @MaxLength(40)
  status?: string;

  @IsOptional()
  @ValidateIf((_, value) => value != null)
  @IsISO8601()
  appointmentAt?: string | null;

  @IsOptional()
  @ValidateIf((_, value) => value != null)
  @IsISO8601()
  completedAt?: string | null;

  @IsOptional()
  @IsString()
  @MaxLength(120)
  doctorName?: string | null;

  @IsOptional()
  @IsString()
  @MaxLength(120)
  hospitalName?: string | null;

  @IsOptional()
  @IsString()
  @MaxLength(500)
  notes?: string | null;

  @IsOptional()
  @IsBoolean()
  reminderEnabled?: boolean;

  @IsOptional()
  @ValidateIf((_, value) => value != null)
  @IsISO8601()
  reminderAt?: string | null;
}

export class SavePrenatalDefinitionDto {
  @IsString()
  @MaxLength(64)
  code!: string;

  @IsString()
  @MaxLength(160)
  titleTr!: string;

  @IsString()
  @MaxLength(160)
  titleEn!: string;

  @IsOptional()
  @IsString()
  @MaxLength(800)
  descriptionTr?: string;

  @IsOptional()
  @IsString()
  @MaxLength(800)
  descriptionEn?: string;

  @IsOptional()
  @IsInt()
  @Min(0)
  @Max(400)
  startDay?: number;

  @IsOptional()
  @IsInt()
  @Min(0)
  @Max(400)
  endDay?: number;

  @IsString()
  @MaxLength(40)
  category!: string;

  @IsString()
  @MaxLength(40)
  testKind!: string;

  @IsString()
  @MaxLength(40)
  recommendationType!: string;

  @IsOptional()
  @IsString()
  @MaxLength(40)
  screeningGroup?: string | null;

  @IsString()
  @MaxLength(200)
  sourceName!: string;

  @IsString()
  @MaxLength(300)
  sourceUrl!: string;

  @IsString()
  @MaxLength(40)
  guidelineVersion!: string;

  @IsInt()
  @Min(0)
  @Max(1000)
  sortOrder!: number;

  @IsOptional()
  @IsBoolean()
  isActive?: boolean;
}
