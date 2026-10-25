export const FORUM_NOTICES = Symbol('FORUM_NOTICES');

export type ForumReplyNotice = {
  replyId: string;
  topicId: string;
  authorUserId: string;
  topicAuthorUserId: string;
  parentAuthorUserId?: string | null;
  body: string;
};

const forumLink = /^nur:\/\/forum\/topic\/([0-9a-f-]{36})(?:\/reply\/([0-9a-f-]{36}))?$/i;

export function forumUnreadMarks(rows: Array<{ type: string; referenceId: string; deepLink: string }>) {
  const direct = new Set<string>();
  const topics = new Set<string>();
  const followed = new Set<string>();
  let replies = 0;
  for (const row of rows) {
    const match = forumLink.exec(row.deepLink);
    const topicId = match?.[1] ?? null;
    const replyId = match?.[2] ?? null;
    if (row.type === 'FORUM_REPLY' && replyId) {
      replies += 1;
      if (row.referenceId === `reply-to:${replyId}`) direct.add(replyId);
      if (topicId) topics.add(topicId);
    } else if (row.type === 'FORUM_FOLLOWING' && topicId) {
      followed.add(topicId);
    }
  }
  return { directReplyIds: [...direct], topicIds: [...topics], followedTopicIds: [...followed], replyCount: replies };
}

export function replyNoticeRecipients(event: ForumReplyNotice): string[] {
  const ids: string[] = [];
  if (event.topicAuthorUserId !== event.authorUserId) {
    ids.push(event.topicAuthorUserId);
  }
  if (
    event.parentAuthorUserId
    && event.parentAuthorUserId !== event.authorUserId
    && event.parentAuthorUserId !== event.topicAuthorUserId
  ) {
    ids.push(event.parentAuthorUserId);
  }
  return ids;
}

export type ForumLikeNotice = {
  actorUserId: string;
  ownerUserId: string;
  targetType: 'topic' | 'reply';
  targetId: string;
  topicId: string;
  likeCount: number;
};

export type ForumNotices = {
  onReply(event: ForumReplyNotice): Promise<void>;
  onLike(event: ForumLikeNotice): Promise<void>;
};
