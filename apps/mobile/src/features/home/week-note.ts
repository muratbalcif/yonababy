import { useEffect, useRef, useState } from 'react';
import { loadWeekNote } from './week-content';
import {
  canRetryWeek,
  openWeek,
  retryWeek,
  settleWeek,
  type WeekNoteState,
} from './week-view';

export function useWeekNote(userId: string | null, week: number | null) {
  const [note, setNote] = useState<WeekNoteState | null>(null);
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
      const result = await loadWeekNote(userId, week);
      if (!active || requestRef.current.generation !== generation || requestRef.current.week !== week) {
        return;
      }
      setNote((current) =>
        settleWeek(
          current?.week === week ? { ...current, generation } : { ...openWeek(week), generation },
          generation,
          week,
          result,
        ),
      );
    })();
    return () => {
      active = false;
    };
  }, [attempt, userId, week]);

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

  const visible = week === null ? null : note?.week === week ? note : openWeek(week);
  return { note: visible, retry };
}
