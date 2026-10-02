import { useEffect, useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { router } from 'expo-router';
import type { PregnancyProfile, WeekDevelopment } from '@yonababy/shared';
import { pregnancyProgress } from '@yonababy/shared';
import { colors, radius, spacing, typography } from '@/theme/tokens';
import { AuthRequestError } from '@/features/identity/auth-api';
import { readTokens } from '@/features/identity/token-store';
import { fetchWeekDevelopment, readCachedWeek } from './week-content';
import { resolveWeekView } from './week-view';
import { HomeMark } from './home-mark';

const disclaimer = 'Gelişim kişiden kişiye değişebilir. Bu not teşhis veya tedavi önerisi değildir.';

type WeekSnapshot = {
  week: number;
  loading: boolean;
  failed: boolean;
  offline: boolean;
  cached: boolean;
  content: WeekDevelopment | null;
};

export function WeekSummary({
  pregnancy,
  growthEnabled,
}: {
  pregnancy: PregnancyProfile | null;
  growthEnabled: boolean;
}) {
  const week = pregnancy?.week ?? null;
  const [snapshot, setSnapshot] = useState<WeekSnapshot | null>(null);
  const pending = week !== null && growthEnabled && snapshot?.week !== week;
  const view = resolveWeekView({
    loading: pending || snapshot?.loading === true,
    offline: snapshot?.offline === true,
    failed: snapshot?.failed === true,
    hasContent: snapshot?.content !== null && snapshot?.content !== undefined && snapshot.week === week,
    hasCache: snapshot?.cached === true && snapshot.week === week,
  });
  const content = snapshot?.week === week ? snapshot.content : null;

  useEffect(() => {
    if (week === null || !growthEnabled) {
      return;
    }
    let active = true;
    void (async () => {
      try {
        const token = (await readTokens()).accessToken;
        const next = await fetchWeekDevelopment(token, week);
        if (active) {
          setSnapshot({ week, loading: false, failed: false, offline: false, cached: false, content: next.content });
        }
      } catch (error) {
        const saved = await readCachedWeek(week);
        if (!active) {
          return;
        }
        const isOffline = error instanceof AuthRequestError && error.status === null;
        setSnapshot({
          week,
          loading: false,
          failed: !isOffline,
          offline: isOffline,
          cached: saved !== null,
          content: saved,
        });
      }
    })();
    return () => {
      active = false;
    };
  }, [growthEnabled, week]);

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
        <Text style={styles.body}>{bodyCopy(growthEnabled, view.kind, content)}</Text>
        {growthEnabled && view.kind === 'ready' && content ? (
          <>
            <Text style={styles.body}>Bebek: {content.babyDevelopment}</Text>
            <Text style={styles.body}>Anne adayı: {content.motherChanges}</Text>
          </>
        ) : null}
        {view.cached ? <Text style={styles.note}>Bağlantı yok. Son kaydedilen not gösteriliyor.</Text> : null}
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

function bodyCopy(
  growthEnabled: boolean,
  kind: ReturnType<typeof resolveWeekView>['kind'],
  content: WeekDevelopment | null,
) {
  if (!growthEnabled) {
    return 'Gebelik gelişimi kapalı.';
  }
  if (kind === 'loading') {
    return 'Gelişim notu yükleniyor.';
  }
  if (kind === 'offline') {
    return 'Bağlantı kurulamadı.';
  }
  if (kind === 'error') {
    return 'Gelişim notu alınamadı.';
  }
  if (kind === 'missing' || !content) {
    return 'Bu hafta için yayımlanmış bir gelişim notu yok.';
  }
  return content.summary;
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
