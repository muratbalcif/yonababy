import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
  type ReactNode,
} from 'react';
import { AppState } from 'react-native';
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
import {
  accountAction,
  authFailureMessage,
  canStartAuthRequest,
  canStartNewSession,
  keepStoredSessionOnRestoreFailure,
  offlineSessionCopy,
  shouldRefreshSession,
} from './identity-rules';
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
  heldOffline: boolean;
  clearError: () => void;
  retrySession: () => Promise<boolean>;
  releaseHeldSession: () => Promise<void>;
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
  const [heldOffline, setHeldOffline] = useState(false);
  const heldRef = useRef(false);
  const busyRef = useRef(false);
  const restoreChain = useRef(Promise.resolve());
  const inFlight = useRef(false);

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

  const restoreStoredSession = useCallback(
    (shouldApply: () => boolean): Promise<'ready' | 'anonymous' | 'offline'> => {
      const run = restoreChain.current.then(async (): Promise<'ready' | 'anonymous' | 'offline'> => {
      try {
        const stored = await readTokens();
        if (!stored.refreshToken) {
          if (shouldApply()) {
            setHeldOffline(false);
            setStatus('anonymous');
          }
          return 'anonymous';
        }
        let alreadyRefreshed = false;
        let token = stored.accessToken;
        if (!token && shouldRefreshSession({ reason: 'missing-token', alreadyRefreshed })) {
          alreadyRefreshed = true;
          const refreshed = await refreshSession(stored.refreshToken);
          token = refreshed.tokens.accessToken;
          await saveTokens(token, refreshed.tokens.refreshToken);
        }
        if (!token) {
          throw new AuthRequestError('Kimlik doğrulanamadı.', 401);
        }
        try {
          const me = await fetchMe(token);
          if (!shouldApply()) return 'anonymous';
          setAccessToken(token);
          setUser(me);
          rememberOnboarding(await loadOnboarding(token, me.id, me.status));
          setHeldOffline(false);
          setError(null);
          setStatus('ready');
          return 'ready';
        } catch (error) {
          const status = error instanceof AuthRequestError ? error.status : 500;
          if (!shouldRefreshSession({
            reason: status === 401 ? 'unauthorized' : 'other',
            alreadyRefreshed,
          })) {
            throw error;
          }
          const refreshed = await refreshSession(stored.refreshToken);
          const me = await fetchMe(refreshed.tokens.accessToken);
          if (!shouldApply()) return 'anonymous';
          await saveTokens(refreshed.tokens.accessToken, refreshed.tokens.refreshToken);
          setAccessToken(refreshed.tokens.accessToken);
          setUser(me);
          rememberOnboarding(
            await loadOnboarding(refreshed.tokens.accessToken, me.id, me.status),
          );
          setHeldOffline(false);
          setError(null);
          setStatus('ready');
          return 'ready';
        }
      } catch (caught) {
        const httpStatus = caught instanceof AuthRequestError ? caught.status : 500;
        if (keepStoredSessionOnRestoreFailure(httpStatus)) {
          if (shouldApply()) {
            setError(offlineSessionCopy.held);
            setHeldOffline(true);
            setStatus('anonymous');
          }
          return 'offline';
        }
        await clearTokens();
        if (shouldApply()) {
          setAccessToken(null);
          setUser(null);
          setHeldOffline(false);
          setStatus('anonymous');
        }
        return 'anonymous';
      }
      });
      restoreChain.current = run.then(
        () => undefined,
        () => undefined,
      );
      return run;
    },
    [rememberOnboarding],
  );

  useEffect(() => {
    heldRef.current = heldOffline;
    busyRef.current = busy;
  }, [busy, heldOffline]);

  useEffect(() => {
    let active = true;
    void Promise.resolve().then(() => {
      if (active) {
        void restoreStoredSession(() => active);
      }
    });
    return () => {
      active = false;
    };
  }, [restoreStoredSession]);

  useEffect(() => {
    const subscription = AppState.addEventListener('change', (next) => {
      if (next !== 'active' || !heldRef.current || busyRef.current) {
        return;
      }
      void restoreStoredSession(() => true);
    });
    return () => subscription.remove();
  }, [restoreStoredSession]);

  const run = useCallback(async (work: () => Promise<void>) => {
    if (!canStartAuthRequest(inFlight.current)) {
      return false;
    }
    inFlight.current = true;
    setBusy(true);
    setError(null);
    try {
      await work();
      return true;
    } catch (caught) {
      if (caught instanceof AuthRequestError) {
        setError(authFailureMessage(caught.status, caught.message));
      } else {
        setError(caught instanceof Error ? caught.message : 'İşlem tamamlanamadı.');
      }
      return false;
    } finally {
      inFlight.current = false;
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
      heldOffline,
      clearError: () => setError(null),
      retrySession: () =>
        run(async () => {
          const result = await restoreStoredSession(() => true);
          if (result === 'offline') {
            throw new Error(offlineSessionCopy.held);
          }
        }),
      releaseHeldSession: async () => {
        await run(async () => {
          await clearTokens();
          setAccessToken(null);
          setUser(null);
          setHeldOffline(false);
          setError(null);
          setStatus('anonymous');
        });
      },
      signIn: (email, password) =>
        run(async () => {
          if (!canStartNewSession(heldOffline)) {
            throw new Error(offlineSessionCopy.blocked);
          }
          const result = await login(email, password);
          await applySession(result.user, result.tokens);
        }),
      createAccount: (email, password) =>
        run(async () => {
          if (!canStartNewSession(heldOffline)) {
            throw new Error(offlineSessionCopy.blocked);
          }
          const result =
            accountAction(user?.status ?? null, Boolean(accessToken)) === 'upgrade' && accessToken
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
          if (!canStartNewSession(heldOffline)) {
            throw new Error(offlineSessionCopy.blocked);
          }
          const result = await createGuest();
          await applySession(result.user, result.tokens);
        }),
      continueWithGoogle: (idToken) =>
        run(async () => {
          if (!canStartNewSession(heldOffline)) {
            throw new Error(offlineSessionCopy.blocked);
          }
          const result =
            accountAction(user?.status ?? null, Boolean(accessToken)) === 'upgrade' && accessToken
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
    [accessToken, applySession, busy, error, heldOffline, onboarded, preferences, pregnancy, rememberOnboarding, restoreStoredSession, run, status, user],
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
