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

export type {
  EditorialContent,
  EditorialSource,
  EditorialStatus,
  SourceType,
  StaffPermission,
  WeekContentListItem,
} from './editorial.js';

export type {
  StoredWeekSize,
  WeekSizeCard,
  WeekSizeLengthUnit,
  WeekSizeMeasurement,
  WeekSizeRecord,
  WeekSizeView,
  WeekSizeWeightUnit,
} from './week-size.js';

export {
  WEEK_SIZE_MEASUREMENT_LABELS,
  WEEK_SIZE_MEASUREMENTS,
  publicWeekSize,
  sourceReviewDate,
  visibleWeekSize,
  weekSizeCardFromView,
  weekSizeDisclaimer,
} from './week-size.js';

export {
  EDITORIAL_STATUS_LABELS,
  EDITORIAL_STATUSES,
  SOURCE_TYPE_LABELS,
  SOURCE_TYPES,
  STAFF_PERMISSIONS,
  canEditStatus,
  contentGaps,
  filterWeekRows,
  highestPublished,
  isEditorialStatus,
  isHttpUrl,
  isPlainText,
  isSourceType,
  mobileWeekView,
} from './editorial.js';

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
