import { useEffect, useRef } from 'react';
import { Platform, Text } from 'react-native';
import * as Google from 'expo-auth-session/providers/google';
import { colors, typography } from '@/theme/tokens';
import { ActionButton } from './auth-ui';
import { googlePromptOutcome } from './identity-rules';

type GoogleIds = {
  web: string;
  ios: string;
  android: string;
};

function googleIds(): GoogleIds {
  return {
    web: process.env.EXPO_PUBLIC_GOOGLE_WEB_CLIENT_ID ?? '',
    ios: process.env.EXPO_PUBLIC_GOOGLE_IOS_CLIENT_ID ?? '',
    android: process.env.EXPO_PUBLIC_GOOGLE_ANDROID_CLIENT_ID ?? '',
  };
}

export function isGoogleConfigured(): boolean {
  const ids = googleIds();
  if (Platform.OS === 'ios') {
    return ids.ios.length > 0 && ids.web.length > 0;
  }
  if (Platform.OS === 'android') {
    return ids.android.length > 0 && ids.web.length > 0;
  }
  return ids.web.length > 0;
}

export function GoogleContinue({
  disabled,
  onIdToken,
  onError,
}: {
  disabled?: boolean;
  onIdToken: (idToken: string) => void;
  onError: (message: string) => void;
}) {
  if (!isGoogleConfigured()) {
    return (
      <Text
        style={{
          color: colors.muted,
          fontSize: typography.body,
          marginTop: 16,
        }}
      >
        Google girişi yapılandırılmadı. Sahte giriş yapılmaz.
      </Text>
    );
  }
  return (
    <ConfiguredGoogle
      disabled={disabled}
      onError={onError}
      onIdToken={onIdToken}
    />
  );
}

function ConfiguredGoogle({
  disabled,
  onIdToken,
  onError,
}: {
  disabled?: boolean;
  onIdToken: (idToken: string) => void;
  onError: (message: string) => void;
}) {
  const ids = googleIds();
  const [request, response, promptAsync] = Google.useAuthRequest({
    webClientId: ids.web,
    iosClientId: ids.ios || undefined,
    androidClientId: ids.android || undefined,
  });
  const handled = useRef(response);
  const onIdTokenRef = useRef(onIdToken);
  const onErrorRef = useRef(onError);

  useEffect(() => {
    onIdTokenRef.current = onIdToken;
    onErrorRef.current = onError;
  }, [onError, onIdToken]);

  useEffect(() => {
    if (!response || handled.current === response) {
      return;
    }
    handled.current = response;
    if (response.type === 'cancel' || response.type === 'dismiss') {
      onErrorRef.current('Google girişi iptal edildi.');
      return;
    }
    if (response.type !== 'success' && response.type !== 'error') {
      return;
    }
    const idToken =
      response.type === 'success'
        ? (response.authentication?.idToken ?? response.params.id_token)
        : undefined;
    const outcome = googlePromptOutcome(
      response.type,
      typeof idToken === 'string' ? idToken : undefined,
    );
    if (outcome === 'error') {
      onErrorRef.current(
        response.type === 'error'
          ? 'Google girişi tamamlanamadı.'
          : 'Google kimlik belirteci alınamadı.',
      );
      return;
    }
    if (outcome === 'token' && typeof idToken === 'string') {
      onIdTokenRef.current(idToken);
    }
  }, [response]);

  return (
    <ActionButton
      disabled={disabled || !request}
      label="Google ile devam et"
      onPress={() => {
        void promptAsync();
      }}
    />
  );
}
