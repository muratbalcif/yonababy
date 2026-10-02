import { useEffect, useState } from 'react';
import { Linking, StyleSheet, Text, View } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';
import { MAX_GESTATIONAL_WEEK, type WeekDevelopmentView } from '@yonababy/shared';
import { Screen } from '@/components/screen';
import { colors, spacing, typography } from '@/theme/tokens';
import { ActionButton, TextLink } from '@/features/identity/auth-ui';
import { AuthRequestError } from '@/features/identity/auth-api';
import { readTokens } from '@/features/identity/token-store';
import { fetchWeekDevelopment, readCachedWeek } from './week-content';
import { resolveWeekView } from './week-view';

export function WeekScreen() {
  const params = useLocalSearchParams<{ week?: string }>();
  const week = Number(params.week);
  const valid = Number.isInteger(week) && week >= 0 && week <= MAX_GESTATIONAL_WEEK;
  const [snapshot, setSnapshot] = useState<WeekDevelopmentView | null>(null);
  const [offline, setOffline] = useState(false);
  const [failed, setFailed] = useState(false);
  const [cached, setCached] = useState(false);
  const pending = valid && snapshot?.week !== week;
  const resolved = resolveWeekView({
    loading: pending,
    offline,
    failed,
    hasContent: snapshot?.week === week && snapshot.content !== null,
    hasCache: cached && snapshot?.week === week,
  });

  useEffect(() => {
    if (!valid) {
      return;
    }
    let active = true;
    void (async () => {
      try {
        const token = (await readTokens()).accessToken;
        const next = await fetchWeekDevelopment(token, week);
        if (!active) {
          return;
        }
        setOffline(false);
        setFailed(false);
        setCached(false);
        setSnapshot(next);
      } catch (error) {
        const saved = await readCachedWeek(week);
        if (!active) {
          return;
        }
        const isOffline = error instanceof AuthRequestError && error.status === null;
        setOffline(isOffline);
        setFailed(!isOffline);
        setCached(saved !== null);
        setSnapshot({
          week,
          currentWeek: null,
          timing: 'unknown',
          content: saved,
        });
      }
    })();
    return () => {
      active = false;
    };
  }, [valid, week]);

  if (!valid) {
    return (
      <Screen align="start">
        <TextLink align="start" label="Geri" onPress={() => router.back()} />
        <Text style={styles.title}>Bu hafta yok</Text>
        <Text style={styles.body}>Hafta 0 ile 41 arasında olmalı.</Text>
      </Screen>
    );
  }

  const current = snapshot?.week === week ? snapshot : null;
  const content = current?.content ?? null;
  const currentWeek = current?.currentWeek ?? null;

  return (
    <Screen align="start">
      <TextLink align="start" label="Geri" onPress={() => router.back()} />
      <Text style={styles.kicker}>{week}. hafta</Text>
      <Text style={styles.title}>{content?.title ?? 'Gelişim notu'}</Text>
      {current?.timing === 'future' ? (
        <Text style={styles.body}>Bu hafta genel bir bilgilendirmedir. Kişisel bir tahmin değildir.</Text>
      ) : null}
      {resolved.cached ? <Text style={styles.body}>Bağlantı yok. Son kaydedilen not gösteriliyor.</Text> : null}
      {resolved.kind === 'loading' ? <Text style={styles.body}>Gelişim notu yükleniyor.</Text> : null}
      {resolved.kind === 'offline' ? <Text style={styles.body}>Bağlantı kurulamadı.</Text> : null}
      {resolved.kind === 'error' ? <Text style={styles.body}>Gelişim notu alınamadı.</Text> : null}
      {resolved.kind === 'missing' ? (
        <Text style={styles.body}>
          Bu hafta için yayımlanmış bir gelişim notu yok. Kaynağı olmayan metin gösterilmez.
        </Text>
      ) : null}
      {content && resolved.kind === 'ready' ? <Article content={content} /> : null}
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
