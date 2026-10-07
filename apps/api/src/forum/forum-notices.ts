export const FORUM_NOTICES = Symbol('FORUM_NOTICES');

export type ForumReplyNotice = {
  replyId: string;
  topicId: string;
  authorUserId: string;
  topicAuthorUserId: string;
  body: string;
};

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
