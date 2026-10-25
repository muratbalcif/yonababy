export const FORUM_EDITORIAL_ACCOUNTS = [
  { id: 'f0ed0001-0000-4000-8000-000000000001', nickname: 'Yonababy Editör', role: 'editor' },
  { id: 'f0ed0001-0000-4000-8000-000000000002', nickname: 'Yonababy Rehber', role: 'guide' },
  { id: 'f0ed0001-0000-4000-8000-000000000003', nickname: 'Yonababy Ekibi', role: 'team' },
] as const;

export type ForumEditorialRole = (typeof FORUM_EDITORIAL_ACCOUNTS)[number]['role'];

export function editorialNicknameKey(nickname: string) {
  return nickname.toLocaleLowerCase('tr-TR');
}

export function isEditorialUser(userId: string) {
  return FORUM_EDITORIAL_ACCOUNTS.some((account) => account.id === userId);
}

export function editorialAccount(role: ForumEditorialRole) {
  const account = FORUM_EDITORIAL_ACCOUNTS.find((item) => item.role === role);
  if (!account) {
    throw new Error('Editoryal hesap yok.');
  }
  return account;
}
