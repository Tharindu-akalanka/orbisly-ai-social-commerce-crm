import * as SecureStore from 'expo-secure-store';
import { Platform } from 'react-native';

const TOKEN_KEY = 'orbisly_crm_auth_token';
const BASE_URL_KEY = 'orbisly_crm_base_url';
const USER_KEY = 'orbisly_crm_user';
const AUTO_REPLY_KEY = 'orbisly_crm_auto_reply';

// In-memory fallback for environments where SecureStore isn't available
const memoryStorage: Record<string, string> = {};

export async function saveItem(key: string, value: string): Promise<void> {
  if (Platform.OS === 'web') {
    if (key === TOKEN_KEY) { memoryStorage[key] = value; return; }
    try {
      localStorage.setItem(key, value);
    } catch {
      memoryStorage[key] = value;
    }
    return;
  }
  try {
    await SecureStore.setItemAsync(key, value);
  } catch {
    memoryStorage[key] = value;
  }
}

export async function getItem(key: string): Promise<string | null> {
  if (Platform.OS === 'web') {
    if (key === TOKEN_KEY) return memoryStorage[key] ?? null;
    try {
      return localStorage.getItem(key);
    } catch {
      return memoryStorage[key] ?? null;
    }
  }
  try {
    return await SecureStore.getItemAsync(key);
  } catch {
    return memoryStorage[key] ?? null;
  }
}

export async function deleteItem(key: string): Promise<void> {
  if (Platform.OS === 'web') {
    if (key === TOKEN_KEY) { delete memoryStorage[key]; localStorage.removeItem(key); return; }
    try {
      localStorage.removeItem(key);
    } catch {
      delete memoryStorage[key];
    }
    return;
  }
  try {
    await SecureStore.deleteItemAsync(key);
  } catch {
    delete memoryStorage[key];
  }
}

export const Storage = {
  saveToken: (token: string) => saveItem(TOKEN_KEY, token),
  getToken: () => getItem(TOKEN_KEY),
  clearToken: () => deleteItem(TOKEN_KEY),

  saveBaseUrl: (url: string) => saveItem(BASE_URL_KEY, url),
  getBaseUrl: () => getItem(BASE_URL_KEY),

  saveUser: (userJson: string) => saveItem(USER_KEY, userJson),
  getUser: () => getItem(USER_KEY),
  clearUser: () => deleteItem(USER_KEY),

  saveAutoReply: (enabled: boolean) => saveItem(AUTO_REPLY_KEY, enabled ? 'true' : 'false'),
  getAutoReply: async () => (await getItem(AUTO_REPLY_KEY)) === 'true',
};
