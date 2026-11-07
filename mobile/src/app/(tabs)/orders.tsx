import React, { useCallback, useRef, useState } from 'react';
import { ActivityIndicator, Modal, Platform, Pressable, RefreshControl, ScrollView, Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import DateTimePicker from '@react-native-community/datetimepicker';
import { router, useFocusEffect } from 'expo-router';
import { Action, Banner, Field, palette, ui } from '../../components/MobileUI';
import { useLanguage } from '../../context/LanguageContext';
import { BusinessApi, dateString, FulfillmentOrder, localDateRange } from '../../services/business';

export default function MobileOrders() {
  const { tr, language } = useLanguage(); const [section, setSection] = useState('CONFIRMED');
  const [orders, setOrders] = useState<FulfillmentOrder[]>([]); const [page, setPage] = useState(0); const [pages, setPages] = useState(1);
  const [from, setFrom] = useState(''); const [to, setTo] = useState(''); const [loading, setLoading] = useState(true); const [error, setError] = useState('');
  const [datesOpen, setDatesOpen] = useState(false); const [draftFrom, setDraftFrom] = useState(''); const [draftTo, setDraftTo] = useState('');
  const [picker, setPicker] = useState<'from' | 'to' | null>(null); const sequence = useRef(0);
  const labels: [string, string][] = [['CONFIRMED', tr('Confirmed', 'තහවුරු කළ')], ['HANDED_TO_DELIVERY', tr('Handover to delivery company', 'බෙදාහැරීමට භාරදුන්')],
    ['DELIVERED', tr('Delivered', 'ලැබුණු')], ['NOT_DELIVERED', tr('Not delivered', 'ලැබී නැති')], ['PAYMENT_REVIEW', tr('Payment review', 'ගෙවීම් පරීක්ෂාව')], ['DRAFT', tr('Drafts', 'කෙටුම්පත්')], ['', tr('All orders', 'සියලු ඇණවුම්')]];
  const load = useCallback(async () => {
    const current = ++sequence.current; setLoading(true); setError('');
    try { const result = await BusinessApi.orders(section, from, to, page); if (current === sequence.current) { setOrders(result.content); setPages(result.totalPages); } }
    catch { if (current === sequence.current) setError(tr('Could not load orders. Try again.', 'ඇණවුම් පූරණය කළ නොහැකි වුණා. නැවත උත්සාහ කරන්න.')); }
    finally { if (current === sequence.current) setLoading(false); }
  }, [section, from, to, page, tr]);
  useFocusEffect(useCallback(() => { void load(); return () => { sequence.current++; }; }, [load]));
  const apply = (start: string, end: string) => { try { localDateRange(start, end); setFrom(start); setTo(end); setPage(0); setDatesOpen(false); setPicker(null); }
    catch { setError(tr('Choose a valid date range.', 'නිවැරදි දින පරාසයක් තෝරන්න.')); } };
  const timestamp = (order: FulfillmentOrder) => {
    switch (section) {
      case 'CONFIRMED': return order.confirmedAt;
      case 'HANDED_TO_DELIVERY': return order.handedOverAt;
      case 'DELIVERED': return order.deliveredAt;
      case 'NOT_DELIVERED': return order.notDeliveredAt;
      default: return order.createdAt;
    }
  };
  return <View style={ui.page}>
    <View style={{ padding: 16, gap: 12 }}><Text style={ui.title}>{tr('Your orders', 'ඔබේ ඇණවුම්')}</Text>
      <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: 8 }}>{labels.map(([value, label]) => <Pressable key={value} accessibilityRole="tab" accessibilityState={{ selected: section === value }}
        onPress={() => { setSection(value); setPage(0); }} style={{ padding: 12, minHeight: 48, borderRadius: 24, backgroundColor: section === value ? palette.primary : '#dfece6', justifyContent: 'center' }}>
        <Text style={{ fontWeight: '700', color: section === value ? '#fff' : palette.ink }}>{label}</Text>
      </Pressable>)}</ScrollView>
      <Action secondary title={from || to ? `${from || '…'} → ${to || '…'}` : tr('Choose date range', 'දින පරාසය තෝරන්න')} onPress={() => { setDraftFrom(from); setDraftTo(to); setDatesOpen(true); }} />
      {!!error && <Banner text={error} error />}
    </View>
    <ScrollView contentContainerStyle={ui.content} refreshControl={<RefreshControl refreshing={loading} onRefresh={() => { void load(); }} />}>
      {loading && !orders.length && <ActivityIndicator color={palette.primary} />}
      {!loading && !orders.length && <Banner text={tr('No orders in this section and date range.', 'මෙම කොටසේ තෝරාගත් දින පරාසයට ඇණවුම් නැත.')} />}
      {orders.map(order => <Pressable key={order.id} accessibilityRole="button" onPress={() => router.push({ pathname: '/order/[id]', params: { id: order.id } })} style={ui.card}>
        <View style={{ flexDirection: 'row', justifyContent: 'space-between', gap: 12 }}><Text style={ui.label}>#{order.id.slice(0, 8)}</Text><Text style={{ color: palette.primary, fontWeight: '800', fontSize: 19 }}>{order.currency} {(order.totalMinor / 100).toLocaleString()}</Text></View>
        {order.items.map((item, i) => <Text key={i} style={ui.subtitle}>{item.productName}{item.variantName ? ` · ${item.variantName}` : ''} × {item.quantity}</Text>)}
        {!!order.trackingNumber && <Text style={ui.label}>{order.courierName} · {order.trackingNumber}</Text>}
        <Text style={{ color: palette.muted, fontSize: 13 }}>{labels.find(([value]) => value === order.status)?.[1] || order.status}</Text>
        <Text style={{ color: palette.muted, fontSize: 12 }}>{timestamp(order) ? new Date(timestamp(order)!).toLocaleString(language === 'si' ? 'si-LK' : 'en-LK') : tr('Date not recorded', 'දිනය වාර්තා වී නැත')}</Text>
        <Text style={{ color: palette.primary, fontWeight: '700' }}>{tr('View order →', 'ඇණවුම බලන්න →')}</Text>
      </Pressable>)}
      <View style={ui.row}><Action title={tr('Previous', 'පෙර')} secondary disabled={page === 0 || loading} onPress={() => setPage(page - 1)} />
        <Text style={ui.subtitle}>{page + 1} / {Math.max(1, pages)}</Text><Action title={tr('Next', 'ඊළඟ')} secondary disabled={page + 1 >= pages || loading} onPress={() => setPage(page + 1)} /></View>
    </ScrollView>
    <Modal visible={datesOpen} presentationStyle="pageSheet" animationType="slide" onRequestClose={() => setDatesOpen(false)}><SafeAreaView style={ui.page}><ScrollView contentContainerStyle={ui.content}>
      <Text style={ui.title}>{tr('Date range', 'දින පරාසය')}</Text><Text style={ui.subtitle}>{tr("Uses this section's confirmation, handover, or delivery date. The final day is included.", 'අදාළ කොටසේ තහවුරු කළ, භාරදුන් හෝ ලැබුණු දිනය භාවිත කරයි. අවසන් දිනයත් ඇතුළත් වේ.')}</Text>
      <Action secondary title={tr('Today', 'අද')} onPress={() => apply(dateString(new Date()), dateString(new Date()))} />
      <Action secondary title={tr('Last 7 days', 'පසුගිය දින 7')} onPress={() => { const start = new Date(); start.setDate(start.getDate() - 6); apply(dateString(start), dateString(new Date())); }} />
      <Action secondary title={tr('All dates', 'සියලු දින')} onPress={() => apply('', '')} />
      {Platform.OS === 'web' ? <><Field label={tr('From (YYYY-MM-DD)', 'සිට (YYYY-MM-DD)')} value={draftFrom} onChangeText={setDraftFrom} />
        <Field label={tr('To (YYYY-MM-DD)', 'දක්වා (YYYY-MM-DD)')} value={draftTo} onChangeText={setDraftTo} /></> : <>
        <Action secondary title={`${tr('From', 'සිට')}: ${draftFrom || '—'}`} onPress={() => setPicker('from')} />
        <Action secondary title={`${tr('To', 'දක්වා')}: ${draftTo || '—'}`} onPress={() => setPicker('to')} />
        {picker && <DateTimePicker mode="date" value={new Date(`${(picker === 'from' ? draftFrom : draftTo) || dateString(new Date())}T12:00:00`)} onChange={(event, date) => {
          if (date) { if (picker === 'from') setDraftFrom(dateString(date)); else setDraftTo(dateString(date)); }
          if (Platform.OS === 'android' || event.type === 'dismissed') setPicker(null);
        }} />}
      </>}
      {!!error && <Banner text={error} error />}<Action title={tr('Apply range', 'දින පරාසය යොදන්න')} onPress={() => apply(draftFrom, draftTo)} /><Action secondary title={tr('Close', 'වසන්න')} onPress={() => setDatesOpen(false)} />
    </ScrollView></SafeAreaView></Modal>
  </View>;
}
