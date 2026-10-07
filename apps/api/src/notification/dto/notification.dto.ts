import { Type } from 'class-transformer';
import { IsBoolean, IsIn, IsInt, IsObject, IsOptional, IsString, IsUUID, Max, Min } from 'class-validator';

export class NotificationPreferencesDto {
  @IsOptional()
  @IsBoolean()
  enabled?: boolean;

  @IsOptional()
  @IsString()
  time?: string | null;

  @IsOptional()
  @IsBoolean()
  pushEnabled?: boolean;

  @IsOptional()
  @IsBoolean()
  dailyContentEnabled?: boolean;

  @IsOptional()
  @IsBoolean()
  weeklyPregnancyEnabled?: boolean;

  @IsOptional()
  @IsBoolean()
  spiritualEnabled?: boolean;

  @IsOptional()
  @IsBoolean()
  careEnabled?: boolean;

  @IsOptional()
  @IsBoolean()
  forumReplyEnabled?: boolean;

  @IsOptional()
  @IsBoolean()
  forumMentionEnabled?: boolean;

  @IsOptional()
  @IsBoolean()
  forumFollowingEnabled?: boolean;

  @IsOptional()
  @IsBoolean()
  forumLikeEnabled?: boolean;

  @IsOptional()
  @IsBoolean()
  subscriptionEnabled?: boolean;

  @IsOptional()
  @IsBoolean()
  systemEnabled?: boolean;

  @IsOptional()
  @IsBoolean()
  securityEnabled?: boolean;

  @IsOptional()
  @IsBoolean()
  accountEnabled?: boolean;

  @IsOptional()
  @IsObject()
  types?: Record<string, boolean>;
}

export class ListNotificationsDto {
  @IsOptional()
  @Type(() => Number)
  @IsInt()
  @Min(1)
  page?: number;

  @IsOptional()
  @Type(() => Number)
  @IsInt()
  @Min(1)
  @Max(50)
  limit?: number;

  @IsOptional()
  @IsIn(['true', 'false'])
  unreadOnly?: string;

  @IsOptional()
  @IsIn(['true', 'false'])
  unread?: string;
}

export class RegisterDeviceDto {
  @IsString()
  deviceId!: string;

  @IsString()
  fcmToken!: string;

  @IsIn(['ANDROID', 'IOS', 'android', 'ios'])
  platform!: string;
}

export class BroadcastDto {
  @IsString()
  title!: string;

  @IsString()
  body!: string;

  @IsOptional()
  @IsString()
  deepLink?: string;

  @IsOptional()
  @IsUUID()
  userId?: string;

  @IsOptional()
  @Type(() => Number)
  @IsInt()
  @Min(0)
  @Max(41)
  week?: number;
}

export class JobRunDto {
  @IsOptional()
  @IsString()
  secret?: string;
}
