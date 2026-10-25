import { useState } from 'react';
import { StyleSheet, Text, useWindowDimensions, View } from 'react-native';
import { router } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { Screen } from '@/components/screen';
import { colors, layout, spacing, typography } from '@/theme/tokens';
import { useAuth } from './auth-context';
import { canReleaseStoredSession, offlineSessionCopy, offlineSessionReleaseCopy } from './identity-rules';
import { ActionButton, AuthFooter, BrandMark, InlineError, TextLink } from './auth-ui';

export function WelcomeScreen() {
  const auth = useAuth();
  const [confirmRelease, setConfirmRelease] = useState(false);
  const { height } = useWindowDimensions();
  const insets = useSafeAreaInsets();
  const minHeight = Math.max(
    0,
    height - (insets.top + spacing.lg) - (spacing.xl + insets.bottom),
  );
  const markSize = height < layout.compactHeight ? 156 : 220;

  return (
    <Screen align="start">
      <View style={[styles.layout, { minHeight }]}>
        <View>
          <BrandMark />
          <Text style={styles.eyebrow}>BİRLİKTE BÜYÜYEN BİR YOLCULUK</Text>
        </View>
        <JourneyMark size={markSize} />
        <View>
          <Text style={styles.title}>İçindeki mucizeyle tanışmaya hazır mısın?</Text>
          <Text style={styles.body}>
            Gebelik yolculuğunu hafta hafta keşfet. Bebeğinin gelişimini takip et,
            güzel anlarını biriktir ve kendine iyi bak.
          </Text>
          {auth.error ? <InlineError>{auth.error}</InlineError> : null}
          {auth.heldOffline ? (
            <>
              <ActionButton
                busy={auth.busy}
                disabled={auth.busy}
                emphasis="primary"
                label={offlineSessionCopy.retry}
                onPress={() => {
                  void auth.retrySession();
                }}
              />
              {confirmRelease ? (
                <>
                  <Text accessibilityLiveRegion="polite" accessibilityRole="alert" style={styles.body}>
                    {offlineSessionReleaseCopy.title} {offlineSessionReleaseCopy.body}
                  </Text>
                  <ActionButton
                    busy={auth.busy}
                    disabled={!canReleaseStoredSession({ confirmed: true, pending: auth.busy })}
                    emphasis="danger"
                    label={offlineSessionReleaseCopy.confirm}
                    onPress={() => {
                      if (!canReleaseStoredSession({ confirmed: true, pending: auth.busy })) {
                        return;
                      }
                      void auth.releaseHeldSession();
                    }}
                  />
                  <ActionButton
                    disabled={auth.busy}
                    label={offlineSessionReleaseCopy.cancel}
                    onPress={() => setConfirmRelease(false)}
                  />
                </>
              ) : (
                <TextLink
                  disabled={auth.busy}
                  label={offlineSessionCopy.release}
                  onPress={() => setConfirmRelease(true)}
                />
              )}
            </>
          ) : (
            <>
              <ActionButton
                disabled={auth.busy}
                emphasis="primary"
                label="Yolculuğa başla"
                onPress={() => router.push('/onboarding')}
              />
              <ActionButton
                disabled={auth.busy}
                label="Misafir olarak devam et"
                onPress={() => router.push('/guest')}
              />
              <AuthFooter
                actionLabel="Giriş yap"
                disabled={auth.busy}
                onPress={() => router.push('/login')}
                prompt="Zaten hesabın var mı?"
              />
            </>
          )}
        </View>
      </View>
    </Screen>
  );
}

const markParts = {
  halo: { backgroundColor: colors.accentWash, borderRadius: 100, height: 200, left: 10, top: 10, width: 200 },
  moon: { backgroundColor: colors.accent, borderRadius: 58, height: 116, left: 42, top: 52, width: 116 },
  moonCut: { backgroundColor: colors.accentWash, borderRadius: 48, height: 96, left: 78, top: 62, width: 96 },
  leaf: {
    backgroundColor: colors.leaf,
    borderRadius: 18,
    height: 54,
    left: 146,
    top: 28,
    transform: [{ rotate: '-36deg' }],
    width: 26,
  },
  seed: { backgroundColor: colors.surface, borderRadius: 10, height: 20, left: 154, top: 42, width: 20 },
} as const;

function JourneyMark({ size }: { size: number }) {
  const scale = size / 220;

  return (
    <View
      accessibilityElementsHidden
      importantForAccessibility="no-hide-descendants"
      style={[
        styles.mark,
        {
          height: size,
          marginVertical: size < 200 ? spacing.md : spacing.lg,
          width: size,
        },
      ]}
    >
      <View style={piece(markParts.halo, scale)} />
      <View style={piece(markParts.moon, scale)} />
      <View style={piece(markParts.moonCut, scale)} />
      <View style={piece(markParts.leaf, scale)} />
      <View style={piece(markParts.seed, scale)} />
    </View>
  );
}

function piece<T extends { borderRadius: number; height: number; left: number; top: number; width: number }>(
  style: T,
  scale: number,
) {
  return {
    ...style,
    borderRadius: style.borderRadius * scale,
    height: style.height * scale,
    left: style.left * scale,
    position: 'absolute' as const,
    top: style.top * scale,
    width: style.width * scale,
  };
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
  layout: {
    justifyContent: 'space-between',
  },
  eyebrow: {
    color: colors.muted,
    fontSize: typography.body,
    letterSpacing: 1.2,
    marginTop: spacing.md,
  },
  title: {
    color: colors.text,
    fontSize: typography.title,
    fontWeight: '600',
    lineHeight: typography.titleLine,
  },
  body: {
    color: colors.muted,
    fontSize: typography.body,
    lineHeight: typography.bodyLine,
    marginTop: spacing.md,
  },
  mark: {
    alignSelf: 'center',
  },
});
