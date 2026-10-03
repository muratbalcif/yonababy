import { useEffect, useRef, useState } from 'react';
import type { WeekTiming } from '@yonababy/shared';
import { loadWeekBundle } from './week-content';
import {
  displayedWeekSize,
  sizeStateAfterLoad,
  type WeekSizeState,
} from './week-size';
import {
  canRetryWeek,
  openWeek,
  retryWeek,
  settleWeek,
  type WeekNoteState,
} from './week-view';

const knownWeekSizeImages = new Set<string>();

export function useWeekDetails(userId: string | null, week: number | null, timing: WeekTiming) {
  const [note, setNote] = useState<WeekNoteState | null>(null);
  const [size, setSize] = useState<WeekSizeState | null>(null);
  const [attempt, setAttempt] = useState(0);
  const requestRef = useRef({ generation: 0, week: -1 });
  const retryLock = useRef(false);

  useEffect(() => {
    if (note?.phase !== 'loading') {
      retryLock.current = false;
    }
  }, [note]);

  useEffect(() => {
    if (week === null || !userId) {
      return;
    }
    let active = true;
    const continuing = requestRef.current.week === week;
    const generation = continuing
      ? requestRef.current.generation
      : requestRef.current.generation + 1;
    if (!continuing) {
      requestRef.current = { generation, week };
    }
    void (async () => {
      const loaded = await loadWeekBundle(userId, week);
      if (!active || requestRef.current.generation !== generation || requestRef.current.week !== week) {
        return;
      }
      setNote((current) =>
        settleWeek(
          current?.week === week ? { ...current, generation } : { ...openWeek(week), generation },
          generation,
          week,
          loaded.note,
        ),
      );
      setSize((current) =>
        sizeStateAfterLoad(current, week, generation, {
          timing,
          view: loaded.size,
          failed: loaded.note.type !== 'success',
          knownImages: knownWeekSizeImages,
        }),
      );
    })();
    return () => {
      active = false;
    };
  }, [attempt, timing, userId, week]);

  function retry() {
    if (week === null || retryLock.current || !note || note.week !== week || !canRetryWeek(note)) {
      return;
    }
    const next = retryWeek(note);
    if (next === note) {
      return;
    }
    retryLock.current = true;
    requestRef.current = { generation: next.generation, week: next.week };
    setNote(next);
    setAttempt((value) => value + 1);
  }

  const visibleNote = week === null ? null : note?.week === week ? note : openWeek(week);
  const visibleSize = week === null
    ? displayedWeekSize(null, 0, 'unknown')
    : displayedWeekSize(size, week, timing);
  return { note: visibleNote, retry, size: visibleSize };
}
