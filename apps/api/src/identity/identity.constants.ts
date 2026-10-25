export const USER_STATUS = {
  guest: 'guest',
  active: 'active',
} as const;

export const IDENTITY_PROVIDER = {
  password: 'password',
  google: 'google',
  firebase: 'firebase',
} as const;

export const DELETION_STATUS = {
  pending: 'pending',
  inProgress: 'in_progress',
  completed: 'completed',
  rejected: 'rejected',
  cancelled: 'cancelled',
} as const;

export const ACTIVE_DELETION_STATUSES = [
  DELETION_STATUS.pending,
  DELETION_STATUS.inProgress,
] as const;
