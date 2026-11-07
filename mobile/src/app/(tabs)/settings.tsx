import React from 'react';
import { ScrollView, Text, View } from 'react-native';
import { useAuth } from '../../context/AuthContext';
import { useLanguage } from '../../context/LanguageContext';
import { Action, Banner, ui } from '../../components/MobileUI';
export default function Settings() {
  const { tr, language, choose } = useLanguage(); const { user, logout } = useAuth();
  return <ScrollView style={ui.page} contentContainerStyle={ui.content}>
    <Text style={ui.title}>{tr('Make it yours', 'ඔබට ගැළපෙන ලෙස සකසන්න')}</Text>
    <View style={ui.card}><Text style={ui.label}>{user?.name || user?.email}</Text><Text style={ui.subtitle}>{user?.email}</Text></View>
    <View style={ui.card}><Text style={ui.label}>{tr('App language', 'App එකේ භාෂාව')}</Text><Text style={ui.subtitle}>{tr('Change the interface language. Customer reply language is detected separately.', 'App එකේ භාෂාව වෙනස් කරන්න. පාරිභෝගිකයාගේ භාෂාව වෙනම හඳුනාගනී.')}</Text>
      <Action title="සිංහල" secondary={language !== 'si'} onPress={() => { void choose('si'); }} /><Action title="English" secondary={language !== 'en'} onPress={() => { void choose('en'); }} />
    </View><Banner text={tr('The assistant uses your saved business details and reply style. Payments always require your review.', 'Assistant ඔබේ සුරැකි ව්‍යාපාර විස්තර සහ කතා රටාව භාවිත කරයි. ගෙවීම් සඳහා ඔබේ අනුමැතිය අවශ්‍යයි.')} />
    <Action secondary title={tr('Sign out', 'ගිණුමෙන් ඉවත් වන්න')} onPress={() => { void logout(); }} />
  </ScrollView>;
}
