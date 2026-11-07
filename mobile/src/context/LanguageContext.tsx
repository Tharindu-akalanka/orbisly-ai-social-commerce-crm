import React, { createContext, useContext, useEffect, useState } from 'react';
import { getItem, saveItem } from '../services/storage';

export type AppLanguage = 'en' | 'si';
const LanguageContext = createContext<{ language: AppLanguage | null; ready: boolean;
  choose: (language: AppLanguage) => Promise<void>; tr: (english: string, sinhala: string) => string } | null>(null);

export function LanguageProvider({ children }: { children: React.ReactNode }) {
  const [language, setLanguage] = useState<AppLanguage | null>(null);
  const [ready, setReady] = useState(false);
  useEffect(() => { getItem('orbisly_app_language').then(value => {
    if (value === 'en' || value === 'si') setLanguage(value);
  }).finally(() => setReady(true)); }, []);
  const choose = async (value: AppLanguage) => { await saveItem('orbisly_app_language', value); setLanguage(value); };
  return <LanguageContext.Provider value={{ language, ready, choose, tr: (en, si) => language === 'si' ? si : en }}>{children}</LanguageContext.Provider>;
}
export function useLanguage() { const value = useContext(LanguageContext); if (!value) throw new Error('LanguageProvider is required'); return value; }
