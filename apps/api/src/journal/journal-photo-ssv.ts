import { createPublicKey, verify, type KeyObject } from 'node:crypto';

export type SsvQuery = {
  payload: string;
  signature: string;
  keyId: string;
  customData: string;
  userId: string;
  transactionId: string;
};

export function readSsvQuery(query: string): SsvQuery | null {
  const marker = '&signature=';
  const index = query.indexOf(marker);
  if (index < 1) {
    return null;
  }
  const payload = query.slice(0, index);
  const rest = new URLSearchParams(query.slice(index + 1));
  const signature = rest.get('signature');
  const keyId = rest.get('key_id');
  const fields = new URLSearchParams(payload);
  const customData = fields.get('custom_data');
  const userId = fields.get('user_id');
  const transactionId = fields.get('transaction_id');
  if (!signature || !keyId || !customData || !userId || !transactionId) {
    return null;
  }
  return { payload, signature, keyId, customData, userId, transactionId };
}

export function verifyAdmobSignature(payload: string, signature: string, key: KeyObject): boolean {
  const body = Buffer.from(payload);
  const url = Buffer.from(signature, 'base64url');
  if (url.length > 0 && verify('sha256', body, key, url)) {
    return true;
  }
  const plain = Buffer.from(signature, 'base64');
  return plain.length > 0 && verify('sha256', body, key, plain);
}

export function admobPublicKey(pem: string): KeyObject {
  return createPublicKey(pem);
}
