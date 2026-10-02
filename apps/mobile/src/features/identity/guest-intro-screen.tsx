import { StyleSheet, Text, View } from 'react-native';
import { router } from 'expo-router';
import { Screen } from '@/components/screen';
import { colors, spacing, typography } from '@/theme/tokens';
import { useAuth } from './auth-context';
import { ActionButton, InlineError, TextLink } from './auth-ui';

export function GuestIntroScreen() {
  const auth = useAuth();

  return (
    <Screen align="start">
      <TextLink
        align="start"
        disabled={auth.busy}
        label="Geri"
        onPress={() => router.back()}
      />
      <View style={styles.art}>
        <View style={styles.halo}>
          <View style={styles.leaf} />
        </View>
      </View>
      <Text style={styles.title}>Misafir olarak devam et</Text>
      <Text style={styles.body}>
        İstediğin zaman hesap oluşturabilirsin. Hesap açılınca misafir kaydın aynı kullanıcıda kalır.
      </Text>
      {auth.error ? <InlineError>{auth.error}</InlineError> : null}
      <ActionButton
        busy={auth.busy}
        emphasis="primary"
        label="Devam et"
        onPress={() => {
          void (async () => {
            const ok = await auth.continueAsGuest();
            if (ok) {
              router.replace('/');
            }
          })();
        }}
      />
    </Screen>
  );
}

const styles = StyleSheet.create({
  art: {
    alignItems: 'center',
    marginTop: spacing.xl,
  },
  halo: {
    alignItems: 'center',
    backgroundColor: colors.leafSoft,
    borderRadius: 80,
    height: 160,
    justifyContent: 'center',
    width: 160,
  },
  leaf: {
    backgroundColor: colors.leaf,
    borderRadius: 16,
    height: 64,
    transform: [{ rotate: '-28deg' }],
    width: 26,
  },
  title: {
    color: colors.textPrimary,
    fontSize: typography.title,
    fontWeight: '600',
    lineHeight: typography.titleLine,
    marginTop: spacing.xl,
    textAlign: 'center',
  },
  body: {
    color: colors.textSecondary,
    fontSize: typography.body,
    lineHeight: typography.bodyLine,
    marginTop: spacing.md,
    textAlign: 'center',
  },
});
