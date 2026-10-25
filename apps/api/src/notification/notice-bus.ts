type PasswordHook = (userId: string) => Promise<void>;

let passwordHook: PasswordHook | null = null;

export function setPasswordNotice(next: PasswordHook | null): void {
  passwordHook = next;
}

export function notifyPasswordChanged(userId: string): void {
  void passwordHook?.(userId).catch(() => undefined);
}
