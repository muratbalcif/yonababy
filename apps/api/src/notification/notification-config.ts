import { notificationTypes, type NotificationType } from '@yonababy/shared';
import { clampSpouseInviteDelayHours, defaultSpouseInviteDelayHours } from '../pregnancy/spouse-reminder-plan.js';
import {
  defaultMaxAttempts,
  defaultRetryDelayFirstMinutes,
  defaultRetryDelaySecondMinutes,
  type DeliveryPolicy,
} from './delivery-attempt.js';

export const configCacheTtlMs = 45_000;
export const attemptLimits = { min: 1, max: 5 } as const;
export const delayLimits = { min: 1, max: 1440 } as const;

export type SystemValues = {
  pushEnabled: boolean;
  retryEnabled: boolean;
  maxAttempts: number;
  retryDelayFirstMinutes: number;
  retryDelaySecondMinutes: number;
  quietHoursEnabled: boolean;
  quietHoursStart: string;
  quietHoursEnd: string;
  securityBypassQuietHours: boolean;
  accountBypassQuietHours: boolean;
  spouseInviteDelayHours: number;
};

export const defaultSystemValues: SystemValues = {
  pushEnabled: true,
  retryEnabled: true,
  maxAttempts: defaultMaxAttempts,
  retryDelayFirstMinutes: defaultRetryDelayFirstMinutes,
  retryDelaySecondMinutes: defaultRetryDelaySecondMinutes,
  quietHoursEnabled: true,
  quietHoursStart: '22:00',
  quietHoursEnd: '08:00',
  securityBypassQuietHours: true,
  accountBypassQuietHours: true,
  spouseInviteDelayHours: defaultSpouseInviteDelayHours,
};

const systemKeys = Object.keys(defaultSystemValues) as (keyof SystemValues)[];

export type NoticeRuntime = SystemValues & {
  types: Record<NotificationType, boolean>;
};

export class ConfigCache<T> {
  private value: { at: number; data: T } | null = null;

  constructor(private readonly ttlMs: number) {}

  get(now: number): T | null {
    if (!this.value || now - this.value.at >= this.ttlMs) {
      return null;
    }
    return this.value.data;
  }

  set(now: number, data: T): void {
    this.value = { at: now, data };
  }

  clear(): void {
    this.value = null;
  }
}

export function emptyTypes(): Record<NotificationType, boolean> {
  return Object.fromEntries(notificationTypes.map((type) => [type, true])) as Record<NotificationType, boolean>;
}

export function deliveryPolicy(values: SystemValues): DeliveryPolicy {
  return {
    maxAttempts: values.maxAttempts,
    retryEnabled: values.retryEnabled,
    delayFirstMs: values.retryDelayFirstMinutes * 60 * 1000,
    delaySecondMs: values.retryDelaySecondMinutes * 60 * 1000,
  };
}

export function validateSystem(value: SystemValues): string | null {
  if (!Number.isInteger(value.maxAttempts) || value.maxAttempts < attemptLimits.min || value.maxAttempts > attemptLimits.max) {
    return 'Deneme sayısı 1 ile 5 arasında olmalıdır.';
  }
  if (!validDelay(value.retryDelayFirstMinutes) || !validDelay(value.retryDelaySecondMinutes)) {
    return 'Yeniden deneme gecikmesi 1 ile 1440 dakika arasında olmalıdır.';
  }
  if (!clock(value.quietHoursStart) || !clock(value.quietHoursEnd)) {
    return 'Sessiz saat 00:00 ile 23:59 arasında olmalıdır.';
  }
  if (value.quietHoursStart === value.quietHoursEnd) {
    return 'Sessiz saatin başlangıcı ve bitişi aynı olamaz.';
  }
  if (clampSpouseInviteDelayHours(value.spouseInviteDelayHours) !== value.spouseInviteDelayHours) {
    return 'Eş hatırlatma gecikmesi 1 ile 168 saat arasında olmalıdır.';
  }
  return null;
}

export function pickSystemPatch(input: Partial<SystemValues>): Partial<SystemValues> {
  return Object.fromEntries(
    systemKeys.filter((key) => input[key] !== undefined).map((key) => [key, input[key]]),
  ) as Partial<SystemValues>;
}

export function configChangeNote(before: SystemValues, after: SystemValues): string | null {
  const changes = systemKeys
    .filter((key) => before[key] !== after[key])
    .map((key) => `${key} ${String(before[key])} → ${String(after[key])}`);
  if (changes.length === 0) {
    return null;
  }
  return changes.join('; ').slice(0, 500);
}

export function typeChangeNote(type: string, before: boolean, after: boolean): string | null {
  if (before === after) {
    return null;
  }
  return `${type} ${before ? 'enabled' : 'disabled'} → ${after ? 'enabled' : 'disabled'}`;
}

export type PushGate = 'send' | 'system_disabled' | 'preference_disabled';

export function pushGate(input: {
  type: string;
  systemTypeEnabled: boolean;
  systemPushEnabled: boolean;
  userTypeEnabled: boolean;
  userPushEnabled: boolean;
}): PushGate {
  if (!input.systemTypeEnabled) {
    return 'system_disabled';
  }
  const forced = input.type === 'SECURITY' || input.type === 'ACCOUNT';
  if (forced) {
    return 'send';
  }
  if (!input.systemPushEnabled) {
    return 'system_disabled';
  }
  if (!input.userTypeEnabled || !input.userPushEnabled) {
    return 'preference_disabled';
  }
  return 'send';
}

function validDelay(value: number): boolean {
  return Number.isInteger(value) && value >= delayLimits.min && value <= delayLimits.max;
}

function clock(value: string): boolean {
  return /^([01]\d|2[0-3]):[0-5]\d$/.test(value);
}
