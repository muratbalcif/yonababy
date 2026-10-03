import { Equals, IsBoolean, IsOptional, IsString, MaxLength } from 'class-validator';
import { JOURNAL_BODY_MAX, JOURNAL_TITLE_MAX } from '@yonababy/shared';
import { SaveReminderDto } from '../../reminder/dto/reminder.dto.js';

export class InviteCoupleDto {
  @IsString()
  @MaxLength(254)
  email!: string;

  @IsOptional()
  @IsString()
  @MaxLength(280)
  message?: string;
}

export class CoupleTokenDto {
  @IsString()
  @MaxLength(200)
  token!: string;
}

export class AcceptCoupleDto extends CoupleTokenDto {
  @IsBoolean()
  @Equals(true, { message: 'Katılmak için onay gerekli.' })
  confirm!: boolean;
}

export class SaveCoupleMemoryDto {
  @IsOptional()
  @IsString()
  @MaxLength(JOURNAL_TITLE_MAX)
  title?: string;

  @IsOptional()
  @IsString()
  @MaxLength(JOURNAL_BODY_MAX)
  body?: string;

  @IsOptional()
  @IsString()
  entryDate?: string;
}

export class SaveCoupleReminderDto extends SaveReminderDto {}
