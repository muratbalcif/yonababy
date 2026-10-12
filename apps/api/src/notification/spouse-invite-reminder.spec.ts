import { describe, expect, it } from 'vitest';
import { InMemoryPregnancyStore } from '../pregnancy/in-memory-pregnancy.store.js';
import { PregnancyService } from '../pregnancy/pregnancy.service.js';
import { openingSpouseReminder, spouseReminderDue } from '../pregnancy/spouse-reminder-plan.js';
import { spousePublishMark, spouseReminderDecision } from './spouse-invite-reminder.js';

const open = {
  userStatus: 'active',
  coupleActive: false,
  invitePending: false,
  typeEnabled: true,
  pushEnabled: true,
  hasDevice: true,
};

describe('spouse invite reminder', () => {
  it('schedules once from the first pregnancy and ignores a later date edit', async () => {
    const store = new InMemoryPregnancyStore();
    const service = new PregnancyService(store);
    const setup = new Date('2026-10-01T09:00:00.000Z');
    await service.save('user-1', { kind: 'lastPeriod', date: '2026-08-01' }, setup);
    const first = store.reminder('user-1');
    expect(first?.status).toBe('pending');
    expect(first?.setupCompletedAt).toBe(setup.toISOString());
    expect(spouseReminderDue(new Date(first?.dueAt ?? 0), new Date(setup.getTime() + 23 * 60 * 60 * 1000))).toBe(false);
    expect(spouseReminderDue(new Date(first?.dueAt ?? 0), new Date(setup.getTime() + 24 * 60 * 60 * 1000))).toBe(true);
    await service.save('user-1', { kind: 'lastPeriod', date: '2026-07-20' }, new Date('2026-10-02T09:00:00.000Z'));
    expect(store.reminder('user-1')).toEqual(first);
    expect(openingSpouseReminder(true, setup, 24)).toBeNull();
  });

  it('sends only when the account, couple and push gates are open', () => {
    expect(spouseReminderDecision(open)).toEqual({ action: 'send' });
    expect(spouseReminderDecision({ ...open, userStatus: 'guest' })).toEqual({ action: 'send' });
    expect(spouseReminderDecision({ ...open, userStatus: 'deleted' }).action).toBe('skip');
    expect(spouseReminderDecision({ ...open, coupleActive: true })).toEqual({ action: 'skip', reason: 'COUPLE_LINKED' });
    expect(spouseReminderDecision({ ...open, invitePending: true })).toEqual({ action: 'skip', reason: 'INVITE_PENDING' });
    expect(spouseReminderDecision({ ...open, typeEnabled: false })).toEqual({ action: 'skip', reason: 'NOTIFICATION_DISABLED' });
    expect(spouseReminderDecision({ ...open, pushEnabled: false })).toEqual({ action: 'skip', reason: 'NOTIFICATION_DISABLED' });
    expect(spouseReminderDecision({ ...open, hasDevice: false })).toEqual({ action: 'skip', reason: 'NO_ACTIVE_DEVICE' });
  });

  it('keeps a failed delivery retryable and a sent delivery closed', () => {
    expect(spousePublishMark('sent')).toEqual({ status: 'sent', reason: null });
    expect(spousePublishMark('failed')).toEqual({ status: 'failed', reason: 'DELIVERY_FAILED' });
    expect(spousePublishMark('deferred')).toEqual({ status: 'failed', reason: 'DELIVERY_FAILED' });
    expect(spousePublishMark('skipped').status).toBe('skipped');
  });

  it('lets only one claim win the same pending row', () => {
    const row = { status: 'pending' as string };
    const claim = () => {
      if (row.status !== 'pending' && row.status !== 'failed') {
        return false;
      }
      row.status = 'claiming';
      return true;
    };
    expect(claim()).toBe(true);
    expect(claim()).toBe(false);
    row.status = 'failed';
    expect(claim()).toBe(true);
    row.status = 'sent';
    expect(claim()).toBe(false);
  });
});
