import { describe, expect, it, vi } from 'vitest';
import {
  CloudflareEmailError,
  CloudflareEmailSender,
  emailSenderFromConfig,
  inviteMailText,
  sendCloudflareEmail,
} from './cloudflare-email-sender.js';

const config = {
  accountId: 'account-1',
  apiToken: 'cf-token-secret',
  from: 'noreply@yonababy.com',
};

function capture(response: Response) {
  const calls: Array<{ url: string; authorization: string; contentType: string; body: string }> = [];
  const fetchImpl: typeof fetch = async (url, init) => {
    calls.push({
      url: String(url),
      authorization: new Headers(init?.headers).get('authorization') ?? '',
      contentType: new Headers(init?.headers).get('content-type') ?? '',
      body: String(init?.body),
    });
    return response;
  };
  return { calls, fetchImpl };
}

describe('cloudflare email', () => {
  it('posts to the account send endpoint with the bearer token', async () => {
    const { calls, fetchImpl } = capture(ok({ delivered: ['partner@example.com'], queued: [], permanent_bounces: [] }));
    const result = await sendCloudflareEmail(
      config,
      { to: 'partner@example.com', subject: 'Yonababy', html: '<p>Merhaba</p>', text: 'Merhaba' },
      fetchImpl,
    );
    expect(result).toEqual({ accepted: true, kind: 'delivered' });
    expect(calls[0]?.url).toBe('https://api.cloudflare.com/client/v4/accounts/account-1/email/sending/send');
    expect(calls[0]?.authorization).toBe('Bearer cf-token-secret');
    expect(calls[0]?.contentType).toBe('application/json');
    const body = JSON.parse(calls[0]?.body ?? '{}') as Record<string, string>;
    expect(body.to).toBe('partner@example.com');
    expect(body.from).toBe('noreply@yonababy.com');
    expect(body.subject).toBe('Yonababy');
    expect(body.html).toBe('<p>Merhaba</p>');
    expect(body.text).toBe('Merhaba');
  });

  it('accepts a queued recipient without treating it as a bounce', async () => {
    const { fetchImpl } = capture(ok({ delivered: [], queued: ['partner@example.com'], permanent_bounces: [] }));
    const result = await sendCloudflareEmail(config, mail(), fetchImpl);
    expect(result).toEqual({ accepted: true, kind: 'queued' });
  });

  it('rejects a permanent bounce and a failed Cloudflare body', async () => {
    const bounce = capture(ok({ delivered: [], queued: [], permanent_bounces: ['partner@example.com'] }));
    expect((await sendCloudflareEmail(config, mail(), bounce.fetchImpl)).kind).toBe('bounce');
    const failed = capture(new Response(JSON.stringify({ success: false, errors: [{ code: 10001 }], result: null }), { status: 400 }));
    expect((await sendCloudflareEmail(config, mail(), failed.fetchImpl)).kind).toBe('rejected');
  });

  it('classifies rate limit, server failure and timeout without leaking secrets', async () => {
    const limited = capture(new Response(null, { status: 429 }));
    expect((await sendCloudflareEmail(config, mail(), limited.fetchImpl)).kind).toBe('rate_limit');
    const server = capture(new Response(null, { status: 503 }));
    expect((await sendCloudflareEmail(config, mail(), server.fetchImpl)).kind).toBe('server');
    const timedOut = new Error('The operation was aborted');
    timedOut.name = 'TimeoutError';
    const result = await sendCloudflareEmail(config, mail(), async () => {
      throw timedOut;
    });
    expect(result.kind).toBe('timeout');
    const network = await sendCloudflareEmail(config, mail(), async () => {
      throw new TypeError('fetch failed');
    });
    expect(network.kind).toBe('network');
    const sender = new CloudflareEmailSender(config, async () => new Response(null, { status: 401 }));
    const error = await sender.sendPasswordReset({ to: 'partner@example.com', token: 'reset-secret' }).catch((caught: unknown) => caught);
    expect(error).toBeInstanceOf(CloudflareEmailError);
    expect(String(error)).not.toContain('cf-token-secret');
    expect(String(error)).not.toContain('reset-secret');
    expect(String(error)).not.toContain('partner@example.com');
  });

  it('keeps the invite code and the seven day notice in the message', async () => {
    const { calls, fetchImpl } = capture(ok({ delivered: ['partner@example.com'], queued: [], permanent_bounces: [] }));
    const sender = new CloudflareEmailSender(config, fetchImpl);
    await expect(sender.sendInvite({
      to: 'partner@example.com',
      token: 'invite-secret',
      note: 'Birlikte bakalım',
      inviterName: 'Ayşe',
    })).resolves.toBe(true);
    const body = JSON.parse(calls[0]?.body ?? '{}') as { text: string; html: string; subject: string };
    expect(body.subject).toBe('Yonababy eş daveti');
    expect(body.text).toBe(inviteMailText({
      token: 'invite-secret',
      note: 'Birlikte bakalım',
      inviterName: 'Ayşe',
    }));
    expect(body.text).toContain('Kod 7 gün geçerlidir.');
    expect(body.text).toContain('https://play.google.com/store/apps/details?id=com.yonababy.app');
    expect(body.html).toContain('invite-secret');
    expect(body.html).toContain('https://play.google.com/store/apps/details?id=com.yonababy.app');
  });

  it('stays unconfigured unless sending is enabled with every setting', () => {
    const warn = vi.spyOn(console, 'warn').mockImplementation(() => undefined);
    const log = vi.spyOn(console, 'log').mockImplementation(() => undefined);
    expect(emailSenderFromConfig(settings({ enabled: false })).configured).toBe(false);
    expect(emailSenderFromConfig(settings({ nodeEnv: 'test', enabled: true })).configured).toBe(false);
    expect(emailSenderFromConfig(settings({ nodeEnv: 'development', apiToken: '' })).configured).toBe(false);
    expect(() => emailSenderFromConfig(settings({ nodeEnv: 'production', apiToken: '' }))).toThrow(
      'CLOUDFLARE_EMAIL_API_TOKEN',
    );
    expect(warn.mock.calls.join(' ')).not.toContain('cf-token-secret');
    expect(log.mock.calls.join(' ')).not.toContain('cf-token-secret');
    warn.mockRestore();
    log.mockRestore();
  });
});

function mail() {
  return { to: 'partner@example.com', subject: 'Yonababy', html: '<p>Merhaba</p>', text: 'Merhaba' };
}

function ok(result: { delivered: string[]; queued: string[]; permanent_bounces: string[] }) {
  return new Response(JSON.stringify({ success: true, errors: [], messages: [], result }), { status: 200 });
}

function settings(overrides: Partial<{ nodeEnv: string; enabled: boolean; accountId: string; apiToken: string; from: string }>) {
  return {
    nodeEnv: 'development',
    enabled: true,
    accountId: 'account-1',
    apiToken: 'cf-token-secret',
    from: 'noreply@yonababy.com',
    ...overrides,
  };
}
