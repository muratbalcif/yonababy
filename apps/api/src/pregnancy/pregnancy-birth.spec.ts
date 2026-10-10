import { describe, expect, it } from 'vitest';
import { InMemoryPregnancyStore } from './in-memory-pregnancy.store.js';
import { PregnancyService } from './pregnancy.service.js';

const now = new Date('2026-10-10T09:00:00+03:00');

async function started(userId = 'ada'): Promise<{ service: PregnancyService; store: InMemoryPregnancyStore }> {
  const store = new InMemoryPregnancyStore();
  const service = new PregnancyService(store);
  await service.save(userId, { kind: 'lastPeriod', date: '2026-07-01' }, now);
  return { service, store };
}

describe('pregnancy birth', () => {
  it('rejects a future birth date and a date before the pregnancy start', async () => {
    const { service } = await started();
    await expect(service.recordBirth('ada', { birthDate: '2026-10-11' }, now)).rejects.toMatchObject({
      status: 400,
      response: { message: 'Doğum tarihi bugünden sonra olamaz.' },
    });
    await expect(service.recordBirth('ada', { birthDate: '2026-06-01' }, now)).rejects.toMatchObject({
      status: 400,
      response: { message: 'Doğum tarihi gebelik başlangıcından önce olamaz.' },
    });
    await expect(service.recordBirth('ada', { birthDate: '2026-02-31' }, now)).rejects.toMatchObject({ status: 400 });
  });

  it('stores birth on the same row and reloads it without an active week', async () => {
    const { service, store } = await started();
    const id = store.rows[0]?.id;
    const saved = await service.recordBirth('ada', { birthDate: '2026-10-10', babyName: 'Ada' }, now);
    expect(saved).toMatchObject({ status: 'born', birthDate: '2026-10-10', babyName: 'Ada', week: null, day: null });
    expect(store.rows).toHaveLength(1);
    expect(store.rows[0]?.id).toBe(id);
    expect(await service.read('ada', now)).toMatchObject({ status: 'born', birthDate: '2026-10-10', week: null });
  });

  it('returns the same birth on a repeated request and does not open a second row', async () => {
    const { service, store } = await started();
    await service.recordBirth('ada', { birthDate: '2026-10-10', babyName: 'Ada' }, now);
    const again = await service.recordBirth('ada', { birthDate: '2026-10-10', babyName: 'Ada' }, now);
    expect(again.birthDate).toBe('2026-10-10');
    expect(store.rows).toHaveLength(1);
    await expect(service.recordBirth('ada', { birthDate: '2026-10-09', babyName: 'Ada' }, now)).rejects.toMatchObject({
      status: 409,
    });
    expect(store.rows[0]?.birthDate).toBe('2026-10-10');
  });

  it('keeps a guest birth on that user and leaves another account unchanged', async () => {
    const { service } = await started('guest');
    await startedMember(service);
    await service.recordBirth('guest', { birthDate: '2026-10-10', babyName: 'Ada' }, now);
    expect(await service.read('guest', now)).toMatchObject({ status: 'born' });
    expect(await service.read('member', now)).toMatchObject({ status: 'active' });
    await expect(service.recordBirth('member', { birthDate: '2026-10-11' }, now)).rejects.toMatchObject({ status: 400 });
  });

  it('corrects a wrong birth and can undo only that birth', async () => {
    const { service, store } = await started();
    await service.recordBirth('ada', { birthDate: '2026-10-10', babyName: 'Ada' }, now);
    const corrected = await service.correctBirth('ada', { birthDate: '2026-10-09', babyName: 'Ada' }, now);
    expect(corrected).toMatchObject({ status: 'born', birthDate: '2026-10-09', week: null });
    expect(store.rows).toHaveLength(1);
    const restored = await service.undoBirth('ada', now);
    expect(restored.status).toBe('active');
    expect(restored.week).not.toBeNull();
    expect(store.rows[0]?.birthDate).toBeNull();
    expect(await service.read('ada', now)).toMatchObject({ status: 'active' });
    await expect(service.undoBirth('ada', now)).rejects.toMatchObject({ status: 404 });
  });

  it('does not reopen a close that has no birth date', async () => {
    const { service } = await started();
    await service.close('ada');
    expect(await service.read('ada', now)).toBeNull();
    await expect(service.undoBirth('ada', now)).rejects.toMatchObject({ status: 404 });
    const born = await service.recordBirth('ada', { birthDate: '2026-10-10', babyName: 'Ada' }, now);
    expect(born.status).toBe('born');
  });
});

async function startedMember(service: PregnancyService) {
  await service.save('member', { kind: 'lastPeriod', date: '2026-07-01' }, now);
}
