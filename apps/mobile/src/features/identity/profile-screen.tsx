import { useState } from 'react';
import { router } from 'expo-router';
import { Screen, Title } from '@/components/screen';
import { useAuth } from './auth-context';
import { ActionButton, Field, InlineError } from './auth-ui';

export function ProfileScreen() {
  const auth = useAuth();
  const [displayName, setDisplayName] = useState(auth.user?.displayName ?? '');
  const guest = auth.user?.status === 'guest';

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
      {guest ? (
        <ActionButton label="Hesap oluştur" onPress={() => router.push('/register')} />
      ) : (
        <ActionButton
          label="Google hesabını bağla"
          onPress={() => router.push('/link-account')}
        />
      )}
      <ActionButton
        label="Hesap silme talebi"
        onPress={() => router.push('/delete-account')}
      />
      <ActionButton
        disabled={auth.busy}
        label="Çıkış"
        onPress={() => {
          void auth.signOut().then((done) => {
            if (done) {
              router.replace('/');
            }
          });
        }}
      />
      <ActionButton label="Geri dön" onPress={() => router.back()} />
    </Screen>
  );
}
