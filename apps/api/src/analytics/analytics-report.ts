export const ANALYTICS_RANGES = [7, 30, 90] as const;
export type AnalyticsRange = (typeof ANALYTICS_RANGES)[number];

export const ANALYTICS_DELAY_NOTE = 'GA4 raporları genellikle 24–48 saat gecikir. Günlük aktif kullanıcı son tam gündür.';

export const ANALYTICS_NOT_COLLECTED = [
  'premium_screen_viewed',
  'subscription_started',
  'subscription_completed',
] as const;

const FUNNEL = [
  'onboarding_started',
  'guest_continued',
  'sign_up_started',
  'sign_up_completed',
  'pregnancy_setup_completed',
  'onboarding_completed',
] as const;

const USAGE = ['community_opened', 'dhikr_session_started', 'spiritual_journey_opened'] as const;

const KNOWN_EVENTS = [
  ...FUNNEL,
  'login_completed',
  'home_viewed',
  'pregnancy_week_viewed',
  'daily_content_viewed',
  'spiritual_journey_opened',
  'content_favorited',
  'journal_entry_created',
  'dhikr_session_started',
  'dhikr_session_completed',
  'community_opened',
  'forum_category_selected',
  'forum_topic_created',
  'forum_reply_created',
  'search_performed',
  'notification_opened',
  'flow_failed',
  'screen_view',
] as const;

const AUTOMATIC = new Set(['screen_view', 'session_start', 'user_engagement', 'first_open', 'app_remove', 'flow_failed']);

export type AnalyticsWindow = {
  start: string;
  end: string;
  previousStart: string;
  previousEnd: string;
  mauStart: string;
  dauDate: string;
};

export type MetricRow = Record<string, number>;
export type DimensionRow = { dimensions: string[]; metrics: number[] };

export type AnalyticsDashboard = {
  configured: true;
  range: AnalyticsRange;
  generatedAt: string;
  cachedUntil: string;
  delayNote: string;
  summary: {
    dau: number;
    dauDate: string;
    mau: number;
    sessions: number;
    averageEngagementSeconds: number | null;
    newUsers: number;
    signUpConversion: number | null;
  };
  trend: Array<{ date: string; activeUsers: number }>;
  screens: Array<{ name: string; views: number; users: number }>;
  features: Array<{ name: string; events: number; users: number }>;
  funnel: Array<{ name: string; events: number; users: number }>;
  usage: Array<{ name: string; events: number }>;
  dailyContent: Array<{ date: string; views: number }>;
  events: Array<{ name: string; events: number; users: number }>;
  comparison: Array<{ metric: string; current: number; previous: number }>;
  absent: string[];
  notCollected: string[];
};

export function analyticsWindow(range: AnalyticsRange, now = new Date()): AnalyticsWindow {
  const end = shiftDate(now, -1);
  const start = shiftDate(end, -(range - 1));
  const previousEnd = shiftDate(start, -1);
  const previousStart = shiftDate(previousEnd, -(range - 1));
  return {
    start: isoDate(start),
    end: isoDate(end),
    previousStart: isoDate(previousStart),
    previousEnd: isoDate(previousEnd),
    mauStart: isoDate(shiftDate(end, -29)),
    dauDate: isoDate(end),
  };
}

export function analyticsRequests(window: AnalyticsWindow): Array<Record<string, unknown>> {
  const totals = ['activeUsers', 'sessions', 'userEngagementDuration', 'newUsers'];
  return [
    metrics(window.start, window.end, totals),
    metrics(window.previousStart, window.previousEnd, totals),
    metrics(window.dauDate, window.dauDate, ['activeUsers']),
    metrics(window.mauStart, window.end, ['activeUsers']),
    {
      dateRanges: [{ startDate: window.start, endDate: window.end }],
      dimensions: [{ name: 'date' }],
      metrics: [{ name: 'activeUsers' }],
      orderBys: [{ dimension: { dimensionName: 'date' } }],
      limit: 90,
    },
    {
      dateRanges: [{ startDate: window.start, endDate: window.end }],
      dimensions: [{ name: 'unifiedScreenName' }],
      metrics: [{ name: 'eventCount' }, { name: 'totalUsers' }],
      dimensionFilter: exact('eventName', 'screen_view'),
      orderBys: [{ metric: { metricName: 'eventCount' }, desc: true }],
      limit: 10,
    },
    {
      dateRanges: [{ startDate: window.start, endDate: window.end }],
      dimensions: [{ name: 'eventName' }],
      metrics: [{ name: 'eventCount' }, { name: 'totalUsers' }],
      dimensionFilter: {
        filter: { fieldName: 'eventName', inListFilter: { values: [...KNOWN_EVENTS] } },
      },
      orderBys: [{ metric: { metricName: 'eventCount' }, desc: true }],
      limit: KNOWN_EVENTS.length,
    },
    {
      dateRanges: [{ startDate: window.start, endDate: window.end }],
      dimensions: [{ name: 'date' }],
      metrics: [{ name: 'eventCount' }],
      dimensionFilter: exact('eventName', 'daily_content_viewed'),
      orderBys: [{ dimension: { dimensionName: 'date' } }],
      limit: 90,
    },
  ];
}

export function buildDashboard(
  range: AnalyticsRange,
  window: AnalyticsWindow,
  reports: DimensionRow[][],
  now = new Date(),
): AnalyticsDashboard {
  const current = named(reports[0]?.[0], ['activeUsers', 'sessions', 'userEngagementDuration', 'newUsers']);
  const previous = named(reports[1]?.[0], ['activeUsers', 'sessions', 'userEngagementDuration', 'newUsers']);
  const events = new Map((reports[6] ?? []).map((row) => [row.dimensions[0] ?? '', row]));
  const signUps = events.get('sign_up_started')?.metrics[0] ?? 0;
  const completed = events.get('sign_up_completed')?.metrics[0] ?? 0;
  const active = current.activeUsers ?? 0;
  const engagement = current.userEngagementDuration ?? 0;
  const seen = new Set(events.keys());
  return {
    configured: true,
    range,
    generatedAt: now.toISOString(),
    cachedUntil: new Date(now.getTime() + 15 * 60 * 1000).toISOString(),
    delayNote: ANALYTICS_DELAY_NOTE,
    summary: {
      dau: reports[2]?.[0]?.metrics[0] ?? 0,
      dauDate: window.dauDate,
      mau: reports[3]?.[0]?.metrics[0] ?? 0,
      sessions: current.sessions ?? 0,
      averageEngagementSeconds: active > 0 ? Math.round(engagement / active) : null,
      newUsers: current.newUsers ?? 0,
      signUpConversion: signUps > 0 ? completed / signUps : null,
    },
    trend: (reports[4] ?? []).map((row) => ({ date: gaDate(row.dimensions[0] ?? ''), activeUsers: row.metrics[0] ?? 0 })),
    screens: (reports[5] ?? [])
      .filter((row) => row.dimensions[0] && row.dimensions[0] !== '(not set)')
      .map((row) => ({ name: row.dimensions[0] ?? '', views: row.metrics[0] ?? 0, users: row.metrics[1] ?? 0 })),
    features: [...events.values()]
      .filter((row) => row.dimensions[0] && !AUTOMATIC.has(row.dimensions[0]))
      .sort((left, right) => (right.metrics[0] ?? 0) - (left.metrics[0] ?? 0))
      .slice(0, 8)
      .map((row) => ({ name: row.dimensions[0] ?? '', events: row.metrics[0] ?? 0, users: row.metrics[1] ?? 0 })),
    funnel: FUNNEL.map((name) => ({
      name,
      events: events.get(name)?.metrics[0] ?? 0,
      users: events.get(name)?.metrics[1] ?? 0,
    })),
    usage: USAGE.map((name) => ({ name, events: events.get(name)?.metrics[0] ?? 0 })),
    dailyContent: (reports[7] ?? []).map((row) => ({ date: gaDate(row.dimensions[0] ?? ''), views: row.metrics[0] ?? 0 })),
    events: [...events.values()]
      .filter((row) => (row.metrics[0] ?? 0) > 0)
      .map((row) => ({ name: row.dimensions[0] ?? '', events: row.metrics[0] ?? 0, users: row.metrics[1] ?? 0 })),
    comparison: [
      { metric: 'activeUsers', current: current.activeUsers ?? 0, previous: previous.activeUsers ?? 0 },
      { metric: 'sessions', current: current.sessions ?? 0, previous: previous.sessions ?? 0 },
      { metric: 'newUsers', current: current.newUsers ?? 0, previous: previous.newUsers ?? 0 },
    ],
    absent: KNOWN_EVENTS.filter((name) => name !== 'screen_view' && !seen.has(name)),
    notCollected: [...ANALYTICS_NOT_COLLECTED],
  };
}

export function parseGa4Report(body: unknown): DimensionRow[] {
  const rows = Array.isArray((body as { rows?: unknown })?.rows) ? (body as { rows: unknown[] }).rows : [];
  return rows.flatMap((row) => {
    if (!row || typeof row !== 'object') {
      return [];
    }
    const record = row as { dimensionValues?: Array<{ value?: string }>; metricValues?: Array<{ value?: string }> };
    return [{
      dimensions: (record.dimensionValues ?? []).map((item) => item.value ?? ''),
      metrics: (record.metricValues ?? []).map((item) => Number(item.value ?? 0) || 0),
    }];
  });
}

function metrics(start: string, end: string, names: string[]): Record<string, unknown> {
  return {
    dateRanges: [{ startDate: start, endDate: end }],
    metrics: names.map((name) => ({ name })),
  };
}

function exact(fieldName: string, value: string): Record<string, unknown> {
  return { filter: { fieldName, stringFilter: { matchType: 'EXACT', value } } };
}

function named(row: DimensionRow | undefined, names: string[]): MetricRow {
  return Object.fromEntries(names.map((name, index) => [name, row?.metrics[index] ?? 0]));
}

function gaDate(value: string): string {
  if (/^\d{8}$/.test(value)) {
    return `${value.slice(0, 4)}-${value.slice(4, 6)}-${value.slice(6, 8)}`;
  }
  return value;
}

function shiftDate(date: Date, days: number): Date {
  return new Date(Date.UTC(date.getUTCFullYear(), date.getUTCMonth(), date.getUTCDate() + days));
}

function isoDate(date: Date): string {
  return date.toISOString().slice(0, 10);
}
