import React, { useCallback, useState } from 'react';
import { ActivityIndicator, ScrollView, Text, View } from 'react-native';
import { useFocusEffect, useLocalSearchParams } from 'expo-router';
import { useAuth } from '../../context/AuthContext';
import { useLanguage } from '../../context/LanguageContext';
import { Action, Banner, confirmAction, Field, palette, ui } from '../../components/MobileUI';
import { BusinessApi, FulfillmentOrder } from '../../services/business';
import { apiRequest } from '../../services/api';

export default function OrderDetails() {
  const { id } = useLocalSearchParams<{ id: string }>(); const { tr, language } = useLanguage(); const { user } = useAuth();
  const owner = ['TENANT_OWNER', 'ADMIN'].includes(user?.role || '');
  const [order, setOrder] = useState<FulfillmentOrder | null>(null); const [error, setError] = useState(''); const [busy, setBusy] = useState(false);
  const [courier, setCourier] = useState(''); const [tracking, setTracking] = useState('');
  const load = useCallback(async () => { const result = await BusinessApi.order(id); setOrder(result); }, [id]);
  useFocusEffect(useCallback(() => { void load().catch(() => setError(tr('Could not load this order.', 'මෙම ඇණවුම පූරණය කළ නොහැකි වුණා.'))); }, [load, tr]));
  const run = async (action: () => Promise<unknown>) => { if (busy) return; setBusy(true); setError('');
    try { await action(); await load(); } catch { setError(tr('Could not update this order. Reload and check its current status.', 'ඇණවුම යාවත්කාලීන කළ නොහැකි වුණා. නැවත පූරණය කර තත්ත්වය බලන්න.')); } finally { setBusy(false); } };
  const confirmReceipt = (received: boolean) => confirmAction(tr('Record customer response?', 'පාරිභෝගිකයාගේ පිළිතුර වාර්තා කරන්නද?'),
    tr('Only record what the customer explicitly confirmed for this order.', 'මෙම ඇණවුම ගැන පාරිභෝගිකයා පැහැදිලිව තහවුරු කළ පිළිතුර පමණක් වාර්තා කරන්න.'),
    tr('Confirm', 'තහවුරු කරන්න'), tr('Cancel', 'අවලංගු කරන්න'), () => { void run(() => BusinessApi.receipt(id, received)); });
  return <ScrollView style={ui.page} keyboardShouldPersistTaps="handled" contentContainerStyle={ui.content}>
    {!!error && <><Banner text={error} error /><Action title={tr('Reload', 'නැවත පූරණය')} secondary onPress={() => { void run(load); }} /></>}
    {!order ? <ActivityIndicator color={palette.primary} /> : <>
      <Text style={ui.title}>{tr('Order', 'ඇණවුම')} #{order.id.slice(0, 8)}</Text>
      <View style={ui.card}>{order.items.map((item, index) => <View key={index}><Text style={ui.label}>{item.productName}{item.variantName ? ` · ${item.variantName}` : ''}</Text><Text style={ui.subtitle}>× {item.quantity} · {order.currency} {(item.lineTotalMinor / 100).toLocaleString()}</Text></View>)}
        <Text style={ui.title}>{order.currency} {(order.totalMinor / 100).toLocaleString()}</Text>
        <Banner text={order.status === 'CONFIRMED' ? tr('Confirmed order', 'තහවුරු කළ ඇණවුම') : order.status === 'HANDED_TO_DELIVERY' ? tr('Handover to delivery company', 'බෙදාහැරීමේ ආයතනයට භාරදුන්') : order.status === 'DELIVERED' ? tr('Delivered', 'ලැබුණු ඇණවුම') : order.status === 'NOT_DELIVERED' ? tr('Not delivered', 'ලැබී නැති ඇණවුම') : order.status} />
      </View>
      {owner && order.status === 'CONFIRMED' && order.paymentStatus === 'PAID' && <View style={ui.card}><Text style={ui.label}>{tr('Ready to send?', 'බෙදාහැරීමට භාරදෙනවාද?')}</Text>
        <Field label={tr('Delivery company', 'බෙදාහැරීමේ ආයතනය')} value={courier} onChangeText={setCourier} maxLength={160} />
        <Field label={tr('Tracking number', 'Tracking අංකය')} value={tracking} onChangeText={setTracking} maxLength={160} autoCapitalize="none" />
        <Action title={tr('Hand over to delivery company', 'බෙදාහැරීමේ ආයතනයට භාරදෙන්න')} busy={busy} disabled={!courier.trim() || !tracking.trim()} onPress={() => { void run(() => BusinessApi.dispatch(id, courier.trim(), tracking.trim())); }} />
      </View>}
      {!!order.trackingNumber && <View style={ui.card}><Text style={ui.label}>{order.courierName}</Text><Text selectable style={ui.title}>{order.trackingNumber}</Text><Text style={ui.subtitle}>{tr('Estimated delivery: 3–5 working days after handover.', 'භාරදීමෙන් පසු වැඩකරන දින 3–5ක් තුළ ලැබීමට අපේක්ෂා කරයි.')}</Text></View>}
      {owner && order.status === 'PAYMENT_REVIEW' && <Action title={tr('Accept reviewed payment slip', 'පරීක්ෂා කළ ගෙවීම අනුමත කරන්න')} busy={busy} onPress={() => confirmAction(tr('Payment reviewed?', 'ගෙවීම පරීක්ෂා කළාද?'), tr('Confirm only after checking the transfer yourself.', 'ඔබ ගෙවීම පරීක්ෂා කළ පසු පමණක් අනුමත කරන්න.'), tr('Accept', 'අනුමත කරන්න'), tr('Cancel', 'අවලංගු කරන්න'), () => { void run(() => apiRequest(`/orders/${id}/payment-action/APPROVE`, { method: 'POST', body: { reason: 'Owner manually reviewed bank transfer' } })); })} />}
      {owner && ['HANDED_TO_DELIVERY', 'NOT_DELIVERED'].includes(order.status) && <View style={ui.card}><Text style={ui.label}>{tr('What did the customer say?', 'පාරිභෝගිකයා පැවසුවේ කුමක්ද?')}</Text>
        <Action title={tr('Customer confirmed: received', 'පාරිභෝගිකයා තහවුරු කළා: ලැබුණා')} disabled={busy} onPress={() => confirmReceipt(true)} />
        {order.status !== 'NOT_DELIVERED' && <Action secondary title={tr('Customer said: not received', 'පාරිභෝගිකයා පැවසුවා: ලැබී නැත')} disabled={busy} onPress={() => confirmReceipt(false)} />}
      </View>}
      <View style={ui.card}><Text style={ui.label}>{tr('Order timeline', 'ඇණවුමේ කාල සටහන')}</Text>
        {([[order.createdAt, tr('Created', 'සෑදූ දිනය')], [order.confirmedAt, tr('Confirmed', 'තහවුරු කළ දිනය')], [order.handedOverAt, tr('Handed over', 'භාරදුන් දිනය')], [order.deliveredAt, tr('Received', 'ලැබුණු දිනය')], [order.deliveryFollowUpAt, tr('Follow-up due', 'ලැබුණාදැයි අසන දිනය')]] as const).map(([date, label]) => date ? <Text key={label} style={ui.subtitle}>{label}{'\n'}{new Date(date).toLocaleString(language === 'si' ? 'si-LK' : 'en-LK')}</Text> : null)}
      </View><Banner text={tr('Live customer messaging is not connected yet. Updates are recorded; customer notifications have not been sent.', 'Customer messaging තවම සම්බන්ධ නැත. වෙනස්කම් වාර්තා කරයි; පාරිභෝගික දැනුම්දීම් තවම යවා නැත.')} />
    </>}
  </ScrollView>;
}
