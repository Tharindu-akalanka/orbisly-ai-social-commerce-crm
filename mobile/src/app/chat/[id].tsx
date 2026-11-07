import React, { useCallback, useRef, useState } from 'react';
import { KeyboardAvoidingView, Platform, ScrollView, Text, View } from 'react-native';
import { useFocusEffect, useLocalSearchParams } from 'expo-router';
import { Action, Banner, Field, ui } from '../../components/MobileUI';
import { useLanguage } from '../../context/LanguageContext';
import { Api, apiRequest } from '../../services/api';

interface ChatMessage { id: string; direction: string; body?: string; createdAt: string }
export default function CustomerChat() {
  const { id } = useLocalSearchParams<{ id: string }>(); const { tr } = useLanguage();
  const [messages, setMessages] = useState<ChatMessage[]>([]); const [draft, setDraft] = useState('');
  const [busy, setBusy] = useState(false); const [error, setError] = useState(''); const [name, setName] = useState('');
  const scroll = useRef<React.ComponentRef<typeof ScrollView>>(null);
  const load = useCallback(async () => {
    const [conversation, list] = await Promise.all([apiRequest<{ channel: string }>(`/conversations/${id}`), Api.conversations.getMessages(id)]);
    setName(conversation.channel); setMessages(list);
  }, [id]);
  useFocusEffect(useCallback(() => { let active = true; void load().catch(() => { if (active) setError(tr('Could not load messages.', 'පණිවිඩ පූරණය කළ නොහැකි වුණා.')); });
    const timer = setInterval(() => { if (active) void load().catch(() => {}); }, 15000);
    return () => { active = false; clearInterval(timer); };
  }, [load, tr]));
  const generate = async () => {
    const latest = [...messages].reverse().find(message => message.direction === 'INBOUND' && message.body);
    if (!latest?.body) { setError(tr('No customer text message to reply to.', 'පිළිතුරු දීමට පාරිභෝගික පණිවිඩයක් නැත.')); return; }
    setBusy(true); setError('');
    try { const result = await Api.ai.preview(latest.body, undefined, id); setDraft(result.suggestedReply); }
    catch { setError(tr('AI is unavailable. You can still write your reply.', 'AI දැනට ලබාගත නොහැකියි. ඔබට පිළිතුර ලියන්න පුළුවන්.')); } finally { setBusy(false); }
  };
  return <KeyboardAvoidingView style={ui.page} behavior={Platform.OS === 'ios' ? 'padding' : undefined} keyboardVerticalOffset={95}>
    <View style={{ padding: 12 }}><Text style={ui.label}>{name}</Text><Banner text={tr('Live messaging is not connected. Replies saved here are unsent drafts.', 'සැබෑ messaging තවම සම්බන්ධ නැත. මෙහි සුරකින replies නොයැවූ කෙටුම්පත් වේ.')} /></View>
    <ScrollView ref={scroll} style={{ flex: 1 }} contentContainerStyle={ui.content} onContentSizeChange={() => scroll.current?.scrollToEnd({ animated: true })}>
      {messages.map(message => <View key={message.id} style={[ui.card, { alignSelf: message.direction === 'OUTBOUND' ? 'flex-end' : 'flex-start', maxWidth: '94%', backgroundColor: message.direction === 'OUTBOUND' ? '#e0f2ea' : '#fff' }]}>
        <Text style={ui.subtitle}>{message.body || tr('Attachment', 'ඇමුණුම')}</Text><Text style={{ fontSize: 11 }}>{message.direction === 'OUTBOUND' ? tr('Saved · not sent', 'සුරැකි · නොයැවූ') : tr('Customer', 'පාරිභෝගිකයා')}</Text>
      </View>)}
    </ScrollView><View style={{ padding: 12, backgroundColor: '#fff', gap: 8 }}>
      {!!error && <Banner text={error} error />}<Action secondary title={tr('Generate Gemini reply', 'Gemini පිළිතුරක් සකසන්න')} busy={busy} onPress={() => { void generate(); }} />
      <Field label={tr('Review your reply', 'පිළිතුර පරීක්ෂා කරන්න')} value={draft} onChangeText={setDraft} maxLength={4000} multiline style={{ minHeight: 64, maxHeight: 140 }} />
      <Action title={tr('Save unsent reply', 'නොයැවූ පිළිතුර සුරකින්න')} disabled={!draft.trim()} busy={busy} onPress={() => {
        setBusy(true); setError(''); void Api.conversations.sendMessage(id, draft.trim()).then(() => { setDraft(''); return load(); })
          .catch(() => setError(tr('Could not save the reply.', 'පිළිතුර සුරැකීමට නොහැකි වුණා.'))).finally(() => setBusy(false));
      }} />
    </View>
  </KeyboardAvoidingView>;
}
