export function singleFlight<T>(
  slot: { current: Promise<T> | null },
  start: () => Promise<T>,
): Promise<T> {
  if (slot.current) {
    return slot.current;
  }
  const pending = start().finally(() => {
    if (slot.current === pending) {
      slot.current = null;
    }
  });
  slot.current = pending;
  return pending;
}
