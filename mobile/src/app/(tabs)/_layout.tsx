import React from 'react';
import { Tabs } from 'expo-router';
import { Ionicons } from '@expo/vector-icons';
import { useAuth } from '../../context/AuthContext';
import { useLanguage } from '../../context/LanguageContext';
export default function TabLayout() {
  const { tr } = useLanguage(); const { user } = useAuth(); const owner = ['TENANT_OWNER', 'ADMIN'].includes(user?.role || '');
  return <Tabs screenOptions={{ tabBarActiveTintColor: '#087f72', headerShadowVisible: false,
    tabBarStyle: { minHeight: 64, paddingTop: 6 }, tabBarLabelStyle: { fontSize: 11, marginBottom: 4 } }}>
    <Tabs.Screen name="business" options={{ title: tr('My business', 'ව්‍යාපාරය'), href: owner ? undefined : null,
      tabBarIcon: ({ color, size }) => <Ionicons name="sparkles-outline" color={typeof color === 'string' ? color : '#087f72'} size={size} /> }} />
    <Tabs.Screen name="messages" options={{ title: tr('Messages', 'කතාබස්'), tabBarIcon: ({ color, size }) => <Ionicons name="chatbubbles-outline" color={typeof color === 'string' ? color : '#087f72'} size={size} /> }} />
    <Tabs.Screen name="orders" options={{ title: tr('Orders', 'ඇණවුම්'), tabBarIcon: ({ color, size }) => <Ionicons name="receipt-outline" color={typeof color === 'string' ? color : '#087f72'} size={size} /> }} />
    <Tabs.Screen name="catalog" options={{ title: tr('Products', 'භාණ්ඩ'), tabBarIcon: ({ color, size }) => <Ionicons name="cube-outline" color={typeof color === 'string' ? color : '#087f72'} size={size} /> }} />
    <Tabs.Screen name="settings" options={{ title: tr('Settings', 'සැකසුම්'), tabBarIcon: ({ color, size }) => <Ionicons name="settings-outline" color={typeof color === 'string' ? color : '#087f72'} size={size} /> }} />
  </Tabs>;
}
