import type { WeekDevelopment, WeekDevelopmentView } from '@yonababy/shared';
import * as SecureStore from 'expo-secure-store';
import { Platform } from 'react-native';
import { getApiBaseUrl } from '@/config/env';
import { AuthRequestError, refreshSession } from '@/features/identity/auth-api';
import { readTokens, saveTokens } from '@/features/identity/token-store';

const memory = new Map<number, WeekDevelopment>();

export async function fetchWeekDevelopment(
  accessToken: string | null,
  week: number,
): Promise<WeekDevelopmentView> {
  const token = accessToken ?? (await refreshedAccessToken());
  try {
    return await requestWeek(token, week);
  } catch (error) {
    if (!(error instanceof AuthRequestError) || error.status !== 401) {
      throw error;
    }
    return requestWeek(await refreshedAccessToken(), week);
  }
}

async function requestWeek(accessToken: string, week: number): Promise<WeekDevelopmentView> {
  let response: Response;
  try {
    response = await fetch(`${getApiBaseUrl()}/api/v1/pregnancy/weeks/${week}`, {
      headers: { authorization: `Bearer ${accessToken}` },
    });
  } catch {
    throw new AuthRequestError('Bağlantı kurulamadı.', null);
  }
  if (!response.ok) {
    let message = 'Gelişim notu alınamadı.';
    try {
      const body = (await response.json()) as { message?: unknown };
      if (typeof body.message === 'string' && body.message.length > 0) {
        message = body.message;
      }
    } catch {
      message = 'Gelişim notu alınamadı.';
    }
    throw new AuthRequestError(message, response.status);
  }
  const view = (await response.json()) as WeekDevelopmentView;
  if (view.content) {
    await cacheWeek(view.content);
  }
  return view;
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

export async function readCachedWeek(week: number): Promise<WeekDevelopment | null> {
  const remembered = memory.get(week);
  if (remembered) {
    return remembered;
  }
  if (Platform.OS === 'web') {
    return null;
  }
  const raw = await SecureStore.getItemAsync(storageKey(week));
  if (!raw) {
    return null;
  }
  try {
    const parsed = JSON.parse(raw) as WeekDevelopment;
    if (parsed.week !== week || parsed.sources.length === 0) {
      return null;
    }
    memory.set(week, parsed);
    return parsed;
  } catch {
    return null;
  }
}

async function cacheWeek(content: WeekDevelopment) {
  memory.set(content.week, content);
  if (Platform.OS === 'web') {
    return;
  }
  await SecureStore.setItemAsync(storageKey(content.week), JSON.stringify(content));
}

function storageKey(week: number) {
  return `yonababy.week.${week}`;
}
