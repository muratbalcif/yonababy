import type { WeekDevelopment, WeekDevelopmentView, WeekSizeView } from '@yonababy/shared';
import * as SecureStore from 'expo-secure-store';
import { Platform } from 'react-native';
import { getApiBaseUrl } from '@/config/env';
import { AuthRequestError, refreshSession } from '@/features/identity/auth-api';
import { readTokens, saveTokens } from '@/features/identity/token-store';
import {
  clearWeekCache,
  parseWeekCache,
  readWeekCache,
  weekCacheKey,
  writeWeekCache,
  type WeekCacheStore,
} from './week-cache';
import type { WeekSettle } from './week-view';

const memory: WeekCacheStore = new Map();

export async function fetchWeekDevelopment(
  accessToken: string | null,
  week: number,
  userId: string,
): Promise<WeekDevelopmentView> {
  const token = accessToken ?? (await refreshedAccessToken());
  try {
    return await requestWeek(token, week, userId);
  } catch (error) {
    if (!(error instanceof AuthRequestError) || error.status !== 401) {
      throw error;
    }
    return requestWeek(await refreshedAccessToken(), week, userId);
  }
}

export async function loadWeekNote(userId: string, week: number): Promise<WeekSettle> {
  const loaded = await loadWeekBundle(userId, week);
  return loaded.note;
}

export async function loadWeekBundle(
  userId: string,
  week: number,
): Promise<{ note: WeekSettle; size: WeekSizeView | null }> {
  try {
    const token = (await readTokens()).accessToken;
    const view = await fetchWeekDevelopment(token, week, userId);
    return {
      note: { type: 'success', view },
      size: view.week === week ? view.size : null,
    };
  } catch (error) {
    const offline = error instanceof AuthRequestError && error.status === null;
    return {
      note: {
        type: offline ? 'offline' : 'error',
        cached: await readCachedWeek(userId, week),
      },
      size: null,
    };
  }
}

async function requestWeek(
  accessToken: string,
  week: number,
  userId: string,
): Promise<WeekDevelopmentView> {
  let response: Response;
  try {
    response = await fetch(`${getApiBaseUrl()}/api/v1/pregnancy/weeks/${week}`, {
      headers: { authorization: `Bearer ${accessToken}` },
    });
  } catch {
    throw new AuthRequestError('Bağlantı kurulamadı.', null);
  }
  if (response.status === 204) {
    await clearCachedWeek(userId, week);
    return { week, currentWeek: null, timing: 'unknown', content: null, size: null };
  }
  if (!response.ok) {
    throw new AuthRequestError('Gelişim notu alınamadı.', response.status);
  }
  const view = (await response.json()) as WeekDevelopmentView;
  if (view.week !== week || (view.content !== null && view.content.week !== week)) {
    throw new AuthRequestError('Gelişim notu alınamadı.', response.status);
  }
  const size = view.size ?? null;
  if (!view.content || view.content.sources.length === 0) {
    await clearCachedWeek(userId, week);
    return { ...view, content: null, size };
  }
  await cacheWeek(userId, view.content);
  return { ...view, size };
}

async function refreshedAccessToken(): Promise<string> {
  const stored = await readTokens();
  if (!stored.refreshToken) {
    throw new AuthRequestError('Gelişim notu alınamadı.', 401);
  }
  const refreshed = await refreshSession(stored.refreshToken);
  await saveTokens(refreshed.tokens.accessToken, refreshed.tokens.refreshToken);
  return refreshed.tokens.accessToken;
}

export async function readCachedWeek(userId: string, week: number): Promise<WeekDevelopment | null> {
  const remembered = readWeekCache(memory, userId, week);
  if (remembered) {
    return remembered;
  }
  if (Platform.OS === 'web') {
    return null;
  }
  const raw = await SecureStore.getItemAsync(weekCacheKey(userId, week));
  if (!raw) {
    return null;
  }
  const parsed = parseWeekCache(raw, week);
  if (!parsed) {
    return null;
  }
  writeWeekCache(memory, userId, parsed);
  return parsed;
}

async function cacheWeek(userId: string, content: WeekDevelopment) {
  writeWeekCache(memory, userId, content);
  if (Platform.OS === 'web') {
    return;
  }
  await SecureStore.setItemAsync(weekCacheKey(userId, content.week), JSON.stringify(content));
  await SecureStore.deleteItemAsync(legacyWeekKey(content.week));
}

async function clearCachedWeek(userId: string, week: number) {
  clearWeekCache(memory, userId, week);
  if (Platform.OS === 'web') {
    return;
  }
  await SecureStore.deleteItemAsync(weekCacheKey(userId, week));
  await SecureStore.deleteItemAsync(legacyWeekKey(week));
}

function legacyWeekKey(week: number) {
  return `yonababy.week.${week}`;
}
