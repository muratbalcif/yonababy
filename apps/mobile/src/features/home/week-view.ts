import type { WeekDevelopment, WeekDevelopmentView, WeekTiming } from '@yonababy/shared';

export type WeekViewKind = 'loading' | 'missing' | 'ready' | 'offline' | 'error';

export const weekViewCopy = {
  loading: 'Gelişim notu yükleniyor.',
  missing: 'Bu hafta için yayımlanmış bir gelişim notu yok. Kaynağı olmayan metin gösterilmez.',
  offline: 'Bağlantı yok. Bu haftanın notu için bağlantı gerekir.',
  offlineCached: 'Bağlantı yok. Son kaydedilen not gösteriliyor.',
  error: 'Gelişim notu alınamadı.',
  errorCached: 'Gelişim notu alınamadı. Son kaydedilen not gösteriliyor.',
  retry: 'Tekrar dene',
  future: 'Bu hafta genel bir bilgilendirmedir. Kişisel bir tahmin değildir.',
} as const;

export type WeekNotePhase = 'loading' | 'missing' | 'ready' | 'offline' | 'error';

export type WeekNoteState = {
  week: number;
  generation: number;
  phase: WeekNotePhase;
  origin: 'open' | 'retry';
  content: WeekDevelopment | null;
  cached: boolean;
  currentWeek: number | null;
  timing: WeekTiming;
};

export type WeekSettle =
  | { type: 'success'; view: WeekDevelopmentView }
  | { type: 'offline'; cached: WeekDevelopment | null }
  | { type: 'error'; cached: WeekDevelopment | null };

export function resolveWeekView(input: {
  loading: boolean;
  offline: boolean;
  failed: boolean;
  hasContent: boolean;
  hasCache: boolean;
}): { kind: WeekViewKind; cached: boolean } {
  if (input.loading) {
    return { kind: 'loading', cached: false };
  }
  if (input.hasContent) {
    return { kind: 'ready', cached: input.offline || input.failed };
  }
  if ((input.offline || input.failed) && input.hasCache) {
    return { kind: 'ready', cached: true };
  }
  if (input.offline) {
    return { kind: 'offline', cached: false };
  }
  if (input.failed) {
    return { kind: 'error', cached: false };
  }
  return { kind: 'missing', cached: false };
}

export function weekResponseKind(
  status: number,
  content: WeekDevelopment | null | undefined,
): 'content' | 'missing' | 'error' {
  if (status === 204) {
    return 'missing';
  }
  if (status >= 200 && status < 300) {
    return content ? 'content' : 'missing';
  }
  return 'error';
}

export function openWeek(week: number): WeekNoteState {
  return {
    week,
    generation: 1,
    phase: 'loading',
    origin: 'open',
    content: null,
    cached: false,
    currentWeek: null,
    timing: 'unknown',
  };
}

export function changeWeek(state: WeekNoteState, week: number): WeekNoteState {
  if (state.week === week && state.phase === 'loading') {
    return state;
  }
  return {
    week,
    generation: state.generation + 1,
    phase: 'loading',
    origin: 'open',
    content: null,
    cached: false,
    currentWeek: state.currentWeek,
    timing: 'unknown',
  };
}

export function canRetryWeek(state: WeekNoteState): boolean {
  return state.phase === 'offline' || state.phase === 'error';
}

export function retryWeek(state: WeekNoteState): WeekNoteState {
  if (!canRetryWeek(state)) {
    return state;
  }
  return {
    ...state,
    generation: state.generation + 1,
    phase: 'loading',
    origin: 'retry',
    content: null,
    cached: false,
  };
}

export function settleWeek(
  state: WeekNoteState,
  generation: number,
  week: number,
  result: WeekSettle,
): WeekNoteState {
  if (state.generation !== generation || state.week !== week) {
    return state;
  }
  if (result.type === 'success') {
    if (result.view.week !== week || (result.view.content !== null && result.view.content.week !== week)) {
      return {
        ...state,
        phase: 'error',
        content: null,
        cached: false,
        currentWeek: result.view.currentWeek,
        timing: result.view.timing,
      };
    }
    if (!result.view.content) {
      return {
        ...state,
        phase: 'missing',
        content: null,
        cached: false,
        currentWeek: result.view.currentWeek,
        timing: result.view.timing,
      };
    }
    return {
      ...state,
      phase: 'ready',
      content: result.view.content,
      cached: false,
      currentWeek: result.view.currentWeek,
      timing: result.view.timing,
    };
  }
  const cached = result.cached?.week === week && result.cached.sources.length > 0 ? result.cached : null;
  return {
    ...state,
    phase: result.type,
    content: cached,
    cached: cached !== null,
    currentWeek: state.currentWeek,
    timing: cached ? state.timing : 'unknown',
  };
}

export function weekStatusMessage(state: WeekNoteState): string | null {
  if (state.phase === 'loading') {
    return weekViewCopy.loading;
  }
  if (state.phase === 'missing') {
    return weekViewCopy.missing;
  }
  if (state.phase === 'offline') {
    return state.cached ? weekViewCopy.offlineCached : weekViewCopy.offline;
  }
  if (state.phase === 'error') {
    return state.cached ? weekViewCopy.errorCached : weekViewCopy.error;
  }
  return null;
}

export function showWeekRetry(state: WeekNoteState): boolean {
  return canRetryWeek(state) || (state.phase === 'loading' && state.origin === 'retry');
}
