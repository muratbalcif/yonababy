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
  closePregnancy as closePregnancyRequest,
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
import { defaultContentPreferences } from './pregnancy-draft';
import { loadOnboarding, storeOnboarding } from './onboarding-session';
import { clearCachedOnboarding } from './pregnancy-store';
import type {
  CalendarDate,
  ContentPreferences,
  PregnancyDateKind,
  PregnancyProfile,
} from '@yonababy/shared';

type AuthStatus = 'loading' | 'anonymous' | 'ready';

type AuthContextValue = {
  status: AuthStatus;
  user: MeResult | null;
  onboarded: boolean | null;
  pregnancy: PregnancyProfile | null;
  preferences: ContentPreferences;
  error: string | null;
  busy: boolean;
  clearError: () => void;
  signIn: (email: string, password: string) => Promise<boolean>;
  createAccount: (email: string, password: string) => Promise<boolean>;
  continueAsGuest: () => Promise<boolean>;
  continueWithGoogle: (idToken: string) => Promise<boolean>;
  linkGoogle: (idToken: string) => Promise<boolean>;
  saveProfile: (displayName: string) => Promise<boolean>;
  saveOnboarding: (input: {
    kind: PregnancyDateKind;
    date: CalendarDate;
    preferences: ContentPreferences;
  }) => Promise<boolean>;
  closePregnancy: () => Promise<void>;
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
  const [onboarded, setOnboarded] = useState<boolean | null>(null);
  const [pregnancy, setPregnancy] = useState<PregnancyProfile | null>(null);
  const [preferences, setPreferences] = useState<ContentPreferences>(defaultContentPreferences);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const rememberOnboarding = useCallback((next: Awaited<ReturnType<typeof loadOnboarding>>) => {
    setOnboarded(next.onboarded);
    setPregnancy(next.pregnancy);
    setPreferences(next.preferences);
  }, []);

  const applySession = useCallback(
    async (
      nextUser: AuthUser,
      tokens: { accessToken: string; refreshToken: string },
    ) => {
      await saveTokens(tokens.accessToken, tokens.refreshToken);
      setAccessToken(tokens.accessToken);
      const me = await fetchMe(tokens.accessToken);
      const sessionUser = me ?? { ...nextUser, deletionRequest: null };
      setUser(sessionUser);
      rememberOnboarding(await loadOnboarding(tokens.accessToken, sessionUser.id, sessionUser.status));
      setStatus('ready');
    },
    [rememberOnboarding],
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
          rememberOnboarding(await loadOnboarding(token, me.id, me.status));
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
          rememberOnboarding(
            await loadOnboarding(refreshed.tokens.accessToken, me.id, me.status),
          );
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
  }, [rememberOnboarding]);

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
      onboarded,
      pregnancy,
      preferences,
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
      saveOnboarding: (input) =>
        run(async () => {
          const stored = await readTokens();
          const token = accessToken ?? stored.accessToken;
          const current = user ?? (token ? await fetchMe(token) : null);
          if (!token || !current) {
            throw new Error('Önce giriş yap.');
          }
          if (!accessToken) {
            setAccessToken(token);
          }
          if (!user) {
            setUser(current);
          }
          rememberOnboarding(await storeOnboarding(token, current.id, input));
        }),
      closePregnancy: async () => {
        const stored = await readTokens();
        const token = accessToken ?? stored.accessToken;
        const current = user ?? (token ? await fetchMe(token) : null);
        if (!token || !current) {
          throw new Error('Önce giriş yap.');
        }
        await closePregnancyRequest(token);
        await clearCachedOnboarding(current.id);
        setPregnancy(null);
        setOnboarded(current.status !== 'guest');
      },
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
          setOnboarded(null);
          setPregnancy(null);
          setPreferences(defaultContentPreferences);
          setStatus('anonymous');
        }),
      reportError: (message: string) => setError(message),
    }),
    [accessToken, applySession, busy, error, onboarded, preferences, pregnancy, rememberOnboarding, run, status, user],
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
