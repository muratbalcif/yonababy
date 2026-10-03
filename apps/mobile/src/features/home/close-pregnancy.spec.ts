import { homePregnancyCopy } from '@yonababy/shared';
import { describe, expect, it } from 'vitest';
import { sessionDestination } from '../identity/identity-rules';
import { closeFailureMessage, closePregnancyCopy, shouldSendClose } from './close-pregnancy';

describe('close pregnancy', () => {
  it('does not send a close request before confirmation', () => {
    expect(shouldSendClose({ confirmed: false, pending: false })).toBe(false);
    expect(shouldSendClose({ confirmed: true, pending: true })).toBe(false);
    expect(shouldSendClose({ confirmed: true, pending: false })).toBe(true);
    expect(closePregnancyCopy.body).toContain('Neden sorulmaz');
  });

  it('keeps the open record when the network fails', () => {
    expect(closeFailureMessage(null, 'kapandı')).toBe(closePregnancyCopy.offline);
    expect(closeFailureMessage(404, 'Aktif gebelik yok.')).toBe('Aktif gebelik yok.');
  });

  it('returns a guest without an active pregnancy to date entry and keeps a registered home', () => {
    expect(homePregnancyCopy(null).title).toBe('Tarihini eklediğinde');
    expect(sessionDestination('ready', { role: 'guest', onboarded: false })).toBe('onboarding');
    expect(sessionDestination('ready', { role: 'active', onboarded: true })).toBe('home');
  });
});
