import { notificationTypes } from '@yonababy/shared';
import { Type } from 'class-transformer';
import { ArrayMaxSize, ArrayMinSize, IsArray, IsBoolean, IsIn, IsInt, IsObject, IsOptional, IsString, IsUUID, Matches, Max, MaxLength, Min, MinLength, ValidateNested } from 'class-validator';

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
  spouseInviteEnabled?: boolean;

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
  @MinLength(1)
  @MaxLength(120)
  title!: string;

  @IsString()
  @MinLength(1)
  @MaxLength(500)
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

const clock = /^([01]\d|2[0-3]):[0-5]\d$/;

export class PatchNotificationConfigDto {
  @IsOptional()
  @IsBoolean()
  pushEnabled?: boolean;

  @IsOptional()
  @IsBoolean()
  retryEnabled?: boolean;

  @IsOptional()
  @IsInt()
  @Min(1)
  @Max(5)
  maxAttempts?: number;

  @IsOptional()
  @IsInt()
  @Min(1)
  @Max(1440)
  retryDelayFirstMinutes?: number;

  @IsOptional()
  @IsInt()
  @Min(1)
  @Max(1440)
  retryDelaySecondMinutes?: number;

  @IsOptional()
  @IsBoolean()
  quietHoursEnabled?: boolean;

  @IsOptional()
  @Matches(clock)
  quietHoursStart?: string;

  @IsOptional()
  @Matches(clock)
  quietHoursEnd?: string;

  @IsOptional()
  @IsBoolean()
  securityBypassQuietHours?: boolean;

  @IsOptional()
  @IsBoolean()
  accountBypassQuietHours?: boolean;

  @IsOptional()
  @IsInt()
  @Min(1)
  @Max(168)
  spouseInviteDelayHours?: number;
}

export class PatchNotificationTypeDto {
  @IsBoolean()
  enabled!: boolean;
}

export class JobRunDto {
  @IsOptional()
  @IsString()
  secret?: string;
}

export class AdminSendTargetDto {
  @IsIn(['DEVICE', 'USER', 'SELECTED_DEVICES', 'PLATFORM', 'ALL_ACTIVE'])
  type!: 'DEVICE' | 'USER' | 'SELECTED_DEVICES' | 'PLATFORM' | 'ALL_ACTIVE';

  @IsOptional()
  @IsUUID()
  deviceId?: string;

  @IsOptional()
  @IsUUID()
  userId?: string;

  @IsOptional()
  @IsArray()
  @ArrayMinSize(1)
  @ArrayMaxSize(100)
  @IsUUID('all', { each: true })
  deviceIds?: string[];

  @IsOptional()
  @IsIn(['ANDROID', 'IOS'])
  platform?: 'ANDROID' | 'IOS';
}

export class AdminSendDto {
  @IsIn(notificationTypes)
  type!: (typeof notificationTypes)[number];

  @IsString()
  @MinLength(1)
  @MaxLength(120)
  title!: string;

  @IsString()
  @MinLength(1)
  @MaxLength(500)
  body!: string;

  @IsString()
  @MaxLength(300)
  deepLink!: string;

  @IsOptional()
  @IsString()
  @MaxLength(120)
  referenceId?: string;

  @IsOptional()
  @IsBoolean()
  confirmAllActive?: boolean;

  @ValidateNested()
  @Type(() => AdminSendTargetDto)
  target!: AdminSendTargetDto;
}

export class ScheduleDto {
  @Matches(clock)
  time!: string;

  @IsIn(notificationTypes)
  type!: (typeof notificationTypes)[number];

  @IsString()
  @MinLength(1)
  @MaxLength(120)
  title!: string;

  @IsString()
  @MinLength(1)
  @MaxLength(500)
  body!: string;

  @IsOptional()
  @Type(() => Number)
  @IsInt()
  @Min(0)
  @Max(1000)
  priority?: number;

  @IsOptional()
  @IsBoolean()
  enabled?: boolean;
}

export class PatchScheduleDto {
  @IsOptional()
  @Matches(clock)
  time?: string;

  @IsOptional()
  @IsIn(notificationTypes)
  type?: (typeof notificationTypes)[number];

  @IsOptional()
  @IsString()
  @MinLength(1)
  @MaxLength(120)
  title?: string;

  @IsOptional()
  @IsString()
  @MinLength(1)
  @MaxLength(500)
  body?: string;

  @IsOptional()
  @Type(() => Number)
  @IsInt()
  @Min(0)
  @Max(1000)
  priority?: number;

  @IsOptional()
  @IsBoolean()
  enabled?: boolean;
}
