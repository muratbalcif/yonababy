import { Text } from 'react-native';
import { router } from 'expo-router';
import { APP_NAME } from '@yonababy/shared';
import { Screen, Title } from '@/components/screen';
import { colors, spacing, typography } from '@/theme/tokens';
import { ActionButton } from '@/features/identity/auth-ui';
import type { MeResult } from '@/features/identity/auth-api';

export function HomeScreen({
  user,
  onLogout,
}: {
  user: MeResult;
  onLogout: () => void;
}) {
  const label = user.email ?? 'Misafir';

  return (
    <Screen>
      <Title>{APP_NAME}</Title>
      <Text style={{ color: colors.text, fontSize: typography.body }}>
        {label}
      </Text>
      <Text
        style={{
          color: colors.muted,
          fontSize: typography.body,
          marginTop: spacing.md,
        }}
      >
        Geliştirme iskeleti. Bu ekran nihai yonababy tasarımı değildir.
      </Text>
      {user.status === 'guest' ? (
        <ActionButton
          label="Hesap oluştur"
          onPress={() => router.push('/register')}
        />
      ) : (
        <ActionButton
          label="Google hesabını bağla"
          onPress={() => router.push('/link-account')}
        />
      )}
      <ActionButton label="Profil" onPress={() => router.push('/profile')} />
      <ActionButton
        label="Hesap silme talebi"
        onPress={() => router.push('/delete-account')}
      />
      <ActionButton label="Çıkış" onPress={onLogout} />
    </Screen>
  );
}
