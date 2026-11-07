import React, { useCallback, useRef, useState } from 'react';
import { ActivityIndicator, KeyboardAvoidingView, Modal, Platform, Pressable, ScrollView, Text, TextInput, View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { SafeAreaView } from 'react-native-safe-area-context';
import { router, useFocusEffect } from 'expo-router';
import { Action, Banner, confirmAction, palette, ui } from '../components/MobileUI';
import { ChannelConnectionGuide } from '../components/ChannelConnectionGuide';
import { useAuth } from '../context/AuthContext';
import { useLanguage } from '../context/LanguageContext';
import { BusinessApi, LearningState, Memory } from '../services/business';

export default function BusinessLearningScreen({ section }: { section: 'chat' | 'memories' | 'connect' }) {
  const { tr, language } = useLanguage(); const { user } = useAuth();
  const owner = ['TENANT_OWNER', 'ADMIN'].includes(user?.role || '');
  const [state, setState] = useState<LearningState | null>(null);
  const [memories, setMemories] = useState<Memory[]>([]); const tab = section;
  const [text, setText] = useState(''); const [busy, setBusy] = useState(false); const [error, setError] = useState('');
  const [inputHeight, setInputHeight] = useState(48);
  const [review, setReview] = useState(false); const [selected, setSelected] = useState<number[]>([]);
  const [needsRestart, setNeedsRestart] = useState(false);
  const scroll = useRef<React.ComponentRef<typeof ScrollView>>(null);
  const load = useCallback(async () => {
    if (!owner || section === 'connect') return;
    const [learning, facts] = await Promise.all([BusinessApi.learning(), BusinessApi.memories()]);
    setState(learning); setMemories(facts.filter(f => f.status === 'ACTIVE' && !f.productId));
  }, [owner, section]);
  useFocusEffect(useCallback(() => { let active = true;
    if (owner) load().catch(() => { if (active) setError(tr('Could not load your business. Tap Reload.', 'ව්‍යාපාරය පූරණය කළ නොහැකි වුණා. නැවත පූරණය කරන්න.')); });
    return () => { active = false; };
  }, [load, owner, tr]));
  const run = async (action: () => Promise<unknown>) => {
    if (busy) return; setBusy(true); setError('');
    try { await action(); await load(); }
    catch (failure: any) {
      if (failure?.status === 409) {
        // Never retry mutations automatically: a previous message may already be saved.
        setReview(false); setSelected([]);
        try { await load(); } catch { /* Keep the current transcript and draft available. */ }
        if (failure.message === 'Review or discard the suggested memories before continuing.') {
          setError(tr('Check the suggested business details below. Save the correct details or discard the suggestions, then continue chatting.', 'පහළ ඇති ව්‍යාපාර තොරතුරු යෝජනා පරීක්ෂා කරන්න. නිවැරදි තොරතුරු සුරකින්න හෝ යෝජනා ඉවත් කර කතාබහ දිගටම කරගෙන යන්න.'));
        } else if (failure.message === 'Start a new learning conversation. Saved memories will be kept.') {
          setNeedsRestart(true);
          setError(tr('This conversation has reached its limit. Save any useful suggestions, then start a new conversation. Your saved business information is kept.', 'මෙම කතාබහේ සීමාවට ළඟා වී ඇත. වැදගත් යෝජනා සුරැකීමෙන් පසු අලුත් කතාබහක් පටන් ගන්න. සුරැකි ව්‍යාපාර තොරතුරු තබාගනී.'));
        } else {
          setError(tr('The conversation was updated elsewhere. The latest chat has been loaded. Your unsent message is still here; check the chat before sending again.', 'කතාබහ වෙනත් තැනකින් යාවත්කාලීන වී ඇත. අලුත්ම කතාබහ පූරණය කළා. නොයැවූ පණිවිඩය මෙහි තිබෙනවා; නැවත යැවීමට පෙර කතාබහ බලන්න.'));
        }
      } else setError(tr('Could not complete this action. Your saved memories are safe. Try again.', 'මෙම ක්‍රියාව කළ නොහැකි වුණා. සුරැකි මතක ආරක්ෂිතයි. නැවත උත්සාහ කරන්න.'));
    }
    finally { setBusy(false); }
  };
  if (!owner) return <View style={ui.content}><Banner text={tr('Only the owner or an admin can teach the business assistant.', 'Business assistantට කියාදිය හැක්කේ owner හෝ adminට පමණයි.')} /></View>;
  if (section === 'connect') return <ChannelConnectionGuide />;
  if (!state && !error) return <View style={[ui.page, { justifyContent: 'center' }]}><ActivityIndicator color={palette.primary} /></View>;
  return <SafeAreaView edges={['bottom']} style={ui.page}><KeyboardAvoidingView style={ui.page} behavior={Platform.OS === 'ios' ? 'padding' : Platform.OS === 'android' ? 'height' : undefined} keyboardVerticalOffset={95}>
    <View style={{ paddingHorizontal: 16, paddingVertical: 10, gap: 8 }}>
      <Text style={{ fontSize: 13, lineHeight: 21, color: palette.muted }}>{tab === 'chat'
        ? tr('Tell your setup assistant how your business works. The details you approve will guide customer replies.', 'ඔබේ ව්‍යාපාරය ගැන setup සහායකයාට කියන්න. ඔබ අනුමත කරන විස්තර පාරිභෝගික පිළිතුරු සඳහා භාවිත කරයි.')
        : tab === 'memories' ? tr('Review the business details your assistant uses when replying to customers.', 'පාරිභෝගිකයන්ට පිළිතුරු දීමේදී සහායකයා භාවිත කරන ව්‍යාපාර විස්තර පරීක්ෂා කරන්න.')
        : tr('Choose a channel below, then follow its connection guide.', 'පහතින් මාධ්‍යයක් තෝරා එහි සම්බන්ධ කිරීමේ පියවර අනුගමනය කරන්න.')}</Text>
      {!!error && <><Banner text={error} error /><Action title={tr('Reload', 'නැවත පූරණය')} secondary onPress={() => { void run(load); }} /></>}
      {needsRestart && <Action secondary disabled={busy} title={tr('Start a new conversation', 'අලුත් කතාබහක් පටන් ගන්න')} onPress={() => confirmAction(tr('Start again?', 'අලුතින් පටන් ගන්නද?'), tr('This clears the conversation and unsaved suggestions. Saved business information is kept.', 'මෙම කතාබහ සහ සුරැකි නැති යෝජනා ඉවත් වේ. සුරැකි ව්‍යාපාර තොරතුරු තබාගනී.'), tr('Start again', 'අලුතින් පටන් ගන්න'), tr('Cancel', 'අවලංගු කරන්න'), () => { void run(async () => { await BusinessApi.reset(state!.version); setNeedsRestart(false); }); })} />}
    </View>
    {tab === 'chat' && <>
      <ScrollView ref={scroll} testID="business-learning-history" style={{ flex: 1 }} contentContainerStyle={{ padding: 16, gap: 12, flexGrow: 1, justifyContent: 'flex-end' }} keyboardShouldPersistTaps="handled" keyboardDismissMode="interactive" showsVerticalScrollIndicator={false} onContentSizeChange={() => scroll.current?.scrollToEnd({ animated: true })}>
        {state?.mode !== 'GEMINI' && <Banner text={tr('Guided setup: answer the questions to build your business information.', 'ප්‍රශ්නවලට පිළිතුරු දී ඔබේ ව්‍යාපාර තොරතුරු සකසන්න.')} />}
        <View style={[ui.card, { maxWidth: '94%', alignSelf: 'flex-start' }]}><Text style={{ color: palette.primary, fontWeight: '700', fontSize: 12 }}>{tr('Business setup assistant', 'ව්‍යාපාර සැකසුම් සහායකයා')}</Text><Text style={[ui.label, { lineHeight: 25 }]}>{tr("Let's start with your business. What do you sell? I'll ask about delivery, payments and your usual reply style as we go.", 'ඔබේ ව්‍යාපාරයෙන් පටන් ගමු. ඔබ විකුණන්නේ මොනවාද? කතා කරගෙන යද්දී delivery, ගෙවීම් සහ ඔබේ කතා රටාව ගැන මම අහන්නම්.')}</Text></View>
        {state?.transcript.map((turn, index) => <View key={index} style={[ui.card, { maxWidth: '94%', alignSelf: turn.role === 'user' ? 'flex-end' : 'flex-start', backgroundColor: turn.role === 'user' ? '#dff2eb' : '#fff' }]}>
          <Text style={{ fontSize: 12, fontWeight: '700', color: palette.primary }}>{turn.role === 'user' ? tr('You', 'ඔබ') : tr('Setup assistant', 'සැකසුම් සහායකයා')}</Text>
          <Text selectable style={{ fontSize: 16, lineHeight: 26, color: palette.ink }}>{turn.text}</Text>
        </View>)}
        {busy && <ActivityIndicator color={palette.primary} />}
        {!!state?.pendingFacts.length && <Action secondary title={`${tr('Check details to save', 'සුරැකීමට පෙර විස්තර බලන්න')} (${state.pendingFacts.length})`} onPress={() => { setSelected([]); setReview(true); }} />}
      </ScrollView>
      <View testID="business-learning-composer" style={{ padding: 12, backgroundColor: '#fff', borderTopWidth: 1, borderColor: palette.line, flexDirection: 'row', alignItems: 'flex-end', gap: 10 }}>
        <TextInput accessibilityLabel={tr('Tell me about your business', 'ඔබේ ව්‍යාපාරය ගැන කියන්න')} value={text} onChangeText={setText} multiline maxLength={4000} onContentSizeChange={event => setInputHeight(Math.min(112, Math.max(48, event.nativeEvent.contentSize.height)))} style={{ flex: 1, height: inputHeight, minHeight: 48, maxHeight: 112, paddingHorizontal: 15, paddingVertical: 12, borderWidth: 1, borderColor: palette.line, borderRadius: 23, color: palette.ink, backgroundColor: palette.background, fontSize: 16, lineHeight: 24 }} placeholderTextColor="#6d837d" placeholder={tr('Message your setup assistant…', 'සැකසුම් සහායකයාට ලියන්න…')} />
        <Pressable accessibilityRole="button" accessibilityLabel={tr('Send', 'යවන්න')} disabled={busy || !text.trim() || !state?.ready} style={{ minWidth: 48, minHeight: 48, borderRadius: 24, alignItems: 'center', justifyContent: 'center', backgroundColor: !text.trim() || !state?.ready ? '#91bcb2' : palette.primary }} onPress={() => { void run(async () => {
          const next = await BusinessApi.message(state!.version, text.trim(), language || 'en'); setState(next); setText(''); setInputHeight(48);
        }); }}>{busy ? <ActivityIndicator color="#fff" /> : <Ionicons name="arrow-up" size={23} color="#fff" />}</Pressable>
      </View>
    </>}
    {tab === 'memories' && <ScrollView contentContainerStyle={ui.content}>
      <Text style={ui.subtitle}>{tr('These are the details you approved for customer replies. Remove information that is no longer correct.', 'පාරිභෝගික පිළිතුරු සඳහා ඔබ අනුමත කළ විස්තර මේවායි. තවදුරටත් නිවැරදි නැති තොරතුරු ඉවත් කරන්න.')}</Text>
      {!memories.length && <Banner text={tr('Tell the assistant about your business, then approve the useful memories.', 'ව්‍යාපාරය ගැන assistantට කියාදී වැදගත් මතක අනුමත කරන්න.')} />}
      {memories.map(memory => <View key={memory.id} style={ui.card}><Text style={ui.label}>{memory.factKey}</Text><Text selectable style={ui.subtitle}>{memory.factValue}</Text>
        <Action secondary disabled={busy} title={tr('Remove outdated information', 'පරණ තොරතුර භාවිතයෙන් ඉවත් කරන්න')} onPress={() => { void run(() => BusinessApi.archive(memory.id)); }} /></View>)}
      <Action title={tr('Add more business information', 'තවත් ව්‍යාපාර තොරතුරු කියා දෙන්න')} onPress={() => router.push('/business-learning')} />
      {!!state?.transcript.length && <Action secondary disabled={busy} title={tr('Start a new setup conversation', 'අලුත් සැකසුම් කතාබහක් පටන් ගන්න')} onPress={() => confirmAction(tr('Start again?', 'අලුතින් පටන් ගන්නද?'), tr('This clears the conversation and unsaved suggestions. Saved business information is kept.', 'මෙම කතාබහ සහ සුරැකි නැති යෝජනා ඉවත් වේ. සුරැකි ව්‍යාපාර තොරතුරු තබාගනී.'), tr('Start again', 'අලුතින් පටන් ගන්න'), tr('Cancel', 'අවලංගු කරන්න'), () => { void run(() => BusinessApi.reset(state!.version)); })} />}
    </ScrollView>}
    <Modal visible={review} animationType="slide" presentationStyle="pageSheet" onRequestClose={() => setReview(false)}><SafeAreaView style={ui.page}><ScrollView contentContainerStyle={ui.content}>
      <Text style={ui.title}>{tr('Check what your assistant learned', 'සහායකයා ඉගෙනගත් විස්තර පරීක්ෂා කරන්න')}</Text><Text style={ui.subtitle}>{tr('Choose the correct details to use in future customer replies.', 'ඉදිරියේදී පාරිභෝගිකයන්ට පිළිතුරු දීම සඳහා නිවැරදි විස්තර තෝරන්න.')}</Text>
      {state?.pendingFacts.map((fact, index) => <Pressable key={index} accessibilityRole="checkbox" accessibilityState={{ checked: selected.includes(index) }}
        onPress={() => setSelected(previous => previous.includes(index) ? previous.filter(i => i !== index) : [...previous, index])} style={[ui.card, selected.includes(index) && { borderColor: palette.primary, backgroundColor: '#e5f3ed' }]}>
        <Text style={ui.label}>{selected.includes(index) ? '☑ ' : '☐ '}{fact.title}</Text><Text style={ui.subtitle}>{fact.detail}</Text>
      </Pressable>)}
      {!!error && <Banner text={error} error />}
      <Action title={tr('Save selected details', 'තෝරාගත් විස්තර සුරකින්න')} disabled={!selected.length} busy={busy} onPress={() => { void run(async () => { await BusinessApi.remember(state!.version, selected); setReview(false); }); }} />
      <Action secondary title={tr('Discard suggestions', 'යෝජනා ඉවත් කරන්න')} disabled={busy} onPress={() => { void run(async () => { await BusinessApi.discard(state!.version); setReview(false); }); }} />
      <Action secondary title={tr('Close', 'වසන්න')} onPress={() => setReview(false)} />
    </ScrollView></SafeAreaView></Modal>
  </KeyboardAvoidingView></SafeAreaView>;
}
