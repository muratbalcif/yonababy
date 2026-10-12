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

export { firebaseAccountAction, googleEmailLinkDecision } from './identity.js';
export type { FirebaseAccountAction } from './identity.js';

export type {
  CalendarDate,
  ContentPreferences,
  BirthDateError,
  PregnancyDateError,
  PregnancyDateKind,
  GestationalTrimester,
  PregnancyProfile,
  PregnancyTimeline,
  WeekDevelopment,
  WeekDevelopmentView,
  WeekSource,
  WeekTiming,
} from './pregnancy.js';

export {
  ACCESS_PERMISSIONS,
  FORUM_PERMISSIONS,
  PERMISSION_IMPLICATIONS,
  RETIRED_DISPLAY_NAME,
  SUPER_ADMIN_ROLE,
  allows,
  isSuperAdmin,
  retiredNicknameKey,
} from './access.js';
export type { AccessPermission, AccessSnapshot } from './access.js';

export {
  HOSPITAL_BAG_DISCLAIMER_EN,
  HOSPITAL_BAG_DISCLAIMER_TR,
  HOSPITAL_BAG_PRIORITIES,
  HOSPITAL_BAG_STATUSES,
  HOSPITAL_BAG_UNITS,
  cleanHospitalBagName,
  cleanHospitalBagNote,
  cleanHospitalBagQuantity,
  hospitalBagProgress,
  hospitalBagQuantityLabel,
  isHospitalBagPriority,
  isHospitalBagStatus,
  isHospitalBagUnit,
} from './hospital-bag.js';
export type { HospitalBagPriority, HospitalBagStatus, HospitalBagUnit } from './hospital-bag.js';

export {
  PRENATAL_DISCLAIMER_EN,
  PRENATAL_DISCLAIMER_TR,
  PRENATAL_KINDS,
  PRENATAL_RECOMMENDATIONS,
  PRENATAL_REMINDER_BODY,
  PRENATAL_REMINDER_GRACE_MINUTES,
  PRENATAL_REMINDER_TITLE,
  PRENATAL_STATUSES,
  cleanPrenatalNote,
  cleanPrenatalPlace,
  cleanPrenatalTitle,
  isPrenatalKind,
  isPrenatalRecommendation,
  isPrenatalStatus,
  prenatalBucket,
  prenatalPastWindow,
  prenatalReminderDue,
  prenatalWindow,
} from './prenatal.js';
export type { PrenatalBucket, PrenatalKind, PrenatalRecommendation, PrenatalStatus } from './prenatal.js';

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

export type {
  DailyCandidate,
  DailyCategory,
  DailyCategoryPreferences,
  DailyShowing,
} from './daily.js';

export {
  DAILY_CATEGORIES,
  DAILY_CATEGORY_LABELS,
  DAILY_DEFAULT_SLOT_ID,
  DAILY_USER_CATEGORIES,
  claimDailyAssignment,
  dailyCategoryNeedsSource,
  dailyCategoryOpen,
  dailySlotsConflict,
  dailyWindowMatches,
  isDailyCategory,
  listDailyReadings,
  selectDailyContent,
  selectDailyNotification,
} from './daily.js';

export type { QuranVerseView, SpiritCatalogRow, SpiritDraft, SpiritItemView, SpiritSourceView, SpiritType } from './spirit.js';
export type { SpiritJourneyCandidate, SpiritJourneyRoles, SpiritPurpose, SpiritRefreshRole } from './spirit-journey.js';

export {
  SPIRIT_TRANSITIONS,
  SPIRIT_TYPES,
  arabicScriptIssues,
  plainArabicText,
  isSpiritType,
  publicSpiritItem,
  spiritActorBlock,
  spiritContentGaps,
} from './spirit.js';
export { BIRTH_PREPARATION_THEME, SPIRIT_PURPOSES, SPIRIT_REFRESH_ROLES, refreshSpiritRole, reuseSpiritJourney, selectBirthPreparation, selectSpiritJourney, spiritJourneyRole, spiritRefreshExclude } from './spirit-journey.js';
export type { DailyIntentionCandidate, DailyIntentionCopy } from './daily-intention.js';
export { copyDailyIntentions, dailyIntentionPool, planDailyIntentionSeed, refreshDailyIntention, selectDailyIntention, spiritualNoticeContentId } from './daily-intention.js';

export type { ReminderPlan, ReminderRecurrence, ReminderType } from './reminder.js';

export {
  REMINDER_DESCRIPTION_MAX,
  REMINDER_LIST_MAX,
  REMINDER_RECURRENCE,
  REMINDER_TITLE_MAX,
  REMINDER_TYPES,
  REMINDER_TYPE_LABELS,
  isReminderRecurrence,
  isReminderType,
  nextReminderSlot,
  prepareReminder,
} from './reminder.js';

export type { ForumReportReason, ForumTargetType } from './forum.js';

export {
  FORUM_BODY_MAX,
  FORUM_NICK_MAX,
  FORUM_NICK_MIN,
  FORUM_NOTE_MAX,
  FORUM_NOTICE,
  FORUM_PAGE_MAX,
  FORUM_REPORT_REASONS,
  FORUM_TARGET_TYPES,
  FORUM_TITLE_MAX,
  prepareForumBody,
  prepareForumNickname,
  prepareForumTitle,
} from './forum.js';

export type { JournalEntryType, JournalMood } from './journal.js';

export {
  JOURNAL_BODY_MAX,
  JOURNAL_ENTRY_TYPES,
  JOURNAL_FEELINGS,
  JOURNAL_MOMENT_SUGGESTIONS,
  JOURNAL_MOODS,
  JOURNAL_MOOD_LABELS,
  JOURNAL_PAGE_MAX,
  JOURNAL_TITLE_MAX,
  JOURNAL_TYPE_LABELS,
  isJournalEntryType,
  isJournalMood,
  journalDisplayTitle,
  journalPreview,
  journalToday,
  prepareJournalWrite,
  snapshotPregnancyAge,
  snapshotPregnancyWeek,
} from './journal.js';
export type { DiaryImageType } from './journal-media.js';
export type { BabyNameCandidate, BabyNameGender, BabyNameTraitKey, RankedBabyName } from './baby-name.js';
export {
  BABY_NAME_PAGE_SIZE,
  babyNameCallout,
  babyNameMatchScore,
  babyNameTie,
  babyNameTraitName,
  babyNameTraits,
  decodeBabyNameCursor,
  encodeBabyNameCursor,
  mapBabyNameTrait,
  normalizeBabyName,
  pageBabyNames,
  parseBabyNameInput,
  prepareAdminBabyName,
  rankBabyNames,
} from './baby-name.js';
export { DIARY_IMAGE_TYPES, diaryStorageKey, isDiaryImageType, isDiaryStorageKey } from './journal-media.js';
export {
  DEFAULT_NOTIFY_TIME,
  QUIET_END,
  QUIET_START,
  careNote,
  dailyLink,
  decideNotice,
  noticeSkipDetail,
  deferUntilQuietEnd,
  expoRouteForNotice,
  fcmPriority,
  forumLink,
  guestCanOpen,
  inboxLink,
  isNotificationType,
  isQuietMinutes,
  istanbulParts,
  likeNotice,
  mentionKeys,
  notificationTypes,
  parseClock,
  parseNotificationLink,
  preferenceType,
  quietDeliverAt,
  routeForNotice,
  spiritLink,
  spouseInviteLink,
  spouseInviteReminderCopy,
  weekLink,
} from './notification.js';
export type { NoticeDecision, NoticePolicy, NotificationTarget, NotificationType } from './notification.js';

export {
  defaultAdsSettings,
  adsSettingsProblem,
  sanitizeAdsSettings,
} from './ads-settings.js';
export type { AdsSettings } from './ads-settings.js';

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
  birthDateIssue,
  birthDateMessages,
  pregnancyDateMessages,
  pregnancyProfileFromDates,
  approachingBirth,
  gestationalTrimester,
  pregnancyTimeline,
  selectableBounds,
  isGestationalWeek,
  pregnancyProgress,
  weekTiming,
  MAX_GESTATIONAL_WEEK,
} from './pregnancy.js';
