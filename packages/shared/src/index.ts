export const APP_NAME = 'yonababy';

export type HealthResponse = {
  status: 'ok';
  service: 'yonababy-api';
  database: 'not_checked';
};

export type ApiErrorBody = {
  code: string;
  message: string;
  requestId: string;
};

export type {
  AccountDeletionRequest,
  AccountDeletionStatus,
  AuthResponse,
  AuthTokens,
  GoogleAuthRequest,
  GoogleLinkDecision,
  GuestAuthResponse,
  LoginRequest,
  RefreshTokenRequest,
  RegisterRequest,
  UpdateProfileRequest,
  UserProfile,
} from './identity.js';

export { googleEmailLinkDecision } from './identity.js';

export type {
  CalendarDate,
  ContentPreferences,
  PregnancyDateError,
  PregnancyDateKind,
  PregnancyProfile,
  PregnancyTimeline,
  WeekDevelopment,
  WeekDevelopmentView,
  WeekSource,
  WeekTiming,
} from './pregnancy.js';

export {
  GESTATION_DAYS,
  MAX_GESTATIONAL_DAYS,
  addCalendarDays,
  calendarDaysBetween,
  defaultContentPreferences,
  formatCalendarDateTr,
  formatGestationalAge,
  formatIsoDate,
  homePregnancyCopy,
  isContentPreferences,
  isValidCalendarDate,
  istanbulToday,
  onboardingRequestsNotificationPermission,
  onboardingSteps,
  parseIsoDate,
  pregnancyDateMessages,
  pregnancyProfileFromDates,
  pregnancyTimeline,
  selectableBounds,
  isGestationalWeek,
  pregnancyProgress,
  weekTiming,
  MAX_GESTATIONAL_WEEK,
} from './pregnancy.js';
