import React, { useCallback, useState } from 'react';
import { Modal, Pressable, ScrollView, Text, View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { SafeAreaView } from 'react-native-safe-area-context';
import { router, useFocusEffect } from 'expo-router';
import { Action, Banner, Field, palette, ui } from '../../components/MobileUI';
import { useAuth } from '../../context/AuthContext';
import { useLanguage } from '../../context/LanguageContext';
import { BusinessApi, SetupProgress } from '../../services/business';

export default function BusinessHome() {
  const { tr } = useLanguage(); const { user } = useAuth();
  const owner = ['TENANT_OWNER', 'ADMIN'].includes(user?.role || '');
  const [setup, setSetup] = useState<SetupProgress | null>(null); const [error, setError] = useState('');
  const [editing, setEditing] = useState(false); const [name, setName] = useState(''); const [description, setDescription] = useState('');
  const [tone, setTone] = useState('friendly'); const [busy, setBusy] = useState(false);
  const load = useCallback(async () => { if (owner) setSetup(await BusinessApi.setup()); }, [owner]);
  useFocusEffect(useCallback(() => { let active = true; void load().catch(() => { if (active) setError(tr('Could not load business details. Try again.', 'ව්‍යාපාර විස්තර පූරණය කළ නොහැකි වුණා. නැවත උත්සාහ කරන්න.')); }); return () => { active = false; }; }, [load, tr]));
  if (!owner) return <View style={ui.content}><Banner text={tr('Business setup is managed by the owner or an admin.', 'ව්‍යාපාර සැකසුම් owner හෝ admin විසින් කළමනාකරණය කරයි.')} /></View>;
  const cards = [
    { title: tr('Tell us about your business', 'ඔබේ ව්‍යාපාරය ගැන කියන්න'), description: tr('Explain what you sell, delivery, payments and your reply style. Your assistant will ask helpful questions.', 'විකුණන දේවල්, delivery, ගෙවීම් සහ කතා රටාව කියා දෙන්න. සහායකයා අවශ්‍ය ප්‍රශ්න අසයි.'),
      action: tr('Talk to your setup assistant', 'සැකසුම් සහායකයා සමඟ කතා කරන්න'), icon: 'chatbubble-ellipses-outline' as const, path: '/business-learning' as const },
    { title: tr('Saved business information', 'සුරැකි ව්‍යාපාර තොරතුරු'), description: tr('See the approved facts and reply style used to answer customers. Remove outdated details here.', 'පාරිභෝගික පිළිතුරු සඳහා භාවිත කරන අනුමත විස්තර සහ කතා රටාව බලන්න. පරණ විස්තර මෙතැනින් ඉවත් කරන්න.'),
      action: tr('View saved information', 'සුරැකි තොරතුරු බලන්න'), icon: 'bookmark-outline' as const, path: '/business-information' as const },
    { title: tr('Connect WhatsApp & Messenger', 'WhatsApp සහ Messenger සම්බන්ධ කරන්න'), description: tr('Follow a simple guide to link your business number or Facebook Page and receive customer messages.', 'ව්‍යාපාර අංකය හෝ Facebook Page එක සම්බන්ධ කර පාරිභෝගික පණිවිඩ ලැබෙන ආකාරය පියවරෙන් පියවර බලන්න.'),
      action: tr('Open the connection guide', 'සම්බන්ධ කිරීමේ පියවර බලන්න'), icon: 'link-outline' as const, path: '/connect-channels' as const },
    { title: tr('Customers & reviews', 'පාරිභෝගිකයන් සහ reviews'), description: tr('Find customer contact details and read feedback about delivered orders in one place.', 'පාරිභෝගික සම්බන්ධතා විස්තර සහ ලැබුණු ඇණවුම් ගැන දුන් අදහස් එකම තැනකින් බලන්න.'),
      action: tr('View customers and reviews', 'පාරිභෝගිකයන් සහ reviews බලන්න'), icon: 'people-outline' as const, path: '/customers' as const },
  ];
  return <ScrollView style={ui.page} contentContainerStyle={[ui.content, { paddingTop: 20 }]}>
    <Text style={{ color: palette.primary, fontWeight: '700', fontSize: 13 }}>{setup?.profile?.businessName || 'Orbisly'}</Text>
    <Text style={ui.title}>{tr('Manage your business', 'ඔබේ ව්‍යාපාරය කළමනාකරණය කරන්න')}</Text>
    <Text style={ui.subtitle}>{tr('Start by teaching your assistant about your business. Then choose what you want to manage below.', 'මුලින් ඔබේ ව්‍යාපාරය ගැන සහායකයාට කියා දෙන්න. ඉන්පසු කළමනාකරණය කිරීමට අවශ්‍ය දේ පහතින් තෝරන්න.')}</Text>
    {!!error && <Banner text={error} error />}
    {cards.map(card => <Pressable key={card.path} accessibilityRole="button" accessibilityLabel={card.title} onPress={() => router.push(card.path)}
      style={({ pressed }) => [ui.card, { padding: 18, gap: 10, opacity: pressed ? 0.78 : 1 }]}>
      <View style={{ flexDirection: 'row', alignItems: 'center', gap: 12 }}>
        <View style={{ width: 42, height: 42, backgroundColor: '#e4f3ed', borderRadius: 13, alignItems: 'center', justifyContent: 'center' }}><Ionicons name={card.icon} size={23} color={palette.primary} /></View>
        <Text style={{ flex: 1, color: palette.ink, fontWeight: '800', fontSize: 19, lineHeight: 28 }}>{card.title}</Text>
      </View>
      <Text style={ui.subtitle}>{card.description}</Text><Text style={{ color: palette.primary, fontWeight: '700', lineHeight: 23 }}>{card.action} →</Text>
    </Pressable>)}
    <Action secondary title={tr('Edit business profile', 'ව්‍යාපාරයේ මූලික විස්තර වෙනස් කරන්න')} onPress={() => {
      setName(setup?.profile?.businessName || ''); setDescription(setup?.profile?.description || ''); setTone(setup?.profile?.replyTone || 'friendly'); setEditing(true);
    }} />
    <Modal visible={editing} animationType="slide" presentationStyle="pageSheet" onRequestClose={() => setEditing(false)}><SafeAreaView style={ui.page}><ScrollView keyboardShouldPersistTaps="handled" contentContainerStyle={ui.content}>
      <Text style={ui.title}>{tr('Business profile', 'ව්‍යාපාරයේ මූලික විස්තර')}</Text>
      <Field label={tr('Business name', 'ව්‍යාපාරයේ නම')} value={name} onChangeText={setName} maxLength={160} />
      <Field label={tr('What do you do?', 'ඔබේ ව්‍යාපාරයෙන් කරන්නේ මොනවාද?')} value={description} onChangeText={setDescription} multiline maxLength={2000} />
      <Text style={ui.label}>{tr('Reply style', 'කතා කරන රටාව')}</Text><View style={ui.row}>{[['friendly', tr('Friendly', 'සුහද')], ['professional', tr('Professional', 'වෘත්තීය')], ['casual', tr('Casual', 'සැහැල්ලු')], ['formal', tr('Formal', 'විධිමත්')]].map(([value, label]) => <Action key={value} title={label} secondary={tone !== value} onPress={() => setTone(value)} />)}</View>
      {!!error && <Banner text={error} error />}<Action title={tr('Save details', 'විස්තර සුරකින්න')} busy={busy} disabled={!name.trim() || !description.trim()} onPress={() => {
        setBusy(true); setError(''); void BusinessApi.saveProfile({ businessName: name.trim(), description: description.trim(), replyTone: tone,
          supportedLanguages: setup?.profile?.supportedLanguages || '["en","si"]', customRules: setup?.profile?.customRules || '{}', enabledActions: setup?.profile?.enabledActions || '[]' })
          .then(async () => { await load(); setEditing(false); }).catch(() => setError(tr('Could not save these details. Try again.', 'විස්තර සුරැකීමට නොහැකි වුණා. නැවත උත්සාහ කරන්න.'))).finally(() => setBusy(false));
      }} /><Action secondary title={tr('Close', 'වසන්න')} onPress={() => setEditing(false)} />
    </ScrollView></SafeAreaView></Modal>
  </ScrollView>;
}
