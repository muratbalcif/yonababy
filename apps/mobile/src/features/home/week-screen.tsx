import { Linking, StyleSheet, Text, View } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';
import { MAX_GESTATIONAL_WEEK, weekTiming, type WeekDevelopmentView } from '@yonababy/shared';
import { Screen } from '@/components/screen';
import { colors, spacing, typography } from '@/theme/tokens';
import { ActionButton, TextLink } from '@/features/identity/auth-ui';
import { useAuth } from '@/features/identity/auth-context';
import { useWeekDetails } from './week-details';
import { WeekSizeCard } from './week-size-card';
import { showWeekRetry, weekStatusMessage, weekViewCopy } from './week-view';

export function WeekScreen() {
  const params = useLocalSearchParams<{ week?: string }>();
  const auth = useAuth();
  const week = Number(params.week);
  const valid = Number.isInteger(week) && week >= 0 && week <= MAX_GESTATIONAL_WEEK;
  const timing = valid ? weekTiming(week, auth.pregnancy?.week ?? null) : 'unknown';
  const { note, retry, size } = useWeekDetails(
    valid ? auth.user?.id ?? null : null,
    valid ? week : null,
    timing,
  );

  if (!valid) {
    return (
      <Screen align="start">
        <TextLink align="start" label="Geri" onPress={() => router.back()} />
        <Text style={styles.title}>Bu hafta yok</Text>
        <Text style={styles.body}>Hafta 0 ile 41 arasında olmalı.</Text>
      </Screen>
    );
  }

  const current = note?.week === week ? note : null;
  const content = current?.phase === 'loading' ? null : current?.content ?? null;
  const currentWeek = current?.currentWeek ?? null;
  const status = current ? weekStatusMessage(current) : weekViewCopy.loading;

  return (
    <Screen align="start">
      <TextLink align="start" label="Geri" onPress={() => router.back()} />
      <Text style={styles.kicker}>{week}. hafta</Text>
      <Text style={styles.title}>{content?.title ?? 'Gelişim notu'}</Text>
      <WeekSizeCard state={size} />
      {current?.timing === 'future' && current.phase === 'ready' ? (
        <Text style={styles.body}>{weekViewCopy.future}</Text>
      ) : null}
      {status ? (
        <Text accessibilityLiveRegion="polite" style={styles.body}>
          {status}
        </Text>
      ) : null}
      {current && showWeekRetry(current) ? (
        <ActionButton
          busy={current.phase === 'loading'}
          disabled={current.phase === 'loading'}
          label={weekViewCopy.retry}
          onPress={retry}
        />
      ) : null}
      {content ? <Article content={content} /> : null}
      <View style={styles.nav}>
        <ActionButton disabled={week === 0} label="Önceki hafta" onPress={() => router.replace(`/week/${week - 1}`)} />
        <ActionButton
          disabled={week === MAX_GESTATIONAL_WEEK}
          label="Sonraki hafta"
          onPress={() => router.replace(`/week/${week + 1}`)}
        />
        {currentWeek !== null && currentWeek !== week ? (
          <ActionButton
            emphasis="primary"
            label="Güncel haftaya dön"
            onPress={() => router.replace(`/week/${currentWeek}`)}
          />
        ) : null}
      </View>
    </Screen>
  );
}

function Article({ content }: { content: NonNullable<WeekDevelopmentView['content']> }) {
  return (
    <View>
      <Text style={styles.heading}>Bebeğin gelişimi</Text>
      <Text style={styles.body}>{content.babyDevelopment}</Text>
      <Text style={styles.heading}>Anne adayındaki olası değişimler</Text>
      <Text style={styles.body}>{content.motherChanges}</Text>
      <Text style={styles.heading}>Bilgilendirici not</Text>
      <Text style={styles.body}>{content.notes}</Text>
      <Text style={styles.note}>Gelişim kişiden kişiye değişebilir. Bu not teşhis veya tedavi önerisi değildir.</Text>
      <Text style={styles.heading}>Kaynaklar</Text>
      {content.sources.map((source) => (
        <TextLink
          align="start"
          key={`${source.title}-${source.url ?? ''}`}
          label={source.organization ? `${source.title} · ${source.organization}` : source.title}
          onPress={() => {
            if (source.url) {
              void Linking.openURL(source.url);
            }
          }}
        />
      ))}
    </View>
  );
}

const styles = StyleSheet.create({
  kicker: {
    color: colors.textSecondary,
    fontSize: typography.helper,
    marginTop: spacing.lg,
  },
  title: {
    color: colors.textPrimary,
    fontSize: typography.title,
    fontWeight: '600',
    lineHeight: typography.titleLine,
    marginTop: spacing.sm,
  },
  heading: {
    color: colors.textPrimary,
    fontSize: typography.body,
    fontWeight: '600',
    marginTop: spacing.lg,
  },
  body: {
    color: colors.textSecondary,
    fontSize: typography.body,
    lineHeight: typography.bodyLine,
    marginTop: spacing.sm,
  },
  note: {
    color: colors.textSecondary,
    fontSize: typography.helper,
    lineHeight: typography.helperLine,
    marginTop: spacing.md,
  },
  nav: {
    marginTop: spacing.md,
  },
});
