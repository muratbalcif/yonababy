import { Transform, Type } from 'class-transformer';
import { IsArray, IsBoolean, IsIn, IsInt, IsOptional, IsString, Matches, Max, MaxLength, Min } from 'class-validator';
import { REMINDER_DESCRIPTION_MAX, REMINDER_RECURRENCE, REMINDER_TITLE_MAX, REMINDER_TYPES } from '@yonababy/shared';

const day = /^\d{4}-\d{2}-\d{2}$/;
const local = /^\d{4}-\d{2}-\d{2}T([01]\d|2[0-3]):[0-5]\d$/;

export class SaveReminderDto {
  @IsOptional()
  @IsString()
  @MaxLength(REMINDER_TITLE_MAX, { message: 'Başlık en fazla 80 karakter olabilir.' })
  title?: string;

  @IsOptional()
  @IsString()
  @MaxLength(REMINDER_DESCRIPTION_MAX, { message: 'Açıklama en fazla 280 karakter olabilir.' })
  description?: string;

  @IsOptional()
  @Transform(({ value }) => (typeof value === 'string' ? value.toLowerCase() : value))
  @IsIn(REMINDER_TYPES, { message: 'Hatırlatma türü geçerli değil.' })
  type?: string;

  @IsOptional()
  @Matches(/^([01]\d|2[0-3]):[0-5]\d$/, { message: 'Saat SS:dd biçiminde olmalıdır.' })
  time?: string;

  @IsOptional()
  @Transform(({ value }) => (typeof value === 'string' ? value.toLowerCase() : value))
  @IsIn(REMINDER_RECURRENCE, { message: 'Tekrar türü geçerli değil.' })
  recurrenceType?: string;

  @IsOptional()
  @IsArray()
  @Type(() => Number)
  @IsInt({ each: true })
  @Min(1, { each: true })
  @Max(7, { each: true })
  recurrenceDays?: number[];

  @IsOptional()
  @Matches(day, { message: 'Tarih geçerli bir gün olmalıdır.' })
  onceDate?: string;

  @IsOptional()
  @Matches(day, { message: 'Başlangıç tarihi geçerli bir gün olmalıdır.' })
  startDate?: string;

  @IsOptional()
  @Matches(day, { message: 'Bitiş tarihi geçerli bir gün olmalıdır.' })
  endDate?: string;

  @IsOptional()
  @IsBoolean()
  isEnabled?: boolean;

  @IsOptional()
  @Matches(local, { message: 'Yerel saat geçerli olmalıdır.' })
  localNow?: string;
}
