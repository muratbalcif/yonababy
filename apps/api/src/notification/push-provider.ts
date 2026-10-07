export type PushMessage = {
  title: string;
  body: string;
  link: string;
  type: string;
  notificationId: string;
  referenceId: string;
};

export type PushDelivery = {
  token: string;
  ok: boolean;
  invalid: boolean;
  id: string | null;
  errorCode: string | null;
  error: string | null;
};

export interface PushProvider {
  send(tokens: string[], message: PushMessage): Promise<PushDelivery[]>;
}

export const PUSH_PROVIDER = Symbol('PUSH_PROVIDER');
