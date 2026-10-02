import { useState } from 'react';
import { router } from 'expo-router';
import { Screen, Title } from '@/components/screen';
import { useAuth } from './auth-context';
import { ActionButton, Field, InlineError } from './auth-ui';

export function ProfileScreen() {
  const auth = useAuth();
  const [displayName, setDisplayName] = useState(auth.user?.displayName ?? '');

  return (
    <Screen>
      <Title>Profil</Title>
      <Field label="Görünen ad" onChangeText={setDisplayName} value={displayName} />
      {auth.error ? <InlineError>{auth.error}</InlineError> : null}
      <ActionButton
        disabled={auth.busy}
        emphasis="primary"
        label="Kaydet"
        onPress={() => {
          void auth.saveProfile(displayName);
        }}
      />
      <ActionButton label="Geri dön" onPress={() => router.back()} />
    </Screen>
  );
}
