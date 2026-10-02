import * as SecureStore from 'expo-secure-store';
import { Platform } from 'react-native';

const accessKey = 'yonababy.accessToken';
const refreshKey = 'yonababy.refreshToken';

let webAccessToken: string | null = null;
let webRefreshToken: string | null = null;

export async function saveTokens(
  accessToken: string,
  refreshToken: string,
): Promise<void> {
  if (Platform.OS === 'web') {
    webAccessToken = accessToken;
    webRefreshToken = refreshToken;
    return;
  }
  await SecureStore.setItemAsync(accessKey, accessToken);
  await SecureStore.setItemAsync(refreshKey, refreshToken);
}

export async function readTokens(): Promise<{
  accessToken: string | null;
  refreshToken: string | null;
}> {
  if (Platform.OS === 'web') {
    return { accessToken: webAccessToken, refreshToken: webRefreshToken };
  }
  const [accessToken, refreshToken] = await Promise.all([
    SecureStore.getItemAsync(accessKey),
    SecureStore.getItemAsync(refreshKey),
  ]);
  return { accessToken, refreshToken };
}

export async function clearTokens(): Promise<void> {
  webAccessToken = null;
  webRefreshToken = null;
  if (Platform.OS === 'web') {
    return;
  }
  await SecureStore.deleteItemAsync(accessKey);
  await SecureStore.deleteItemAsync(refreshKey);
}
