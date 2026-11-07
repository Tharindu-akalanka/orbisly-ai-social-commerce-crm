import { Platform } from 'react-native';
import type { ImagePickerAsset } from 'expo-image-picker';
import { ApiError, getApiBaseUrl } from './api';
import { Storage } from './storage';

export interface ProductPhoto { id: string; productId: string; originalFilename: string; contentType: string; status: string }
export async function uploadProductPhoto(productId: string, photo: ImagePickerAsset) {
  const data = new FormData();
  if (Platform.OS === 'web') {
    const blob = photo.file || await (await fetch(photo.uri)).blob();
    data.append('file', blob, photo.fileName || 'product-photo.jpg');
  } else data.append('file', { uri: photo.uri, name: photo.fileName || 'product-photo.jpg', type: photo.mimeType || 'image/jpeg' } as any);
  const token = await Storage.getToken();
  const response = await fetch(`${await getApiBaseUrl()}/catalog/products/${productId}/media/photos`, {
    method: 'POST', headers: { Authorization: `Bearer ${token}` }, body: data,
  });
  const result = await response.json().catch(() => null);
  if (!response.ok) throw new ApiError(result?.message || 'Photo upload failed', response.status);
  return result as ProductPhoto;
}
