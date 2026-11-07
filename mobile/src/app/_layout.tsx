import React from 'react';
import { ActivityIndicator, View } from 'react-native';
import { Stack } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { SafeAreaProvider } from 'react-native-safe-area-context';
import { AuthProvider, useAuth } from '../context/AuthContext';
import { LanguageProvider, useLanguage } from '../context/LanguageContext';

function Routes() {
  const { isAuthenticated, isLoading } = useAuth(); const { language, ready, tr } = useLanguage();
  if (!ready || isLoading) return <View style={{ flex: 1, alignItems: 'center', justifyContent: 'center' }}><ActivityIndicator color="#087f72" /></View>;
  return <Stack screenOptions={{ headerShadowVisible: false, headerTintColor: '#123634', headerBackTitle: tr('Back', 'ආපසු') }}>
    <Stack.Screen name="index" options={{ headerShown: false }} />
    <Stack.Protected guard={!language}><Stack.Screen name="language" options={{ headerShown: false }} /></Stack.Protected>
    <Stack.Protected guard={!!language && !isAuthenticated}><Stack.Screen name="login" options={{ headerShown: false }} /></Stack.Protected>
    <Stack.Protected guard={!!language && isAuthenticated}>
      <Stack.Screen name="(tabs)" options={{ headerShown: false }} />
      <Stack.Screen name="business-learning" options={{ title: tr('Tell us about your business', 'ව්‍යාපාරය ගැන කියන්න') }} />
      <Stack.Screen name="business-information" options={{ title: tr('Saved business information', 'සුරැකි ව්‍යාපාර තොරතුරු') }} />
      <Stack.Screen name="connect-channels" options={{ title: tr('Connect your channels', 'මාධ්‍ය සම්බන්ධ කරන්න') }} />
      <Stack.Screen name="customers" options={{ title: tr('Customers & reviews', 'පාරිභෝගිකයන් සහ reviews') }} />
      <Stack.Screen name="order/[id]" options={{ title: tr('Order details', 'ඇණවුම් විස්තර') }} />
      <Stack.Screen name="chat/[id]" options={{ title: tr('Customer chat', 'පාරිභෝගික කතාබහ') }} />
    </Stack.Protected>
  </Stack>;
}
export default function RootLayout() {
  return <SafeAreaProvider><LanguageProvider><AuthProvider><StatusBar style="dark" /><Routes /></AuthProvider></LanguageProvider></SafeAreaProvider>;
}
