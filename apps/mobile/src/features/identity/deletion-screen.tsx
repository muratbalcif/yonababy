import { Text } from 'react-native';
import { router } from 'expo-router';
import { Screen, Title } from '@/components/screen';
import { colors, typography } from '@/theme/tokens';
import { useAuth } from './auth-context';
import { ActionButton, InlineError } from './auth-ui';

export function DeletionScreen() {
  const auth = useAuth();
  const request = auth.user?.deletionRequest;

  return (
    <Screen>
      <Title>Hesap silme talebi</Title>
      <Text style={{ color: colors.muted, fontSize: typography.body }}>
        Bu işlem hesabı silmez. Talep kaydedilir ve operasyonel süreçle
        tamamlanır.
      </Text>
      {request ? (
        <Text
          style={{
            color: colors.text,
            fontSize: typography.body,
            marginTop: 16,
          }}
        >
          Talep durumu: {request.status}. Tarih: {request.requestedAt}
        </Text>
      ) : null}
      {auth.error ? <InlineError>{auth.error}</InlineError> : null}
      <ActionButton
        disabled={auth.busy}
        emphasis="danger"
        label="Silme talebi oluştur"
        onPress={() => {
          void auth.submitDeletionRequest();
        }}
      />
      {request?.status === 'pending' ? (
        <ActionButton
          disabled={auth.busy}
          label="Talebi iptal et"
          onPress={() => {
            void auth.cancelDeletionRequest();
          }}
        />
      ) : null}
      <ActionButton label="Geri dön" onPress={() => router.back()} />
    </Screen>
  );
}
