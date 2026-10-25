import { StyleSheet, Text, useWindowDimensions, View } from 'react-native';
import { colors, radius, spacing, typography } from '@/theme/tokens';
import {
  weekSizeAccessibilityLabel,
  weekSizeCopy,
  weekSizeFallbackCopy,
  weekSizeLayout,
  type WeekSizeState,
} from './week-size';

export function WeekSizeCard({ state }: { state: WeekSizeState }) {
  const { width } = useWindowDimensions();
  const layout = weekSizeLayout(width);

  if (state.phase === 'hidden') {
    return null;
  }

  if (state.phase === 'loading' || !state.card) {
    return (
      <View accessibilityLiveRegion="polite" accessibilityRole="progressbar" style={styles.card}>
        <Text style={styles.heading}>{weekSizeCopy.title}</Text>
        <Text style={styles.body}>{weekSizeCopy.loading}</Text>
      </View>
    );
  }

  const card = state.card;
  return (
    <View
      accessibilityLabel={weekSizeAccessibilityLabel(card, state.imageStatus)}
      accessibilityRole="summary"
      style={[styles.card, layout.stacked ? styles.stacked : styles.row]}
    >
      <WeekSizeVisual
        imageStatus={state.imageStatus}
        name={card.comparisonName}
        size={layout.imageSize}
      />
      <View style={styles.copy}>
        <Text style={styles.heading}>{weekSizeCopy.title}</Text>
        <Text style={styles.body}>{card.comparisonLine}</Text>
        {state.imageStatus === 'fallback' ? (
          <Text style={styles.body}>{weekSizeFallbackCopy(card.comparisonName)}</Text>
        ) : null}
        <Text style={styles.measure}>{card.lengthLine}</Text>
        <Text style={styles.body}>{card.measurementLine}</Text>
        {card.weightLine ? <Text style={styles.measure}>{card.weightLine}</Text> : null}
        <Text style={styles.note}>{card.disclaimer}</Text>
        <Text style={styles.note}>{card.sourceLine}</Text>
      </View>
    </View>
  );
}

function WeekSizeVisual({
  name,
  imageStatus,
  size,
}: {
  name: string;
  imageStatus: WeekSizeState['imageStatus'];
  size: number;
}) {
  const label =
    imageStatus === 'shown' ? `${name} görseli` : `${name} görseli yok. Benzetme metinle gösterilir.`;
  return (
    <View
      accessibilityLabel={label}
      accessibilityRole="image"
      style={[styles.mark, { width: size, height: size, borderRadius: size / 2 }]}
    >
      <View style={styles.leaf} />
    </View>
  );
}

const styles = StyleSheet.create({
  card: {
    alignSelf: 'stretch',
    backgroundColor: colors.leafSoft,
    borderRadius: radius.lg,
    flexShrink: 1,
    gap: spacing.md,
    marginTop: spacing.lg,
    maxWidth: '100%',
    padding: spacing.md,
  },
  stacked: {
    flexDirection: 'column',
    alignItems: 'flex-start',
  },
  row: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  copy: {
    flexGrow: 1,
    flexShrink: 1,
  },
  heading: {
    color: colors.textPrimary,
    fontSize: typography.body,
    fontWeight: '600',
  },
  body: {
    color: colors.textSecondary,
    fontSize: typography.body,
    lineHeight: typography.bodyLine,
    marginTop: spacing.sm,
  },
  measure: {
    color: colors.textPrimary,
    fontSize: typography.body,
    fontWeight: '600',
    lineHeight: typography.bodyLine,
    marginTop: spacing.sm,
  },
  note: {
    color: colors.textSecondary,
    fontSize: typography.helper,
    lineHeight: typography.helperLine,
    marginTop: spacing.sm,
  },
  mark: {
    alignItems: 'center',
    backgroundColor: colors.surface,
    justifyContent: 'center',
    overflow: 'hidden',
  },
  leaf: {
    backgroundColor: colors.leaf,
    borderRadius: radius.lg,
    height: 28,
    position: 'absolute',
    top: 10,
    width: 28,
  },
});
