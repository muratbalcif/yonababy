export const FORUM_NOTICES = Symbol('FORUM_NOTICES');

export type ForumReplyNotice = {
  replyId: string;
  topicId: string;
  authorUserId: string;
  topicAuthorUserId: string;
  parentAuthorUserId?: string | null;
  body: string;
};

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
