export const noticeTypeLabels: Record<string, string> = {
  DAILY_CONTENT: 'Günlük içerik',
  WEEKLY_PREGNANCY: 'Haftalık gebelik',
  SPIRITUAL: 'Manevi yolculuk',
  CARE: 'Bakım',
  FORUM_REPLY: 'Forum cevapları',
  FORUM_MENTION: 'Bahsetmeler',
  FORUM_FOLLOWING: 'Takip edilen konular',
  FORUM_LIKE: 'Beğeniler',
  SUBSCRIPTION: 'Abonelik',
  SYSTEM: 'Sistem',
  SECURITY: 'Güvenlik',
  ACCOUNT: 'Hesap',
  SPOUSE_INVITE_REMINDER: 'Eş hatırlatması',
};

export const noticeTypes = Object.keys(noticeTypeLabels);

export const sourceLabels: Record<string, string> = {
  SYSTEM: 'Sistem',
  USER_EVENT: 'Kullanıcı olayı',
  ADMIN: 'Yönetici',
};
