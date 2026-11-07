import React, { useCallback, useRef, useState } from 'react';
import { ActivityIndicator, Modal, Pressable, ScrollView, Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { router, useFocusEffect } from 'expo-router';
import { useAuth } from '../context/AuthContext';
import { useLanguage } from '../context/LanguageContext';
import { Action, Banner, Field, palette, ui } from '../components/MobileUI';
import { apiRequest } from '../services/api';

interface Customer { id: string; displayName: string; phone?: string; email?: string; preferredLanguage: string }
interface Review { id: string; customerId: string; customerName: string; orderId: string; products: string[]; rating?: number; comment: string; source: string; recordedAt: string }
interface EligibleOrder { id: string; customerId: string; customerName: string; products: string[] }
export default function CustomersAndReviews() {
  const { tr, language } = useLanguage(); const { user } = useAuth(); const owner = ['TENANT_OWNER', 'ADMIN'].includes(user?.role || '');
  const [tab, setTab] = useState<'customers' | 'reviews'>('customers'); const [customers, setCustomers] = useState<Customer[]>([]); const [reviews, setReviews] = useState<Review[]>([]);
  const [query, setQuery] = useState(''); const [search, setSearch] = useState(''); const [selectedCustomer, setSelectedCustomer] = useState<Customer | null>(null);
  const [page, setPage] = useState(0); const [pages, setPages] = useState(1); const [loading, setLoading] = useState(false); const [error, setError] = useState('');
  const [recording, setRecording] = useState(false); const [eligible, setEligible] = useState<EligibleOrder[]>([]); const [orderId, setOrderId] = useState(''); const [rating, setRating] = useState<number | null>(null); const [comment, setComment] = useState(''); const [saving, setSaving] = useState(false); const [recordError, setRecordError] = useState('');
  const sequence = useRef(0);
  const load = useCallback(async () => {
    const current = ++sequence.current; setLoading(true); setError('');
    try {
      if (tab === 'customers') {
        if (search) { const result = await apiRequest<Customer[]>(`/customers/search?q=${encodeURIComponent(search)}`); if (current === sequence.current) { setCustomers(result); setPages(1); } }
        else { const result = await apiRequest<{ content: Customer[]; totalPages: number }>(`/customers/page?page=${page}&size=20`); if (current === sequence.current) { setCustomers(result.content); setPages(result.totalPages); } }
      } else {
        const params = new URLSearchParams({ page: String(page), size: '20' }); if (selectedCustomer) params.set('customerId', selectedCustomer.id);
        const result = await apiRequest<{ content: Review[]; totalPages: number }>(`/customer-reviews?${params}`); if (current === sequence.current) { setReviews(result.content); setPages(result.totalPages); }
      }
    } catch { if (current === sequence.current) setError(tr('Could not load these records. Please try again.', 'වාර්තා පූරණය කළ නොහැකි වුණා. නැවත උත්සාහ කරන්න.')); }
    finally { if (current === sequence.current) setLoading(false); }
  }, [tab, search, page, selectedCustomer, tr]);
  useFocusEffect(useCallback(() => { void load(); return () => { sequence.current++; }; }, [load]));
  const openRecorder = async () => {
    setRecording(true); setOrderId(''); setComment(''); setRating(null); setEligible([]); setRecordError(''); setSaving(true);
    try { const result = await apiRequest<EligibleOrder[]>(`/customer-reviews/eligible-orders${selectedCustomer ? `?customerId=${selectedCustomer.id}` : ''}`); setEligible(result); }
    catch { setRecordError(tr('Could not load delivered orders. Try again.', 'ලැබුණු ඇණවුම් පූරණය කළ නොහැකි වුණා. නැවත උත්සාහ කරන්න.')); } finally { setSaving(false); }
  };
  return <View style={ui.page}><ScrollView contentContainerStyle={ui.content} keyboardShouldPersistTaps="handled">
    <Text style={ui.title}>{tab === 'customers' ? tr('Know your customers', 'ඔබේ පාරිභෝගිකයන් හඳුනාගන්න') : tr('Customer reviews', 'පාරිභෝගික අදහස්')}</Text><Text style={ui.subtitle}>{tab === 'customers' ? tr('Find contact details and keep feedback from delivered orders together.', 'සම්බන්ධතා විස්තර සහ ලැබුණු ඇණවුම් ගැන දුන් අදහස් එක තැනකින් බලන්න.') : tr('Feedback about your delivered orders.', 'ලැබුණු ඇණවුම් ගැන පාරිභෝගිකයන් දුන් අදහස්.')}</Text>
    <View style={ui.row}>{(['customers', 'reviews'] as const).map(value => <View key={value} style={{ flex: 1 }}><Action title={value === 'customers' ? tr('Customers', 'පාරිභෝගිකයන්') : tr('Customer reviews', 'පාරිභෝගික අදහස්')} secondary={tab !== value} onPress={() => { setTab(value); setPage(0); }} /></View>)}</View>
    {tab === 'customers' && <><Field label={tr('Search by name or email', 'නම හෝ ඊමේල් අනුව සොයන්න')} value={query} onChangeText={setQuery} maxLength={160} returnKeyType="search" onSubmitEditing={() => { setSearch(query.trim()); setPage(0); }} />
      <View style={ui.row}><Action secondary title={tr('Search', 'සොයන්න')} onPress={() => { setSearch(query.trim()); setPage(0); }} /><Action secondary title={tr('Show all', 'සියල්ල බලන්න')} onPress={() => { setQuery(''); setSearch(''); setPage(0); }} /></View></>}
    {tab === 'reviews' && <>
      {selectedCustomer && <View style={[ui.card, { flexDirection: 'row', alignItems: 'center' }]}><View style={{ flex: 1, gap: 5 }}><Text style={ui.label}>{selectedCustomer.displayName}</Text>{!!selectedCustomer.phone && <Text selectable style={ui.subtitle}>{selectedCustomer.phone}</Text>}</View>
        <Action secondary title={tr('All customers', 'සියලු දෙනා')} onPress={() => { setSelectedCustomer(null); setPage(0); }} /></View>}
      {owner && <Action title={tr('Record customer feedback', 'පාරිභෝගික අදහසක් සටහන් කරන්න')} onPress={() => { void openRecorder(); }} />}
    </>}
    {!!error && <><Banner text={error} error /><Action title={tr('Try again', 'නැවත උත්සාහ කරන්න')} secondary onPress={() => { void load(); }} /></>}
    {loading && <ActivityIndicator color={palette.primary} />}
    {!loading && !error && tab === 'customers' && !customers.length && <Banner text={tr('No customers found. Customer records added to this business will appear here.', 'පාරිභෝගිකයන් හමු නොවුණා. ඔබේ ව්‍යාපාරයට එකතු කරන පාරිභෝගික වාර්තා මෙහි පෙන්වයි.')} />}
    {!loading && !error && tab === 'reviews' && !reviews.length && <Banner text={tr('No feedback recorded yet. Reviews about delivered orders will appear here.', 'තවම අදහස් සටහන් කර නැත. ලැබුණු ඇණවුම් ගැන දුන් අදහස් මෙහි පෙන්වයි.')} />}
    {tab === 'customers' && customers.map(customer => <View key={customer.id} style={ui.card}>
      <Text style={ui.label}>{customer.displayName}</Text>{!!customer.phone && <Text selectable style={ui.subtitle}>{tr('Phone', 'දුරකථනය')}: {customer.phone}</Text>}{!!customer.email && <Text selectable style={ui.subtitle}>{customer.email}</Text>}
      <Text style={ui.subtitle}>{tr('Preferred language', 'කැමති භාෂාව')}: {customer.preferredLanguage === 'si' ? 'සිංහල' : customer.preferredLanguage === 'en' ? 'English' : customer.preferredLanguage}</Text>
      <Action secondary title={tr('View this customer’s reviews', 'මෙම පාරිභෝගිකයාගේ අදහස් බලන්න')} onPress={() => { setSelectedCustomer(customer); setTab('reviews'); setPage(0); }} />
    </View>)}
    {tab === 'reviews' && reviews.map(review => <View key={review.id} style={ui.card}>
      <Text style={ui.label}>{review.customerName}</Text>{review.rating != null && <Text accessibilityLabel={`${review.rating}/5`} style={{ color: '#936411', fontSize: 21 }}>{'★'.repeat(review.rating)}{'☆'.repeat(5 - review.rating)}</Text>}
      <Text style={ui.subtitle}>{review.products.join(', ')}</Text><Text selectable style={{ color: palette.ink, fontSize: 16, lineHeight: 25 }}>{review.comment}</Text>
      <Text style={{ color: palette.muted, fontSize: 12 }}>{tr('Recorded by your team', 'ඔබේ team එක සටහන් කළ අදහසක්')} · {new Date(review.recordedAt).toLocaleDateString(language === 'si' ? 'si-LK' : 'en-LK')}</Text>
      <Action secondary title={`${tr('View order', 'ඇණවුම බලන්න')} #${review.orderId.slice(0, 8)}`} onPress={() => router.push({ pathname: '/order/[id]', params: { id: review.orderId } })} />
    </View>)}
    {tab === 'reviews' && <Text style={ui.subtitle}>{tr('Feedback recorded by your team is labeled clearly. Automatic collection from WhatsApp and Messenger is not connected yet.', 'ඔබේ team එක සටහන් කරන අදහස් වෙනම සලකුණු කරයි. WhatsApp සහ Messenger හරහා ස්වයංක්‍රීයව අදහස් ලබාගැනීම තවම සම්බන්ධ කර නැත.')}</Text>}
    <View style={ui.row}><Action secondary title={tr('Previous', 'පෙර')} disabled={page === 0 || loading} onPress={() => setPage(page - 1)} /><Text style={ui.subtitle}>{page + 1}/{Math.max(1, pages)}</Text><Action secondary title={tr('Next', 'ඊළඟ')} disabled={page + 1 >= pages || loading} onPress={() => setPage(page + 1)} /></View>
  </ScrollView>
    <Modal visible={recording} animationType="slide" presentationStyle="pageSheet" onRequestClose={() => setRecording(false)}><SafeAreaView testID="customer-review-sheet" style={ui.page}><ScrollView keyboardShouldPersistTaps="handled" contentContainerStyle={ui.content}>
      <Text style={ui.title}>{tr('Record customer feedback', 'පාරිභෝගික අදහසක් සටහන් කරන්න')}</Text><Text style={ui.subtitle}>{tr('Choose a delivered order and copy what the customer told you. This stays in your business records.', 'ලැබුණු ඇණවුමක් තෝරා පාරිභෝගිකයා දුන් අදහස සටහන් කරන්න. මෙය ඔබේ ව්‍යාපාර වාර්තාවල තබාගනී.')}</Text>
      {saving && <ActivityIndicator color={palette.primary} />}
      {!eligible.length && !saving && <Banner text={tr('No delivered orders are waiting for feedback. Up to 50 recent eligible orders are shown.', 'අදහස් සටහන් කිරීමට ඉතිරි ලැබුණු ඇණවුම් නැත. සුදුසු නවතම ඇණවුම් උපරිම 50ක් පෙන්වයි.')} />}
      {eligible.map(order => <Pressable key={order.id} accessibilityRole="radio" accessibilityState={{ checked: orderId === order.id }} onPress={() => setOrderId(order.id)} style={[ui.card, orderId === order.id && { borderColor: palette.primary, backgroundColor: '#e5f3ed' }]}>
        <Text style={ui.label}>{orderId === order.id ? '◉ ' : '○ '}{order.customerName} · #{order.id.slice(0, 8)}</Text><Text style={ui.subtitle}>{order.products.join(', ')}</Text>
      </Pressable>)}
      {!!orderId && <>
        <Text style={ui.label}>{tr('Rating, if the customer gave one', 'පාරිභෝගිකයා ලකුණු දී ඇත්නම් පමණක් තෝරන්න')}</Text><View style={{ flexDirection: 'row', gap: 6 }}>{[1, 2, 3, 4, 5].map(value => <Pressable key={value} accessibilityRole="button" accessibilityLabel={`${value} ★`} onPress={() => setRating(rating === value ? null : value)} style={{ flex: 1, minHeight: 48, borderRadius: 12, alignItems: 'center', justifyContent: 'center', backgroundColor: rating === value ? palette.primary : '#e4f2ed' }}><Text style={{ fontWeight: '700', fontSize: 15, color: rating === value ? '#fff' : palette.primary }}>{value} ★</Text></Pressable>)}</View>
        <Text style={ui.subtitle}>{rating == null ? tr('No rating selected. You can save written feedback without stars.', 'ලකුණු තෝරා නැත. ලිඛිත අදහස පමණක් සුරැකිය හැකියි.') : `${rating}/5`}</Text>
        <Field label={tr('Customer’s feedback', 'පාරිභෝගිකයා දුන් අදහස')} value={comment} onChangeText={setComment} multiline maxLength={4000} />
        <Action title={tr('Save customer feedback', 'පාරිභෝගික අදහස සුරකින්න')} busy={saving} disabled={!comment.trim()} onPress={() => {
          setSaving(true); setRecordError(''); void apiRequest('/customer-reviews', { method: 'POST', body: { orderId, rating, comment: comment.trim() } })
            .then(async () => { setRecording(false); await load(); }).catch(() => setRecordError(tr('Could not save. Feedback may already exist for this order. Reload before trying again.', 'සුරැකීමට නොහැකි වුණා. මෙම ඇණවුමට අදහසක් දැනටමත් සටහන් වී තිබිය හැකියි. නැවත උත්සාහ කිරීමට පෙර පූරණය කරන්න.'))).finally(() => setSaving(false));
        }} />
      </>}
      {!!recordError && <><Banner text={recordError} error /><Action secondary title={tr('Reload feedback', 'අදහස් නැවත පූරණය කරන්න')} onPress={() => { setRecording(false); void load(); }} /></>}<Action secondary title={tr('Close', 'වසන්න')} onPress={() => setRecording(false)} />
    </ScrollView></SafeAreaView></Modal>
  </View>;
}
