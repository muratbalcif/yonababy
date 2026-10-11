import { IsBoolean, IsInt, IsOptional, IsString, IsUUID, Max, MaxLength, Min } from 'class-validator';

export class AddHospitalBagItemDto {
  @IsOptional()
  @IsUUID()
  templateItemId?: string;

  @IsOptional()
  @IsUUID()
  categoryId?: string;

  @IsOptional()
  @IsString()
  @MaxLength(80)
  customName?: string;

  @IsOptional()
  @IsString()
  @MaxLength(40)
  status?: string;

  @IsOptional()
  @IsInt()
  @Min(0)
  @Max(99)
  quantity?: number;

  @IsOptional()
  @IsString()
  @MaxLength(500)
  note?: string;

  @IsOptional()
  @IsBoolean()
  removed?: boolean;
}

export class PatchHospitalBagItemDto {
  @IsOptional()
  @IsString()
  @MaxLength(40)
  status?: string;

  @IsOptional()
  @IsInt()
  @Min(0)
  @Max(99)
  quantity?: number;

  @IsOptional()
  @IsString()
  @MaxLength(500)
  note?: string;

  @IsOptional()
  @IsString()
  @MaxLength(80)
  customName?: string;
}

export class SaveHospitalBagCategoryDto {
  @IsString()
  @MaxLength(32)
  code!: string;

  @IsString()
  @MaxLength(80)
  nameTr!: string;

  @IsString()
  @MaxLength(80)
  nameEn!: string;

  @IsOptional()
  @IsString()
  @MaxLength(400)
  descriptionTr?: string;

  @IsOptional()
  @IsString()
  @MaxLength(400)
  descriptionEn?: string;

  @IsOptional()
  @IsString()
  @MaxLength(40)
  icon?: string;

  @IsInt()
  @Min(0)
  @Max(1000)
  sortOrder!: number;

  @IsOptional()
  @IsBoolean()
  isActive?: boolean;
}

export class SaveHospitalBagTemplateDto {
  @IsUUID()
  categoryId!: string;

  @IsString()
  @MaxLength(64)
  code!: string;

  @IsString()
  @MaxLength(120)
  nameTr!: string;

  @IsString()
  @MaxLength(120)
  nameEn!: string;

  @IsOptional()
  @IsString()
  @MaxLength(500)
  descriptionTr?: string;

  @IsOptional()
  @IsString()
  @MaxLength(500)
  descriptionEn?: string;

  @IsInt()
  @Min(0)
  @Max(99)
  quantity!: number;

  @IsOptional()
  @IsString()
  @MaxLength(32)
  unit?: string;

  @IsString()
  @MaxLength(20)
  priority!: string;

  @IsInt()
  @Min(0)
  @Max(1000)
  sortOrder!: number;

  @IsOptional()
  @IsBoolean()
  isActive?: boolean;
}
