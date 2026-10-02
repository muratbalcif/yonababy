import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react';
import {
  AuthRequestError,
  cancelDeletion,
  createGuest,
  fetchMe,
  linkGoogleAccount,
  login,
  logout,
  refreshSession,
  register,
  requestDeletion,
  signInWithGoogle,
  updateProfile,
  upgradeGuest,
  type AuthUser,
  type DeletionRequest,
  type MeResult,
} from './auth-api';
import { clearTokens, readTokens, saveTokens } from './token-store';
import { keepStoredSessionOnRestoreFailure } from './identity-rules';

type AuthStatus = 'loading' | 'anonymous' | 'ready';

type AuthContextValue = {
  status: AuthStatus;
  user: MeResult | null;
  error: string | null;
  busy: boolean;
  clearError: () => void;
  signIn: (email: string, password: string) => Promise<boolean>;
  createAccount: (email: string, password: string) => Promise<boolean>;
  continueAsGuest: () => Promise<boolean>;
  continueWithGoogle: (idToken: string) => Promise<boolean>;
  linkGoogle: (idToken: string) => Promise<boolean>;
  saveProfile: (displayName: string) => Promise<boolean>;
  submitDeletionRequest: () => Promise<DeletionRequest | null>;
  cancelDeletionRequest: () => Promise<boolean>;
  signOut: () => Promise<boolean>;
  reportError: (message: string) => void;
};

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [status, setStatus] = useState<AuthStatus>('loading');
  const [user, setUser] = useState<MeResult | null>(null);
  const [accessToken, setAccessToken] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const applySession = useCallback(
    async (
      nextUser: AuthUser,
      tokens: { accessToken: string; refreshToken: string },
    ) => {
      await saveTokens(tokens.accessToken, tokens.refreshToken);
      setAccessToken(tokens.accessToken);
      const me = await fetchMe(tokens.accessToken);
      setUser(me ?? { ...nextUser, deletionRequest: null });
      setStatus('ready');
    },
    [],
  );

  useEffect(() => {
    let active = true;
    async function restore() {
      try {
        const stored = await readTokens();
        if (!stored.refreshToken) {
          if (active) setStatus('anonymous');
          return;
        }
        let token = stored.accessToken;
        if (!token) {
          const refreshed = await refreshSession(stored.refreshToken);
          token = refreshed.tokens.accessToken;
          await saveTokens(token, refreshed.tokens.refreshToken);
        }
        try {
          const me = await fetchMe(token);
          if (!active) return;
          setAccessToken(token);
          setUser(me);
          setStatus('ready');
        } catch {
          const refreshed = await refreshSession(stored.refreshToken);
          const me = await fetchMe(refreshed.tokens.accessToken);
          if (!active) return;
          await saveTokens(
            refreshed.tokens.accessToken,
            refreshed.tokens.refreshToken,
          );
          setAccessToken(refreshed.tokens.accessToken);
          setUser(me);
          setStatus('ready');
        }
      } catch (error) {
        const httpStatus = error instanceof AuthRequestError ? error.status : 500;
        if (active && keepStoredSessionOnRestoreFailure(httpStatus)) {
          setError('Bağlantı kurulamadı. Kayıtlı oturum silinmedi.');
          setStatus('anonymous');
          return;
        }
        await clearTokens();
        if (active) {
          setAccessToken(null);
          setUser(null);
          setStatus('anonymous');
        }
      }
    }
    void restore();
    return () => {
      active = false;
    };
  }, []);

  const run = useCallback(async (work: () => Promise<void>) => {
    setBusy(true);
    setError(null);
    try {
      await work();
      return true;
    } catch (caught) {
      setError(
        caught instanceof Error ? caught.message : 'İşlem tamamlanamadı.',
      );
      return false;
    } finally {
      setBusy(false);
    }
  }, []);

  const value = useMemo<AuthContextValue>(
    () => ({
      status,
      user,
      error,
      busy,
      clearError: () => setError(null),
      signIn: (email, password) =>
        run(async () => {
          const result = await login(email, password);
          await applySession(result.user, result.tokens);
        }),
      createAccount: (email, password) =>
        run(async () => {
          const result =
            user?.status === 'guest' && accessToken
              ? await upgradeGuest(accessToken, {
                  method: 'password',
                  email,
                  password,
                })
              : await register(email, password);
          await applySession(result.user, result.tokens);
        }),
      continueAsGuest: () =>
        run(async () => {
          const result = await createGuest();
          await applySession(result.user, result.tokens);
        }),
      continueWithGoogle: (idToken) =>
        run(async () => {
          const result =
            user?.status === 'guest' && accessToken
              ? await upgradeGuest(accessToken, { method: 'google', idToken })
              : await signInWithGoogle(idToken);
          await applySession(result.user, result.tokens);
        }),
      linkGoogle: (idToken) =>
        run(async () => {
          if (!accessToken) {
            throw new Error('Önce giriş yap.');
          }
          const result = await linkGoogleAccount(accessToken, idToken);
          await applySession(result.user, result.tokens);
        }),
      saveProfile: (displayName) =>
        run(async () => {
          if (!accessToken) {
            throw new Error('Önce giriş yap.');
          }
          const profile = await updateProfile(accessToken, { displayName });
          setUser((current) =>
            current ? { ...current, ...profile } : { ...profile, deletionRequest: null },
          );
        }),
      cancelDeletionRequest: () =>
        run(async () => {
          if (!accessToken) {
            throw new Error('Önce giriş yap.');
          }
          await cancelDeletion(accessToken);
          setUser(await fetchMe(accessToken));
        }),
      submitDeletionRequest: async () => {
        if (!accessToken) return null;
        setBusy(true);
        setError(null);
        try {
          const deletion = await requestDeletion(accessToken);
          setUser((current) =>
            current ? { ...current, deletionRequest: deletion } : current,
          );
          return deletion;
        } catch (caught) {
          setError(
            caught instanceof Error ? caught.message : 'İşlem tamamlanamadı.',
          );
          return null;
        } finally {
          setBusy(false);
        }
      },
      signOut: () =>
        run(async () => {
          const stored = await readTokens();
          if (stored.refreshToken) {
            await logout(stored.refreshToken);
          }
          await clearTokens();
          setAccessToken(null);
          setUser(null);
          setStatus('anonymous');
        }),
      reportError: (message: string) => setError(message),
    }),
    [accessToken, applySession, busy, error, run, status, user],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const value = useContext(AuthContext);
  if (!value) {
    throw new Error('AuthProvider eksik');
  }
  return value;
}
