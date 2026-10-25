import {
  weekSizeCardFromView,
  type WeekSizeCard,
  type WeekSizeView,
  type WeekTiming,
} from '@yonababy/shared';

export const weekSizeCopy = {
  title: 'Bebeğin boyutu',
  loading: 'Boyut bilgisi yükleniyor.',
} as const;

export type WeekSizeImageStatus = 'shown' | 'fallback';

export type WeekSizePhase = 'loading' | 'hidden' | 'ready';

export type WeekSizeState = {
  week: number;
  generation: number;
  phase: WeekSizePhase;
  card: WeekSizeCard | null;
  imageStatus: WeekSizeImageStatus;
};

export function weekSizeFallbackCopy(name: string): string {
  return `Görsel yok. Benzetme metinle gösterilir: ${name}`;
}

export function weekSizeImageStatus(
  imageKey: string | null,
  knownImages: ReadonlySet<string>,
): WeekSizeImageStatus {
  if (imageKey === null || imageKey.includes('://') || imageKey.startsWith('//')) {
    return 'fallback';
  }
  return knownImages.has(imageKey) ? 'shown' : 'fallback';
}

export function weekSizeLayout(width: number): { imageSize: number; stacked: boolean } {
  if (width < 360) {
    return { imageSize: 72, stacked: true };
  }
  return { imageSize: 96, stacked: false };
}

export function weekSizeAccessibilityLabel(
  card: WeekSizeCard,
  imageStatus: WeekSizeImageStatus,
): string {
  const image =
    imageStatus === 'shown'
      ? `${card.comparisonName} görseli`
      : `${card.comparisonName} görseli yok. Benzetme metinle gösterilir.`;
  return [
    weekSizeCopy.title,
    card.comparisonLine,
    image,
    card.lengthLine,
    card.measurementLine,
    card.weightLine,
    card.disclaimer,
    card.sourceLine,
  ]
    .filter((line): line is string => Boolean(line))
    .join(' ');
}

export function openWeekSize(week: number): WeekSizeState {
  return {
    week,
    generation: 1,
    phase: 'loading',
    card: null,
    imageStatus: 'fallback',
  };
}

export function displayedWeekSize(
  state: WeekSizeState | null,
  week: number,
  timing: WeekTiming,
): WeekSizeState {
  if (timing === 'unknown') {
    return {
      week,
      generation: state?.generation ?? 0,
      phase: 'hidden',
      card: null,
      imageStatus: 'fallback',
    };
  }
  if (!state || state.week !== week) {
    return openWeekSize(week);
  }
  return state;
}

export function sizeStateAfterLoad(
  current: WeekSizeState | null,
  week: number,
  generation: number,
  input: {
    timing: WeekTiming;
    view: WeekSizeView | null;
    failed: boolean;
    knownImages: ReadonlySet<string>;
  },
): WeekSizeState {
  if (input.failed && current?.week === week && current.phase === 'ready') {
    return current;
  }
  return settleWeekSize(
    current?.week === week ? { ...current, generation } : { ...openWeekSize(week), generation },
    generation,
    week,
    {
      timing: input.timing,
      view: input.failed ? null : input.view,
      knownImages: input.knownImages,
    },
  );
}

export function settleWeekSize(
  state: WeekSizeState,
  generation: number,
  week: number,
  input: {
    timing: WeekTiming;
    view: WeekSizeView | null;
    knownImages: ReadonlySet<string>;
  },
): WeekSizeState {
  if (state.generation !== generation || state.week !== week) {
    return state;
  }
  const card = weekSizeCardFromView(input.view, week, input.timing);
  if (!card) {
    return { ...state, phase: 'hidden', card: null, imageStatus: 'fallback' };
  }
  return {
    ...state,
    phase: 'ready',
    card,
    imageStatus: weekSizeImageStatus(card.imageKey, input.knownImages),
  };
}

