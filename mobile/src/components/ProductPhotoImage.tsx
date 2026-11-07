import React, { useEffect, useState } from 'react';
import { Image, Platform, Text, View } from 'react-native';
import { apiRequest, getApiBaseUrl } from '../services/api';
import { Storage } from '../services/storage';
import { useLanguage } from '../context/LanguageContext';
import type { ProductPhoto } from '../services/productPhotos';

export function ProductPhotoCover({ productId }: { productId: string }) {
  const [photo, setPhoto] = useState<ProductPhoto | null>(null);
  useEffect(() => { let active = true;
    void apiRequest<ProductPhoto[]>(`/catalog/products/${productId}/media`).then(photos => {
      if (active) setPhoto(photos.find(item => item.status === 'CLEAN' && item.contentType.startsWith('image/')) || null);
    }).catch(() => {});
    return () => { active = false; };
  }, [productId]);
  return photo ? <ProductPhotoImage photo={photo} /> : null;
}

export function ProductPhotoImage({ photo }: { photo: ProductPhoto }) {
  const { tr } = useLanguage();
  const [source, setSource] = useState<{ uri: string; headers?: Record<string, string> } | null>(null);
  useEffect(() => {
    let active = true; let objectUrl: string | undefined;
    void (async () => {
      const token = await Storage.getToken();
      const uri = `${await getApiBaseUrl()}/catalog/products/${photo.productId}/media/${photo.id}/content`;
      const headers = { Authorization: `Bearer ${token}` };
      if (Platform.OS === 'web') {
        const response = await fetch(uri, { headers });
        if (!response.ok) return;
        objectUrl = URL.createObjectURL(await response.blob());
        if (active) setSource({ uri: objectUrl }); else URL.revokeObjectURL(objectUrl);
      } else if (active) setSource({ uri, headers });
    })().catch(() => {});
    return () => { active = false; if (objectUrl) URL.revokeObjectURL(objectUrl); };
  }, [photo.id, photo.productId]);
  return source ? <Image accessibilityLabel={tr('Product photo', 'භාණ්ඩයේ ඡායාරූපය')} source={source} style={{ width: 112, height: 112, borderRadius: 12 }} resizeMode="cover" />
    : <View style={{ width: 112, height: 112, justifyContent: 'center' }}><Text>{tr('Photo unavailable', 'ඡායාරූපය නොමැත')}</Text></View>;
}
