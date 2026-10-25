import { describe, expect, it } from 'vitest';
import { InMemoryIdentityStore } from './in-memory-identity.store.js';

describe('account deletion audit', () => {
  it('keeps one open request and records cancel', async () => {
    const store = new InMemoryIdentityStore();
    const userId = '11111111-1111-4111-8111-111111111111';
    const created = await store.createDeletionRequest(userId);
    const open = await store.findOpenDeletionRequest(userId);

    expect(open?.id).toBe(created.id);

    await store.cancelDeletionRequest(created.id);

    expect(store.audits.map((item) => item.action)).toEqual([
      'account_deletion_requested',
      'account_deletion_cancelled',
    ]);
    expect(await store.findOpenDeletionRequest(userId)).toBeNull();
  });
});
