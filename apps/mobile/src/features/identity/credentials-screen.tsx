import { useState } from 'react';
import { StyleSheet, Text } from 'react-native';
import { router } from 'expo-router';
import { Screen } from '@/components/screen';
import { colors, spacing, typography } from '@/theme/tokens';
import { useAuth } from './auth-context';
import { ActionButton, AuthFooter, Field, InlineError, TextLink } from './auth-ui';
import { GoogleContinue } from './google-continue';
import { credentialFieldErrors } from './identity-rules';

export function CredentialsScreen({ mode }: { mode: 'login' | 'register' }) {
  const auth = useAuth();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [emailError, setEmailError] = useState<string | null>(null);
  const [passwordError, setPasswordError] = useState<string | null>(null);
  const login = mode === 'login';

  function finish(ok: boolean) {
    if (ok) {
      router.replace(login ? '/' : '/setup');
    }
  }

  async function submit() {
    const fields = credentialFieldErrors(email, password);
    setEmailError(fields.email);
    setPasswordError(fields.password);
    if (fields.email || fields.password) {
      return;
    }
    const ok = login ? await auth.signIn(email, password) : await auth.createAccount(email, password);
    finish(ok);
  }

  return (
    <Screen align="start">
      <TextLink align="start" disabled={auth.busy} label="Geri" onPress={() => router.back()} />
      <Text style={styles.title}>{login ? 'Giriş yap' : 'Hesabını oluştur'}</Text>
      <Text style={styles.body}>
        {login
          ? 'E-postanla veya Google ile devam edebilirsin.'
          : 'Yolculuğunu güvene saklamak için hesabını oluştur.'}
      </Text>
      {mode === 'register' && auth.user?.status === 'guest' ? (
        <Text style={styles.body}>Misafir kaydın bu hesaba bağlanır. Veriler aynı kullanıcıda kalır.</Text>
      ) : null}
      {login && auth.user?.status === 'guest' ? (
        <Text style={styles.body}>Var olan bir hesaba giriş, misafir verisini o hesaba taşımaz.</Text>
      ) : null}
      <GoogleContinue
        disabled={auth.busy}
        onError={auth.reportError}
        onIdToken={(idToken) => {
          void (async () => {
            const ok = await auth.continueWithGoogle(idToken);
            finish(ok);
          })();
        }}
      />
      <Text style={styles.or}>veya</Text>
      <Field
        autoComplete="email"
        error={emailError}
        keyboardType="email-address"
        label="E-posta adresi"
        onChangeText={setEmail}
        textContentType="emailAddress"
        value={email}
      />
      <Field
        autoComplete={login ? 'password' : 'new-password'}
        error={passwordError}
        hint={login ? undefined : 'En az 12 karakter; harf ve rakam birlikte.'}
        label="Parola"
        onChangeText={setPassword}
        secureTextEntry
        textContentType={login ? 'password' : 'newPassword'}
        value={password}
      />
      {login ? (
        <TextLink
          disabled={auth.busy}
          label="Parolamı unuttum"
          onPress={() => router.push('/forgot-password')}
        />
      ) : null}
      {auth.error ? <InlineError>{auth.error}</InlineError> : null}
      <ActionButton
        busy={auth.busy}
        emphasis="primary"
        label={login ? 'Giriş yap' : 'Hesap oluştur'}
        onPress={() => {
          void submit();
        }}
      />
      {login ? (
        <TextLink disabled={auth.busy} label="Misafir olarak devam et" onPress={() => router.push('/guest')} />
      ) : null}
      <AuthFooter
        actionLabel={login ? 'Hesap oluştur' : 'Giriş yap'}
        disabled={auth.busy}
        onPress={() => router.replace(login ? '/register' : '/login')}
        prompt={login ? 'Hesabın yok mu?' : 'Zaten hesabın var mı?'}
      />
    </Screen>
  );
}

const styles = StyleSheet.create({
  title: {
    color: colors.textPrimary,
    fontSize: typography.title,
    fontWeight: '600',
    lineHeight: typography.titleLine,
    marginTop: spacing.md,
  },
  body: {
    color: colors.textSecondary,
    fontSize: typography.body,
    lineHeight: typography.bodyLine,
    marginTop: spacing.md,
  },
  or: {
    color: colors.textSecondary,
    fontSize: typography.body,
    marginTop: spacing.lg,
    textAlign: 'center',
  },
});
