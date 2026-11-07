import { Redirect } from 'expo-router';
import { useAuth } from '../context/AuthContext';
import { useLanguage } from '../context/LanguageContext';
export default function Index() {
  const { language } = useLanguage(); const { isAuthenticated, user } = useAuth();
  if (!language) return <Redirect href="/language" />;
  if (!isAuthenticated) return <Redirect href="/login" />;
  return <Redirect href={['TENANT_OWNER', 'ADMIN'].includes(user?.role || '') ? '/(tabs)/business' : '/(tabs)/messages'} />;
}
