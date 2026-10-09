import { UnconfiguredEmailSender, type EmailSender, type PasswordResetMessage } from './email-sender.js';

export type CloudflareEmailConfig = {
  accountId: string;
  apiToken: string;
  from: string;
};

export type CloudflareEmailKind =
  | 'delivered'
  | 'queued'
  | 'bounce'
  | 'rejected'
  | 'unauthorized'
  | 'rate_limit'
  | 'server'
  | 'timeout'
  | 'network';

export type CloudflareEmailResult = {
  accepted: boolean;
  kind: CloudflareEmailKind;
};

export class CloudflareEmailError extends Error {
  constructor(readonly kind: CloudflareEmailKind) {
    super('cloudflare email failed');
    this.name = 'CloudflareEmailError';
  }
}

type OutboundMail = {
  to: string;
  subject: string;
  text: string;
  html: string;
};

type CloudflareBody = {
  success?: boolean;
  result?: {
    delivered?: string[];
    queued?: string[];
    permanent_bounces?: string[];
  } | null;
};

const TIMEOUT_MS = 10_000;

export function cloudflareEmailConfig(source: {
  nodeEnv: string;
  enabled: boolean;
  accountId: string;
  apiToken: string;
  from: string;
}): CloudflareEmailConfig | null {
  if (source.nodeEnv === 'test' || !source.enabled) {
    return null;
  }
  if (!source.accountId || !source.apiToken || !source.from) {
    if (source.nodeEnv === 'production') {
      throw new Error(
        'CLOUDFLARE_ACCOUNT_ID, CLOUDFLARE_EMAIL_API_TOKEN and CLOUDFLARE_EMAIL_FROM are required when CLOUDFLARE_EMAIL_ENABLED is true',
      );
    }
    return null;
  }
  return { accountId: source.accountId, apiToken: source.apiToken, from: source.from };
}

export function emailSenderFromConfig(source: {
  nodeEnv: string;
  enabled: boolean;
  accountId: string;
  apiToken: string;
  from: string;
}): EmailSender {
  const config = cloudflareEmailConfig(source);
  return config ? new CloudflareEmailSender(config) : new UnconfiguredEmailSender();
}

export class CloudflareEmailSender implements EmailSender {
  readonly configured = true;

  constructor(
    private readonly config: CloudflareEmailConfig,
    private readonly fetchImpl: typeof fetch = fetch,
  ) {}

  async sendPasswordReset(message: PasswordResetMessage): Promise<void> {
    const result = await sendCloudflareEmail(
      this.config,
      {
        to: message.to,
        subject: 'Yonababy parola sıfırlama',
        text: `Parola sıfırlama kodun:\n\n${message.token}\n\nBu kod tek kullanımlıktır. Kodu kimseyle paylaşma.`,
        html: `<p>Parola sıfırlama kodun:</p><p>${escapeHtml(message.token)}</p><p>Bu kod tek kullanımlıktır. Kodu kimseyle paylaşma.</p>`,
      },
      this.fetchImpl,
    );
    if (!result.accepted) {
      throw new CloudflareEmailError(result.kind);
    }
  }

  async sendInvite(message: { to: string; token: string; note: string | null; inviterName: string }): Promise<boolean> {
    const text = inviteMailText(message);
    const result = await sendCloudflareEmail(
      this.config,
      {
        to: message.to,
        subject: 'Yonababy eş daveti',
        text,
        html: `<p>${escapeHtml(text).replaceAll('\n', '<br>')}</p>`,
      },
      this.fetchImpl,
    );
    return result.accepted;
  }
}

export const PLAY_STORE_URL = 'https://play.google.com/store/apps/details?id=com.yonababy.app';

export function inviteMailText(message: { token: string; note: string | null; inviterName: string }): string {
  const name = message.inviterName.trim() || 'Bir yonababy kullanıcısı';
  const note = message.note?.trim() ? `\nNot: ${message.note.trim()}\n` : '\n';
  return `${name} seni Yonababy eş paylaşımına davet etti.${note}Uygulamayı Google Play'den indir:\n${PLAY_STORE_URL}\n\nDavet kodun:\n\n${message.token}\n\nUygulamada Davet kodu alanına bu kodu yaz. Kod 7 gün geçerlidir.`;
}

export async function sendCloudflareEmail(
  config: CloudflareEmailConfig,
  message: OutboundMail,
  fetchImpl: typeof fetch = fetch,
): Promise<CloudflareEmailResult> {
  const url = `https://api.cloudflare.com/client/v4/accounts/${encodeURIComponent(config.accountId)}/email/sending/send`;
  let response: Response;
  try {
    response = await fetchImpl(url, {
      method: 'POST',
      headers: {
        Authorization: `Bearer ${config.apiToken}`,
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({
        to: message.to,
        from: config.from,
        subject: message.subject,
        html: message.html,
        text: message.text,
      }),
      signal: AbortSignal.timeout(TIMEOUT_MS),
    });
  } catch (error) {
    const name = error instanceof Error ? error.name : '';
    return { accepted: false, kind: name === 'TimeoutError' || name === 'AbortError' ? 'timeout' : 'network' };
  }
  if (response.status === 429) {
    return { accepted: false, kind: 'rate_limit' };
  }
  if (response.status === 401 || response.status === 403) {
    return { accepted: false, kind: 'unauthorized' };
  }
  if (response.status >= 500) {
    return { accepted: false, kind: 'server' };
  }
  let body: CloudflareBody = {};
  try {
    body = (await response.json()) as CloudflareBody;
  } catch {
    return { accepted: false, kind: 'rejected' };
  }
  if (!response.ok || body.success !== true) {
    return { accepted: false, kind: 'rejected' };
  }
  return disposition(message.to, body.result);
}

function disposition(
  to: string,
  result: CloudflareBody['result'],
): CloudflareEmailResult {
  const address = to.toLowerCase();
  const has = (values: string[] | undefined) => values?.some((item) => item.toLowerCase() === address) ?? false;
  if (has(result?.permanent_bounces)) {
    return { accepted: false, kind: 'bounce' };
  }
  if (has(result?.delivered)) {
    return { accepted: true, kind: 'delivered' };
  }
  if (has(result?.queued)) {
    return { accepted: true, kind: 'queued' };
  }
  return { accepted: false, kind: 'rejected' };
}

function escapeHtml(value: string): string {
  return value
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;');
}
