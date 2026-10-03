import { describe, expect, it } from 'vitest';
import { singleFlight } from './refresh-singleflight';

describe('singleFlight', () => {
  it('runs one refresh while overlapping callers wait for the same result', async () => {
    const slot: { current: Promise<string> | null } = { current: null };
    let started = 0;
    const start = () => {
      started += 1;
      return Promise.resolve('rotated');
    };
    const [first, second] = await Promise.all([
      singleFlight(slot, start),
      singleFlight(slot, start),
    ]);
    expect(started).toBe(1);
    expect(first).toBe('rotated');
    expect(second).toBe('rotated');
    const third = await singleFlight(slot, start);
    expect(started).toBe(2);
    expect(third).toBe('rotated');
  });
});
