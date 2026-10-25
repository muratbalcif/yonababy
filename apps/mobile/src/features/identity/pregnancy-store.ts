import * as SecureStore from 'expo-secure-store';
import { Platform } from 'react-native';
import { parseOnboardingCache } from './pregnancy-draft';
import type { OnboardingCache } from './pregnancy-draft';

const memory = new Map<string, string>();

function storageKey(userId: string) {
  return `yonababy.onboarding.${userId}`;
}

export async function cacheOnboarding(userId: string, record: OnboardingCache) {
  const raw = JSON.stringify(record);
  memory.set(userId, raw);
  if (Platform.OS === 'web') {
    return;
  }
  await SecureStore.setItemAsync(storageKey(userId), raw);
}

export async function clearCachedOnboarding(userId: string): Promise<void> {
  memory.delete(userId);
  if (Platform.OS === 'web') {
    return;
  }
  await SecureStore.deleteItemAsync(storageKey(userId));
}

export async function readCachedOnboarding(userId: string): Promise<OnboardingCache | null> {
  if (Platform.OS !== 'web') {
    const stored = await SecureStore.getItemAsync(storageKey(userId));
    if (stored) {
      memory.set(userId, stored);
    }
  }
  return parseOnboardingCache(memory.get(userId) ?? null);
}
