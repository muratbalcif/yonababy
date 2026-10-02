import { StyleSheet, Text, View } from 'react-native';
import { router } from 'expo-router';
import { Screen } from '@/components/screen';
import { colors, radius, spacing, typography } from '@/theme/tokens';
import { useAuth } from './auth-context';
import { ActionButton, BrandMark, InlineError, TextLink } from './auth-ui';

export function WelcomeScreen() {
  const auth = useAuth();

  return (
    <Screen align="start">
      <BrandMark />
      <JourneyMark />
      <Text style={styles.title}>Bu yolculukta yanındayız.</Text>
      <Text style={styles.body}>
        Gebeliğinin bu döneminde sakin bir başlangıç. Hesabını açabilir veya
        misafir olarak devam edebilirsin.
      </Text>
      {auth.error ? <InlineError>{auth.error}</InlineError> : null}
      <ActionButton
        busy={auth.busy}
        emphasis="primary"
        label="Başlayalım"
        onPress={() => router.push('/register')}
      />
      <TextLink
        disabled={auth.busy}
        label="Misafir olarak devam et"
        onPress={() => {
          void auth.continueAsGuest();
        }}
      />
      <TextLink
        disabled={auth.busy}
        label="Hesabım var, giriş yap"
        onPress={() => router.push('/login')}
      />
    </Screen>
  );
}

function JourneyMark() {
  return (
    <View
      accessibilityElementsHidden
      importantForAccessibility="no-hide-descendants"
      style={styles.mark}
    >
      <View style={styles.halo} />
      <View style={styles.moon} />
      <View style={styles.seed} />
    </View>
  );
}

export function SessionLoading() {
  return (
    <Screen>
      <BrandMark />
      <Text style={styles.title}>Oturum kontrol ediliyor</Text>
    </Screen>
  );
}

const styles = StyleSheet.create({
  title: {
    color: colors.text,
    fontSize: typography.title,
    fontWeight: '600',
    marginTop: spacing.lg,
  },
  body: {
    color: colors.muted,
    fontSize: typography.body,
    marginTop: spacing.md,
  },
  mark: {
    alignSelf: 'center',
    height: 168,
    marginTop: spacing.xl,
    width: 168,
  },
  halo: {
    backgroundColor: colors.accentWash,
    borderRadius: radius.md * 7,
    height: 148,
    left: 10,
    position: 'absolute',
    top: 10,
    width: 148,
  },
  moon: {
    backgroundColor: colors.accent,
    borderRadius: radius.md * 5,
    height: 92,
    left: 28,
    position: 'absolute',
    top: 38,
    width: 92,
  },
  seed: {
    backgroundColor: colors.surface,
    borderRadius: radius.md * 3,
    height: 36,
    left: 78,
    position: 'absolute',
    top: 66,
    width: 36,
  },
});
