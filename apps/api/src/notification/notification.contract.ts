export const preferenceFields = {
  pushEnabled: 'push',
  dailyContentEnabled: 'daily',
  weeklyPregnancyEnabled: 'WEEKLY_PREGNANCY',
  spiritualEnabled: 'SPIRITUAL',
  careEnabled: 'CARE',
  forumReplyEnabled: 'FORUM_REPLY',
  forumMentionEnabled: 'FORUM_MENTION',
  forumFollowingEnabled: 'FORUM_FOLLOWING',
  forumLikeEnabled: 'FORUM_LIKE',
  subscriptionEnabled: 'SUBSCRIPTION',
  systemEnabled: 'SYSTEM',
  spouseInviteEnabled: 'SPOUSE_INVITE_REMINDER',
} as const;

const storedTypes = new Set<string>(['push', 'daily', ...Object.values(preferenceFields)]);

const fcmTokenPattern = /^[A-Za-z0-9_:-]{80,4096}$/;

export function fcmRegistrationToken(value: string): boolean {
  const token = value.trim();
  return token.includes(':') && fcmTokenPattern.test(token);
}

export function devicePlatform(value: string): 'ANDROID' | 'IOS' | null {
  const name = value.trim().toUpperCase();
  if (name === 'ANDROID' || name === 'IOS') {
    return name;
  }
  return null;
}

export function nurDeepLink(value: string): string | null {
  const link = value.trim();
  if (!link.startsWith('nur://') || link.length < 8 || /\s/.test(link)) {
    return null;
  }
  if (link.slice('nur://'.length).includes('://')) {
    return null;
  }
  return link;
}

export function noticeDedupKey(type: string, referenceId: string, explicit?: string): string | null {
  const key = (explicit?.trim() || `${type}:${referenceId}`).trim();
  if (key.length < 3 || key.length > 200) {
    return null;
  }
  return key;
}

export function pageWindow(page: number, limit: number): { page: number; limit: number; skip: number } | null {
  if (!Number.isInteger(page) || page < 1 || !Number.isInteger(limit) || limit < 1 || limit > 50) {
    return null;
  }
  return { page, limit, skip: (page - 1) * limit };
}

export function preferencePatch(input: {
  pushEnabled?: boolean;
  dailyContentEnabled?: boolean;
  weeklyPregnancyEnabled?: boolean;
  spiritualEnabled?: boolean;
  careEnabled?: boolean;
  forumReplyEnabled?: boolean;
  forumMentionEnabled?: boolean;
  forumFollowingEnabled?: boolean;
  forumLikeEnabled?: boolean;
  subscriptionEnabled?: boolean;
  systemEnabled?: boolean;
  spouseInviteEnabled?: boolean;
  types?: Record<string, boolean>;
}): { type: string; enabled: boolean }[] | null {
  const updates: { type: string; enabled: boolean }[] = [];
  for (const [field, type] of Object.entries(preferenceFields)) {
    const value = input[field as keyof typeof preferenceFields];
    if (typeof value === 'boolean') {
      updates.push({ type, enabled: value });
    }
  }
  for (const [type, enabled] of Object.entries(input.types ?? {})) {
    if (typeof enabled !== 'boolean') {
      return null;
    }
    const stored = type === 'DAILY_CONTENT' ? 'daily' : type;
    if (!storedTypes.has(stored)) {
      return null;
    }
    updates.push({ type: stored, enabled });
  }
  return updates;
}

export function preferenceResponse(rows: { type: string; enabled: boolean; time: string | null }[]) {
  const byType = new Map(rows.map((row) => [row.type, row]));
  const daily = byType.get('daily');
  const enabled = (type: string) => byType.get(type)?.enabled !== false;
  const types: Record<string, boolean> = {
    DAILY_CONTENT: daily?.enabled !== false,
    WEEKLY_PREGNANCY: enabled('WEEKLY_PREGNANCY'),
    SPIRITUAL: enabled('SPIRITUAL'),
    CARE: enabled('CARE'),
    FORUM_REPLY: enabled('FORUM_REPLY'),
    FORUM_MENTION: enabled('FORUM_MENTION'),
    FORUM_FOLLOWING: enabled('FORUM_FOLLOWING'),
    FORUM_LIKE: enabled('FORUM_LIKE'),
    SUBSCRIPTION: enabled('SUBSCRIPTION'),
    SYSTEM: enabled('SYSTEM'),
    SPOUSE_INVITE_REMINDER: enabled('SPOUSE_INVITE_REMINDER'),
  };
  return {
    pushEnabled: enabled('push'),
    dailyContentEnabled: daily?.enabled !== false,
    weeklyPregnancyEnabled: enabled('WEEKLY_PREGNANCY'),
    spiritualEnabled: enabled('SPIRITUAL'),
    careEnabled: enabled('CARE'),
    forumReplyEnabled: enabled('FORUM_REPLY'),
    forumMentionEnabled: enabled('FORUM_MENTION'),
    forumFollowingEnabled: enabled('FORUM_FOLLOWING'),
    forumLikeEnabled: enabled('FORUM_LIKE'),
    subscriptionEnabled: enabled('SUBSCRIPTION'),
    systemEnabled: enabled('SYSTEM'),
    securityEnabled: true,
    accountEnabled: true,
    enabled: daily?.enabled !== false,
    time: daily?.time ?? null,
    types,
  };
}
