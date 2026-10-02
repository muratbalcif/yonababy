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
      <View style={styles.container}>
        <View style={styles.header}>
          <BrandMark />
          <Text style={styles.headerCaption}>BİRLİKTE BÜYÜYEN BİR YOLCULUK</Text>
        </View>

        <JourneyIllustration />

        <View style={styles.copy}>
          <Text style={styles.eyebrow}>HER ANINDA YANINDA</Text>
          <Text accessibilityRole="header" style={styles.title}>
            İçindeki mucizeyle{ '\n' }tanışmaya hazır mısın?
          </Text>
          <Text style={styles.body}>
            Gebelik yolculuğunu hafta hafta keşfet. Bebeğinin gelişimini takip
            et, güzel anlarını biriktir ve kendine iyi bak.
          </Text>
        </View>

        {auth.error ? <InlineError>{auth.error}</InlineError> : null}

        <View style={styles.actions}>
          <ActionButton
            busy={auth.busy}
            emphasis="primary"
            label="Yolculuğa başla"
            onPress={() => router.push('/register')}
          />
          <TextLink
            disabled={auth.busy}
            label="Misafir olarak devam et"
            onPress={() => {
              void auth.continueAsGuest();
            }}
          />
          <View style={styles.loginRow}>
            <Text style={styles.loginPrompt}>Zaten hesabın var mı?</Text>
            <TextLink
              align="start"
              disabled={auth.busy}
              label="Giriş yap"
              onPress={() => router.push('/login')}
            />
          </View>
        </View>

        <Text style={styles.footnote}>
          Bilimsel gebelik takibi ve sana özel, isteğe bağlı içerikler.
        </Text>
      </View>
    </Screen>
  );
}

function JourneyIllustration() {
  return (
    <View
      accessibilityElementsHidden
      importantForAccessibility="no-hide-descendants"
      style={styles.illustration}
    >
      <View style={styles.outerGlow} />
      <View style={styles.orbit} />
      <View style={styles.innerCircle} />
      <View style={styles.moon} />
      <View style={styles.seed} />
      <View style={styles.leafOne} />
      <View style={styles.leafTwo} />
      <View style={styles.starOne} />
      <View style={styles.starTwo} />
      <View style={styles.starThree} />
    </View>
  );
}

export function SessionLoading() {
  return (
    <Screen>
      <BrandMark />
      <Text style={styles.loadingTitle}>Oturum kontrol ediliyor</Text>
    </Screen>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    width: '100%',
  },
  header: {
    alignItems: 'center',
    gap: 6,
  },
  headerCaption: {
    color: colors.accentInk,
    fontSize: 10,
    fontWeight: '600',
    letterSpacing: 1.5,
  },
  illustration: {
    alignSelf: 'center',
    height: 236,
    marginTop: spacing.lg,
    position: 'relative',
    width: 260,
  },
  outerGlow: {
    backgroundColor: '#F4E8E1',
    borderRadius: 110,
    height: 220,
    left: 20,
    position: 'absolute',
    top: 8,
    width: 220,
  },
  orbit: {
    borderColor: '#E8D3C9',
    borderRadius: 105,
    borderWidth: 1,
    height: 210,
    left: 25,
    position: 'absolute',
    top: 13,
    transform: [{ rotate: '-24deg' }],
    width: 210,
  },
  innerCircle: {
    backgroundColor: '#F9F1EC',
    borderRadius: 82,
    height: 164,
    left: 48,
    position: 'absolute',
    top: 36,
    width: 164,
  },
  moon: {
    backgroundColor: colors.accent,
    borderRadius: 54,
    height: 108,
    left: 77,
    position: 'absolute',
    top: 64,
    width: 108,
  },
  seed: {
    backgroundColor: '#F7E9DE',
    borderRadius: 32,
    height: 64,
    left: 99,
    position: 'absolute',
    top: 86,
    transform: [{ rotate: '-35deg' }],
    width: 64,
  },
  leafOne: {
    backgroundColor: '#A9B59A',
    borderBottomLeftRadius: 28,
    borderTopRightRadius: 28,
    height: 35,
    left: 151,
    position: 'absolute',
    top: 112,
    transform: [{ rotate: '-28deg' }],
    width: 18,
  },
  leafTwo: {
    backgroundColor: '#84977D',
    borderBottomLeftRadius: 24,
    borderTopRightRadius: 24,
    height: 27,
    left: 91,
    position: 'absolute',
    top: 144,
    transform: [{ rotate: '38deg' }],
    width: 14,
  },
  starOne: {
    backgroundColor: '#D6A98F',
    borderRadius: 4,
    height: 8,
    left: 212,
    position: 'absolute',
    top: 54,
    width: 8,
  },
  starTwo: {
    backgroundColor: '#C78370',
    borderRadius: 3,
    height: 6,
    left: 37,
    position: 'absolute',
    top: 104,
    width: 6,
  },
  starThree: {
    backgroundColor: '#D6A98F',
    borderRadius: 3,
    height: 6,
    left: 187,
    position: 'absolute',
    top: 190,
    width: 6,
  },
  copy: {
    alignItems: 'center',
    marginTop: spacing.md,
  },
  eyebrow: {
    color: colors.accentInk,
    fontSize: 11,
    fontWeight: '700',
    letterSpacing: 1.7,
    textAlign: 'center',
  },
  title: {
    color: colors.text,
    fontSize: 29,
    fontWeight: '600',
    lineHeight: 36,
    marginTop: spacing.md,
    textAlign: 'center',
  },
  body: {
    color: colors.muted,
    fontSize: 15,
    lineHeight: 23,
    marginTop: spacing.md,
    maxWidth: 330,
    textAlign: 'center',
  },
  actions: {
    marginTop: spacing.lg,
  },
  loginRow: {
    alignItems: 'center',
    flexDirection: 'row',
    gap: 4,
    justifyContent: 'center',
    marginTop: spacing.md,
  },
  loginPrompt: {
    color: colors.muted,
    fontSize: 14,
  },
  footnote: {
    color: colors.muted,
    fontSize: 11,
    lineHeight: 16,
    marginTop: spacing.lg,
    textAlign: 'center',
  },
  loadingTitle: {
    color: colors.text,
    fontSize: typography.title,
    fontWeight: '600',
    marginTop: spacing.lg,
  },
});
