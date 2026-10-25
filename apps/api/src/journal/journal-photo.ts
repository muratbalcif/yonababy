import { istanbulParts } from '@yonababy/shared';

export const diaryPhotoLimit = 3;

export type PhotoClaim =
  | { ok: true; slot: 'free' }
  | { ok: true; slot: 'reward'; rewardId: string }
  | { ok: false; code: 'diary_photo_limit' | 'diary_photo_reward_required' };

export function istanbulPhotoDate(now: Date): string {
  return istanbulParts(now).date;
}

export function nextIstanbulDate(date: string): string {
  const [year, month, day] = date.split('-').map(Number);
  const stamp = new Date(Date.UTC(year, month - 1, day + 1));
  const textMonth = String(stamp.getUTCMonth() + 1).padStart(2, '0');
  const textDay = String(stamp.getUTCDate()).padStart(2, '0');
  return `${stamp.getUTCFullYear()}-${textMonth}-${textDay}`;
}

export function decidePhotoClaim(input: {
  entryCount: number;
  freeUsed: boolean;
  lifetimeCount?: number;
  rewardId: string | null;
}): PhotoClaim {
  if (input.entryCount >= diaryPhotoLimit) {
    return { ok: false, code: 'diary_photo_limit' };
  }
  if ((input.lifetimeCount ?? 0) < 3) return { ok: true, slot: 'free' };
  if (input.rewardId) return { ok: true, slot: 'reward', rewardId: input.rewardId };
  return { ok: false, code: 'diary_photo_reward_required' };
}

export type PhotoAllowance = {
  date: string;
  resetsOn: string;
  freeAvailable: boolean;
  freeUsed: boolean;
  rewardAvailable: number;
  rewardRequired: boolean;
  entryPhotoCount: number;
  userTotalPhotoCount: number;
  freePhotoRemaining: number;
  entryPhotoRemaining: number;
  entryPhotoLimit: number;
  rewardVerification: boolean;
};

export function photoAllowance(input: {
  now: Date;
  entryCount: number;
  userTotalPhotoCount?: number;
  freeUsed: boolean;
  rewardAvailable: number;
  rewardVerification: boolean;
}): PhotoAllowance {
  const date = istanbulPhotoDate(input.now);
  const remaining = Math.max(0, diaryPhotoLimit - input.entryCount);
  const freePhotoRemaining = Math.max(0, 3 - (input.userTotalPhotoCount ?? 0));
  return {
    date,
    resetsOn: nextIstanbulDate(date),
    freeAvailable: freePhotoRemaining > 0,
    freeUsed: freePhotoRemaining === 0,
    rewardAvailable: input.rewardAvailable,
    rewardRequired: freePhotoRemaining === 0 && remaining > 0,
    entryPhotoCount: input.entryCount,
    userTotalPhotoCount: input.userTotalPhotoCount ?? 0,
    freePhotoRemaining,
    entryPhotoRemaining: remaining,
    entryPhotoLimit: diaryPhotoLimit,
    rewardVerification: input.rewardVerification,
  };
}
