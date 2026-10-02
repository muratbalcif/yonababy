import { useState } from 'react';
import { Text } from 'react-native';
import { router } from 'expo-router';
import { Screen, Title } from '@/components/screen';
import { colors, typography } from '@/theme/tokens';
import { requestPasswordReset } from './auth-api';
import { ActionButton, Field, InlineError, InlineNote } from './auth-ui';

export function ForgotPasswordScreen() {
  const [email, setEmail] = useState('');
  const [message, setMessage] = useState<string | null>(null);
  const [failed, setFailed] = useState(false);
  const [busy, setBusy] = useState(false);

  return (
    <Screen>
      <Title>Parola sıfırlama</Title>
      <Text style={{ color: colors.muted, fontSize: typography.body }}>
        E-posta gönderimi yapılandırılmadıysa bu ekran sıfırlama yapılmış gibi
        davranmaz.
      </Text>
      <Field label="E-posta" onChangeText={setEmail} value={email} />
      {message ? (
        failed ? (
          <InlineError>{message}</InlineError>
        ) : (
          <InlineNote>{message}</InlineNote>
        )
      ) : null}
      <ActionButton
        disabled={busy}
        emphasis="primary"
        label="Sıfırlama iste"
        onPress={() => {
          setBusy(true);
          void requestPasswordReset(email)
            .then((result) => {
              setFailed(result.status >= 400);
              setMessage(result.message);
            })
            .finally(() => {
              setBusy(false);
            });
        }}
      />
      <ActionButton label="Girişe dön" onPress={() => router.back()} />
    </Screen>
  );
}
