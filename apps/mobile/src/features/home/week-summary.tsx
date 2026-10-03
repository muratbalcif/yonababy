import { Pressable, StyleSheet, Text, View } from 'react-native';
import { router } from 'expo-router';
import type { PregnancyProfile } from '@yonababy/shared';
import { pregnancyProgress } from '@yonababy/shared';
import { colors, radius, spacing, typography } from '@/theme/tokens';
import { useWeekNote } from './week-note';
import { canRetryWeek, weekStatusMessage, weekViewCopy, type WeekNoteState } from './week-view';
import { HomeMark } from './home-mark';

const disclaimer = 'Gelişim kişiden kişiye değişebilir. Bu not teşhis veya tedavi önerisi değildir.';

export function WeekSummary({
  userId,
  pregnancy,
  growthEnabled,
}: {
  userId: string;
  pregnancy: PregnancyProfile | null;
  growthEnabled: boolean;
}) {
  const week = pregnancy?.week ?? null;
  const { note, retry } = useWeekNote(
    growthEnabled ? userId : null,
    growthEnabled ? week : null,
  );
  const content = note?.week === week && note.phase !== 'loading' ? note.content : null;

  if (!pregnancy || week === null || pregnancy.day === null) {
    return (
      <View style={styles.card}>
        <HomeMark size={72} />
        <View style={styles.copy}>
          <Text style={styles.title}>Bu hafta bebeğinin gelişimi</Text>
          <Text style={styles.body}>Haftalık not, gebelik tarihi eklendiğinde hazırlanacak.</Text>
        </View>
      </View>
    );
  }

  const progress = Math.round(pregnancyProgress(week * 7 + pregnancy.day) * 100);

  return (
    <View style={styles.card}>
      <HomeMark size={72} />
      <View style={styles.copy}>
        <Text style={styles.title}>{content?.title ?? `${week}. hafta`}</Text>
        <Text accessibilityLiveRegion="polite" style={styles.body}>
          {summaryCopy(growthEnabled, note, content?.summary ?? null)}
        </Text>
        {growthEnabled && content && note && note.phase !== 'missing' ? (
          <>
            <Text style={styles.body}>Bebek: {content.babyDevelopment}</Text>
            <Text style={styles.body}>Anne adayı: {content.motherChanges}</Text>
          </>
        ) : null}
        {growthEnabled && note && canRetryWeek(note) ? (
          <Pressable accessibilityRole="button" onPress={retry}>
            <Text style={styles.link}>{weekViewCopy.retry}</Text>
          </Pressable>
        ) : null}
        {growthEnabled ? <Text style={styles.note}>{disclaimer}</Text> : null}
        <View
          accessibilityRole="progressbar"
          accessibilityValue={{ min: 0, max: 100, now: progress }}
          style={styles.track}
        >
          <View style={[styles.fill, { width: `${progress}%` }]} />
        </View>
        <Pressable accessibilityRole="button" onPress={() => router.push(`/week/${week}`)}>
          <Text style={styles.link}>Haftalık gelişime bak</Text>
        </Pressable>
      </View>
    </View>
  );
}

function summaryCopy(
  growthEnabled: boolean,
  note: WeekNoteState | null,
  summary: string | null,
) {
  if (!growthEnabled) {
    return 'Gebelik gelişimi kapalı.';
  }
  if (!note || note.phase === 'loading') {
    return weekViewCopy.loading;
  }
  if (note.phase === 'ready' && summary) {
    return summary;
  }
  return weekStatusMessage(note) ?? weekViewCopy.missing;
}

const styles = StyleSheet.create({
  card: {
    alignItems: 'center',
    backgroundColor: colors.surface,
    borderRadius: radius.lg,
    flexDirection: 'row',
    gap: spacing.md,
    marginTop: spacing.lg,
    padding: spacing.lg,
  },
  copy: {
    flex: 1,
  },
  title: {
    color: colors.textPrimary,
    fontSize: typography.body,
    fontWeight: '600',
    lineHeight: typography.bodyLine,
  },
  body: {
    color: colors.textSecondary,
    fontSize: typography.helper,
    lineHeight: typography.helperLine,
    marginTop: spacing.xs,
  },
  note: {
    color: colors.textSecondary,
    fontSize: typography.helper,
    lineHeight: typography.helperLine,
    marginTop: spacing.xs,
  },
  track: {
    backgroundColor: colors.primarySoft,
    borderRadius: radius.sm,
    height: 8,
    marginTop: spacing.md,
    overflow: 'hidden',
  },
  fill: {
    backgroundColor: colors.primary,
    height: 8,
  },
  link: {
    color: colors.accentInk,
    fontSize: typography.body,
    fontWeight: '600',
    marginTop: spacing.md,
    minHeight: 48,
    textAlignVertical: 'center',
  },
});
