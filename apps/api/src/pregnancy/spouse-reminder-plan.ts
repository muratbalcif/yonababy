export const defaultSpouseInviteDelayHours = 24;
const minHours = 1;
const maxHours = 168;

export function clampSpouseInviteDelayHours(value: number | null | undefined): number {
  if (typeof value !== 'number' || !Number.isInteger(value) || value < minHours || value > maxHours) {
    return defaultSpouseInviteDelayHours;
  }
  return value;
}

export function openingSpouseReminder(alreadyScheduled: boolean, now: Date | null, hours: number): {
  setupCompletedAt: Date;
  spouseReminderDueAt: Date;
  spouseReminderStatus: 'pending';
} | null {
  if (alreadyScheduled || !now) {
    return null;
  }
  const delay = clampSpouseInviteDelayHours(hours);
  return {
    setupCompletedAt: now,
    spouseReminderDueAt: new Date(now.getTime() + delay * 60 * 60 * 1000),
    spouseReminderStatus: 'pending',
  };
}

export function spouseReminderDue(dueAt: Date, now: Date): boolean {
  return dueAt.getTime() <= now.getTime();
}
