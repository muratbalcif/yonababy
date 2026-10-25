export const closePregnancyCopy = {
  open: 'Gebeliği kapat',
  title: 'Bu gebelik kaydı kapatılsın mı?',
  body: 'Kayıt silinmez ve yeniden açılmaz. Neden sorulmaz. Yeni bir gebelik ayrı kayıt olur.',
  confirm: 'Gebeliği kapat',
  cancel: 'Vazgeç',
  pending: 'Kapatılıyor…',
  success: 'Gebelik kaydı kapatıldı.',
  offline: 'Bağlantı yok. Gebelik kaydı açık kaldı.',
} as const;

export function shouldSendClose(input: { confirmed: boolean; pending: boolean }): boolean {
  return input.confirmed && !input.pending;
}

export function closeFailureMessage(status: number | null, serverMessage: string): string {
  if (status === null) {
    return closePregnancyCopy.offline;
  }
  return serverMessage;
}
