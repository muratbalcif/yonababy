import { createHash, createHmac } from 'node:crypto';
import { StorageNotConfigured, type ObjectStorage, type StoredObject } from './object-storage.js';

export type R2Config = { accountId: string; bucket: string; accessKeyId: string; secretAccessKey: string };

export function readR2Config(env: NodeJS.ProcessEnv): R2Config | null {
  const accountId = env.R2_ACCOUNT_ID?.trim() ?? '';
  const bucket = env.R2_BUCKET?.trim() ?? '';
  const accessKeyId = env.R2_ACCESS_KEY_ID?.trim() ?? '';
  const secretAccessKey = env.R2_SECRET_ACCESS_KEY?.trim() ?? '';
  if (![accountId, bucket, accessKeyId, secretAccessKey].every(Boolean)) return null;
  if (!/^[a-f0-9]{32}$/i.test(accountId) || !/^[a-z0-9][a-z0-9.-]{1,61}[a-z0-9]$/.test(bucket)) {
    throw new Error('Invalid R2 account or bucket configuration');
  }
  return { accountId, bucket, accessKeyId, secretAccessKey };
}

const hash = (value: string | Uint8Array) => createHash('sha256').update(value).digest('hex');
const hmac = (key: Buffer | string, value: string) => createHmac('sha256', key).update(value).digest();
const encode = (value: string) => encodeURIComponent(value).replace(/[!'()*]/g, (char) => '%' + char.charCodeAt(0).toString(16).toUpperCase());

export class R2ObjectStorage implements ObjectStorage {
  private readonly host: string;
  constructor(private readonly config: R2Config, private readonly request: typeof fetch = fetch) {
    this.host = `${config.accountId}.r2.cloudflarestorage.com`;
  }

  private path(key: string): string {
    if (!/^users\/[a-f0-9-]+\/journal\/[a-f0-9-]+\/[a-f0-9-]+\.(jpg|png|webp)$/.test(key)) {
      throw new Error('Invalid journal storage key');
    }
    return '/' + encode(this.config.bucket) + '/' + key.split('/').map(encode).join('/');
  }

  private signature(date: string, canonicalRequest: string): string {
    const day = date.slice(0, 8);
    const scope = `${day}/auto/s3/aws4_request`;
    const stringToSign = `AWS4-HMAC-SHA256\n${date}\n${scope}\n${hash(canonicalRequest)}`;
    const kDate = hmac('AWS4' + this.config.secretAccessKey, day);
    const kRegion = hmac(kDate, 'auto');
    const kService = hmac(kRegion, 's3');
    return createHmac('sha256', hmac(kService, 'aws4_request')).update(stringToSign).digest('hex');
  }

  private async send(method: 'PUT' | 'GET' | 'DELETE', key: string, body?: Uint8Array, mimeType?: string): Promise<Response> {
    const date = new Date().toISOString().replace(/[:-]|\.\d{3}/g, '');
    const path = this.path(key);
    const payloadHash = hash(body ?? new Uint8Array());
    const headers: Record<string, string> = { host: this.host, 'x-amz-content-sha256': payloadHash, 'x-amz-date': date };
    if (mimeType) headers['content-type'] = mimeType;
    const signedHeaders = Object.keys(headers).sort().join(';');
    const canonicalHeaders = Object.keys(headers).sort().map((name) => `${name}:${headers[name]}\n`).join('');
    const canonical = `${method}\n${path}\n\n${canonicalHeaders}\n${signedHeaders}\n${payloadHash}`;
    const scope = `${date.slice(0, 8)}/auto/s3/aws4_request`;
    const authorization = `AWS4-HMAC-SHA256 Credential=${this.config.accessKeyId}/${scope}, SignedHeaders=${signedHeaders}, Signature=${this.signature(date, canonical)}`;
    const response = await this.request(`https://${this.host}${path}`, {
      method,
      headers: { ...headers, authorization },
      body: body ? Buffer.from(body) : undefined,
      signal: AbortSignal.timeout(30000),
    });
    if (!response.ok && !(method === 'GET' && response.status === 404)) {
      throw new Error(`R2 ${method} failed (HTTP ${response.status})`);
    }
    return response;
  }

  async put(object: StoredObject): Promise<void> {
    await this.send('PUT', object.storageKey, object.body, object.mimeType);
  }

  async delete(key: string): Promise<void> {
    await this.send('DELETE', key);
  }

  async read(key: string): Promise<Uint8Array | null> {
    const response = await this.send('GET', key);
    return response.status === 404 ? null : new Uint8Array(await response.arrayBuffer());
  }

  async createSignedUrl(key: string, expiresInSeconds: number): Promise<string> {
    if (!Number.isInteger(expiresInSeconds) || expiresInSeconds < 1 || expiresInSeconds > 3600) {
      throw new Error('Invalid signed URL TTL');
    }
    const date = new Date().toISOString().replace(/[:-]|\.\d{3}/g, '');
    const scope = `${date.slice(0, 8)}/auto/s3/aws4_request`;
    const params: Record<string, string> = {
      'X-Amz-Algorithm': 'AWS4-HMAC-SHA256',
      'X-Amz-Credential': `${this.config.accessKeyId}/${scope}`,
      'X-Amz-Date': date,
      'X-Amz-Expires': String(expiresInSeconds),
      'X-Amz-SignedHeaders': 'host',
    };
    const query = Object.keys(params).sort().map((key) => `${encode(key)}=${encode(params[key])}`).join('&');
    const path = this.path(key);
    const canonical = `GET\n${path}\n${query}\nhost:${this.host}\n\nhost\nUNSIGNED-PAYLOAD`;
    return `https://${this.host}${path}?${query}&X-Amz-Signature=${this.signature(date, canonical)}`;
  }
}
