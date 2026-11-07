import React, { useCallback, useRef, useState } from 'react';
import { ActivityIndicator, Pressable, RefreshControl, ScrollView, Text, View } from 'react-native';
import { router, useFocusEffect } from 'expo-router';
import { Action, Banner, Field, palette, ui } from '../../components/MobileUI';
import { useLanguage } from '../../context/LanguageContext';
import { apiRequest } from '../../services/api';

interface Conversation { id: string; customerId: string; channel: string; status: string; subject?: string; lastMessageAt?: string }
export default function Inbox() {
  const { tr, language } = useLanguage(); const [messages, setMessages] = useState<Conversation[]>([]);
  const [channel, setChannel] = useState(''); const [query, setQuery] = useState(''); const [submitted, setSubmitted] = useState('');
  const [loading, setLoading] = useState(false); const [error, setError] = useState(''); const sequence = useRef(0);
  const load = useCallback(async () => {
    const current = ++sequence.current; setLoading(true); setError('');
    try { const params = new URLSearchParams({ query: submitted, channel, limit: '100' }); const result = await apiRequest<Conversation[]>(`/conversations/search?${params}`); if (current === sequence.current) setMessages(result); }
    catch { if (current === sequence.current) setError(tr('Could not load conversations. Try again.', 'කතාබස් පූරණය කළ නොහැකි වුණා. නැවත උත්සාහ කරන්න.')); }
    finally { if (current === sequence.current) setLoading(false); }
  }, [submitted, channel, tr]);
  useFocusEffect(useCallback(() => { void load(); return () => { sequence.current++; }; }, [load]));
  return <View style={ui.page}><ScrollView contentContainerStyle={ui.content} refreshControl={<RefreshControl refreshing={loading} onRefresh={() => { void load(); }} />}>
    <Text style={ui.title}>{tr('Your conversations', 'ඔබේ කතාබස්')}</Text><Banner text={tr('Live channels are not connected yet. Existing CRM conversations appear here.', 'සැබෑ මාධ්‍ය තවම සම්බන්ධ නැත. දැනට CRM එකේ ඇති කතාබස් මෙහි පෙන්වයි.')} />
    <Action secondary title={tr('Customers & reviews', 'පාරිභෝගිකයන් සහ reviews')} onPress={() => router.push('/customers')} />
    <Field label={tr('Search conversations', 'කතාබස් සොයන්න')} value={query} onChangeText={setQuery} maxLength={160} returnKeyType="search" onSubmitEditing={() => setSubmitted(query.trim())} />
    <Action secondary title={tr('Search', 'සොයන්න')} onPress={() => setSubmitted(query.trim())} />
    <View style={ui.row}>{[['', tr('All', 'සියල්ල')], ['WHATSAPP', 'WhatsApp'], ['MESSENGER', 'Messenger']].map(([value, label]) => <Action key={value} title={label} secondary={channel !== value} onPress={() => setChannel(value)} />)}</View>
    {!!error && <Banner text={error} error />}{loading && !messages.length && <ActivityIndicator color={palette.primary} />}
    {!loading && !messages.length && <Banner text={tr('No matching conversations yet.', 'ගැළපෙන කතාබස් තවම නැත.')} />}
    {messages.map(conversation => <Pressable key={conversation.id} accessibilityRole="button" style={ui.card} onPress={() => router.push({ pathname: '/chat/[id]', params: { id: conversation.id } })}>
      <Text style={ui.label}>{conversation.subject || `${tr('Customer', 'පාරිභෝගිකයා')} #${conversation.customerId.slice(0, 8)}`}</Text>
      <Text style={ui.subtitle}>{conversation.channel} · {conversation.status === 'OPEN' ? tr('Open', 'විවෘත') : conversation.status === 'CLOSED' ? tr('Closed', 'අවසන් කළ') : tr('Snoozed', 'තාවකාලිකව නතර කළ')}</Text>
      {!!conversation.lastMessageAt && <Text style={ui.subtitle}>{new Date(conversation.lastMessageAt).toLocaleString(language === 'si' ? 'si-LK' : 'en-LK')}</Text>}
      <Text style={{ fontWeight: '700', color: palette.primary }}>{tr('Open conversation →', 'කතාබහ විවෘත කරන්න →')}</Text>
    </Pressable>)}
    {messages.length === 100 && <Banner text={tr('Showing up to 100 matches. Refine your search for more specific results.', 'උපරිම ප්‍රතිඵල 100ක් පෙන්වයි. වඩා නිශ්චිතව සොයන්න.')} />}
  </ScrollView></View>;
}
