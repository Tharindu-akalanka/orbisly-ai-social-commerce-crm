import React from 'react';
import { View, Text } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { useLanguage } from '../context/LanguageContext';
import { Action, ui } from '../components/MobileUI';
export default function LanguageScreen() {
  const { choose } = useLanguage();
  return <SafeAreaView style={[ui.page, { justifyContent: 'center', padding: 24 }]}><View style={ui.card}>
    <Text style={ui.title}>Orbisly</Text><Text style={ui.title}>ඔබේ භාෂාව තෝරන්න</Text><Text style={ui.subtitle}>Choose your language. You can change it later in Settings.</Text>
    <Action title="සිංහලෙන් ඉදිරියට යන්න" onPress={() => { void choose('si'); }} />
    <Action title="Continue in English" secondary onPress={() => { void choose('en'); }} />
  </View></SafeAreaView>;
}
