import { describe, expect, it } from 'vitest';
import { InMemoryPregnancyStore } from './in-memory-pregnancy.store.js';
import { PregnancyService } from './pregnancy.service.js';

const flags = { growth: true, spirit: true, care: true, journal: false };

describe('spirit theme preference', () => {
  it('stores an active theme for a guest and keeps it when the other flags are saved', async () => {
    const store = new InMemoryPregnancyStore();
    store.activeThemes.add('huzur');
    const service = new PregnancyService(store);
    const saved = await service.savePreferences('guest', { ...flags, spiritTheme: 'huzur' });
    expect(saved.spiritTheme).toBe('huzur');
    const again = await service.savePreferences('guest', flags);
    expect(again.spiritTheme).toBe('huzur');
    const cleared = await service.savePreferences('guest', { ...flags, spiritTheme: null });
    expect(cleared.spiritTheme).toBeNull();
  });

  it('rejects an unknown or inactive theme', async () => {
    const store = new InMemoryPregnancyStore();
    store.activeThemes.add('huzur');
    const service = new PregnancyService(store);
    await expect(service.savePreferences('guest', { ...flags, spiritTheme: 'foo' })).rejects.toMatchObject({ status: 400 });
    await expect(service.savePreferences('guest', { ...flags, spiritTheme: 'sukur' })).rejects.toMatchObject({ status: 400 });
    await expect(service.savePreferences('guest', { ...flags, spiritTheme: 'Bad' })).rejects.toMatchObject({ status: 400 });
  });
});
