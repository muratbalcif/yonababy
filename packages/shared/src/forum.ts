export const FORUM_TITLE_MAX = 120;
export const FORUM_BODY_MAX = 4000;
export const FORUM_NOTE_MAX = 280;
export const FORUM_PAGE_MAX = 20;
export const FORUM_NICK_MIN = 3;
export const FORUM_NICK_MAX = 24;

export const FORUM_NOTICE =
  'Bu alandaki yazılar kullanıcı deneyimidir. Teşhis, tedavi veya doğrulanmış tıbbi bilgi değildir. Acil bir belirti için sağlık kuruluşuna başvur.';

export const FORUM_REPORT_REASONS = ['spam', 'personal', 'insult', 'health', 'other'] as const;

export type ForumReportReason = (typeof FORUM_REPORT_REASONS)[number];

export const FORUM_TARGET_TYPES = ['topic', 'reply'] as const;

export type ForumTargetType = (typeof FORUM_TARGET_TYPES)[number];

const nicknamePattern = /^[\p{L}][\p{L}\p{N}]{2,23}$/u;

export function prepareForumNickname(
  value: string | null | undefined,
): { ok: true; nickname: string; nicknameKey: string } | { ok: false; code: string; message: string } {
  const nickname = value?.trim() ?? '';
  if (!nicknamePattern.test(nickname) || nickname.length < FORUM_NICK_MIN || nickname.length > FORUM_NICK_MAX) {
    return { ok: false, code: 'forum_nickname', message: 'Rumuz 3 ile 24 karakter olmalı ve harf ile rakamdan oluşmalıdır.' };
  }
  return { ok: true, nickname, nicknameKey: nickname.toLocaleLowerCase('tr-TR') };
}

export function prepareForumTitle(value: string | null | undefined): { ok: true; title: string } | { ok: false; code: string; message: string } {
  const title = value?.trim() ?? '';
  if (!title) {
    return { ok: false, code: 'forum_title', message: 'Başlık gerekli.' };
  }
  if (title.length > FORUM_TITLE_MAX) {
    return { ok: false, code: 'forum_title', message: 'Başlık en fazla 120 karakter olabilir.' };
  }
  return { ok: true, title };
}

export function prepareForumBody(value: string | null | undefined): { ok: true; body: string } | { ok: false; code: string; message: string } {
  const body = value?.trim() ?? '';
  if (!body) {
    return { ok: false, code: 'forum_body', message: 'Metin boş bırakılamaz.' };
  }
  if (body.length > FORUM_BODY_MAX) {
    return { ok: false, code: 'forum_body', message: 'Metin en fazla 4000 karakter olabilir.' };
  }
  return { ok: true, body };
}
