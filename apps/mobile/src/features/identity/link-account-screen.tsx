import { Text } from 'react-native';
import { router } from 'expo-router';
import { Screen, Title } from '@/components/screen';
import { colors, typography } from '@/theme/tokens';
import { useAuth } from './auth-context';
import { ActionButton, InlineError } from './auth-ui';
import { GoogleContinue } from './google-continue';

export function LinkAccountScreen() {
  const auth = useAuth();

  return (
    <Screen>
      <Title>Hesap bağlama</Title>
      <Text style={{ color: colors.muted, fontSize: typography.body }}>
        Google hesabı yalnızca bu oturumun doğrulanmış e-postasıyla eşleşirse
        bağlanır. Başka bir kullanıcıya ait hesap taşınmaz.
      </Text>
      {auth.error ? <InlineError>{auth.error}</InlineError> : null}
      <GoogleContinue
        disabled={auth.busy}
        onError={auth.reportError}
        onIdToken={(idToken) => {
          void auth.linkGoogle(idToken);
        }}
      />
      <ActionButton label="Geri dön" onPress={() => router.back()} />
    </Screen>
  );
}
