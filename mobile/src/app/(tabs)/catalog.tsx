import React, { useCallback, useState } from 'react';
import { Image, Modal, ScrollView, Text, View } from 'react-native';
import * as ImagePicker from 'expo-image-picker';
import { SafeAreaView } from 'react-native-safe-area-context';
import { useFocusEffect } from 'expo-router';
import { useAuth } from '../../context/AuthContext';
import { useLanguage } from '../../context/LanguageContext';
import { Action, Banner, Field, ui } from '../../components/MobileUI';
import { apiRequest } from '../../services/api';
import { ProductPhoto, uploadProductPhoto } from '../../services/productPhotos';
import { ProductPhotoCover, ProductPhotoImage } from '../../components/ProductPhotoImage';

interface Product { id: string; name: string; priceMinor: number; currency: string; description: string; sku: string; availabilityStatus: string; customAttributes: string; productUrl: string }
interface Balance { variantId: string | null; available: number; onHand: number; reserved: number }
export default function Products() {
  const { tr } = useLanguage(); const { user } = useAuth(); const editable = ['TENANT_OWNER', 'ADMIN', 'CATALOG_MANAGER'].includes(user?.role || '');
  const [products, setProducts] = useState<Product[]>([]); const [page, setPage] = useState(0); const [pages, setPages] = useState(1);
  const [editing, setEditing] = useState<Product | null>(null); const [open, setOpen] = useState(false); const [busy, setBusy] = useState(false); const [error, setError] = useState('');
  const [name, setName] = useState(''); const [description, setDescription] = useState(''); const [price, setPrice] = useState(''); const [sku, setSku] = useState(''); const [availability, setAvailability] = useState('IN_STOCK');
  const [stock, setStock] = useState<Balance | null>(null); const [delta, setDelta] = useState(''); const [reason, setReason] = useState(''); const [uncertainStock, setUncertainStock] = useState(false);
  const [initialQuantity, setInitialQuantity] = useState('0');
  const [photos, setPhotos] = useState<ProductPhoto[]>([]); const [pendingPhotos, setPendingPhotos] = useState<ImagePicker.ImagePickerAsset[]>([]);
  const [notice, setNotice] = useState('');
  const load = useCallback(async () => { const result = await apiRequest<{ content: Product[]; totalPages: number }>(`/catalog/products/page?page=${page}&size=20`); setProducts(result.content); setPages(result.totalPages); }, [page]);
  useFocusEffect(useCallback(() => { void load().catch(() => setError(tr('Could not load products.', 'භාණ්ඩ පූරණය කළ නොහැකි වුණා.'))); }, [load, tr]));
  const loadStock = async (id: string) => { const balances = await apiRequest<Balance[]>(`/inventory/balances?productId=${id}`); setStock(balances.find(balance => !balance.variantId) || null); setUncertainStock(false); };
  const edit = async (product: Product | null) => { setEditing(product); setName(product?.name || ''); setDescription(product?.description || ''); setPrice(product ? (product.priceMinor / 100).toFixed(2) : ''); setSku(product?.sku || ''); setAvailability(product?.availabilityStatus || 'IN_STOCK'); setStock(null); setDelta(''); setReason(''); setError(''); setUncertainStock(false); setOpen(true);
    setInitialQuantity('0'); setPhotos([]); setPendingPhotos([]); setNotice('');
    if (product) try { await loadStock(product.id); setPhotos(await apiRequest<ProductPhoto[]>(`/catalog/products/${product.id}/media`)); } catch { setUncertainStock(true); } };
  const choices = [['IN_STOCK', tr('In stock', 'තොග ඇත')], ['OUT_OF_STOCK', tr('Out of stock', 'තොග නැත')], ['PREORDER', tr('Preorder', 'පෙර ඇණවුම්')], ['UNAVAILABLE', tr('Unavailable', 'දැනට ලබාගත නොහැක')]];
  return <View style={ui.page}><ScrollView contentContainerStyle={ui.content}>
    <Text style={ui.title}>{tr('Products & stock', 'භාණ්ඩ සහ තොග')}</Text><Text style={ui.subtitle}>{tr('Keep the details your assistant uses up to date.', 'Assistant භාවිත කරන භාණ්ඩ විස්තර යාවත්කාලීනව තබන්න.')}</Text>
    {editable && <Action title={tr('Add a product', 'භාණ්ඩයක් එකතු කරන්න')} onPress={() => { void edit(null); }} />}
    {!!error && !open && <Banner text={error} error />}
    {products.map(product => <View key={`${product.id}-${photos.length}`} style={ui.card}><ProductPhotoCover productId={product.id} /><Text style={ui.label}>{product.name}</Text><Text style={ui.title}>{product.currency} {(product.priceMinor / 100).toLocaleString()}</Text>
      <Text style={ui.subtitle}>{choices.find(([value]) => value === product.availabilityStatus)?.[1] || product.availabilityStatus}</Text>
      {!!product.description && <Text style={ui.subtitle}>{product.description}</Text>}
      {editable && <Action secondary title={tr('Edit details & stock', 'විස්තර සහ තොග වෙනස් කරන්න')} onPress={() => { void edit(product); }} />}
    </View>)}
    <View style={ui.row}><Action secondary title={tr('Previous', 'පෙර')} disabled={page === 0} onPress={() => setPage(page - 1)} /><Text style={ui.subtitle}>{page + 1}/{Math.max(1, pages)}</Text><Action secondary title={tr('Next', 'ඊළඟ')} disabled={page + 1 >= pages} onPress={() => setPage(page + 1)} /></View>
  </ScrollView><Modal visible={open} presentationStyle="pageSheet" animationType="slide" onRequestClose={() => setOpen(false)}><SafeAreaView style={ui.page}><ScrollView keyboardShouldPersistTaps="handled" contentContainerStyle={ui.content}>
    <Text style={ui.title}>{editing ? tr('Product details', 'භාණ්ඩ විස්තර') : tr('New product', 'අලුත් භාණ්ඩයක්')}</Text>
    <Field label={tr('Product name', 'භාණ්ඩයේ නම')} value={name} onChangeText={setName} maxLength={180} /><Field label={tr('Description', 'විස්තරය')} value={description} onChangeText={setDescription} multiline maxLength={2000} />
    <Field label={tr('Price (LKR)', 'මිල (රුපියල්)')} value={price} onChangeText={setPrice} keyboardType="decimal-pad" /><Field label={tr('SKU (optional)', 'භාණ්ඩ කේතය (අත්‍යවශ්‍ය නැත)')} value={sku} onChangeText={setSku} maxLength={120} />
    {!editing && <Field label={tr('Starting stock quantity', 'ආරම්භක තොග ප්‍රමාණය')} value={initialQuantity} onChangeText={setInitialQuantity} keyboardType="number-pad" />}
    <Text style={ui.label}>{tr('Product photos', 'භාණ්ඩයේ ඡායාරූප')}</Text>
    <Text style={ui.subtitle}>{tr('Choose JPEG or PNG photos, up to 10 MB each. Photos upload when you save.', 'එකක් 10 MB දක්වා JPEG හෝ PNG ඡායාරූප තෝරන්න. සුරකින විට ඡායාරූප එකතු වේ.')}</Text>
    <ScrollView horizontal contentContainerStyle={{ gap: 12 }}>
      {photos.filter(photo => photo.status === 'CLEAN' && photo.contentType.startsWith('image/')).map(photo => <ProductPhotoImage key={photo.id} photo={photo} />)}
      {pendingPhotos.map((photo, index) => <View key={`${photo.uri}-${index}`} style={{ gap: 6 }}><Image source={{ uri: photo.uri }} style={{ width: 112, height: 112, borderRadius: 12 }} /><Action secondary disabled={busy} title={tr('Remove', 'ඉවත් කරන්න')} onPress={() => setPendingPhotos(previous => previous.filter((_, i) => i !== index))} /></View>)}
    </ScrollView>
    <Action secondary disabled={busy || pendingPhotos.length >= 5} title={tr('Add photos', 'ඡායාරූප එකතු කරන්න')} onPress={() => {
      void ImagePicker.launchImageLibraryAsync({ mediaTypes: ['images'], allowsMultipleSelection: true, selectionLimit: 5 - pendingPhotos.length, quality: 0.85 }).then(result => {
        if (result.canceled) return;
        const valid = result.assets.filter(photo => (!photo.fileSize || photo.fileSize <= 10 * 1024 * 1024) && (!photo.mimeType || ['image/jpeg', 'image/png'].includes(photo.mimeType)));
        if (valid.length !== result.assets.length) setError(tr('Use JPEG or PNG photos up to 10 MB each.', 'එකක් 10 MB දක්වා JPEG හෝ PNG ඡායාරූප භාවිත කරන්න.'));
        setPendingPhotos(previous => [...previous, ...valid].slice(0, 5));
      }).catch(() => setError(tr('Could not open your photos. Try again.', 'ඡායාරූප විවෘත කළ නොහැකි වුණා. නැවත උත්සාහ කරන්න.')));
    }} />
    <Text style={ui.label}>{tr('Availability', 'තොග තත්ත්වය')}</Text><View style={ui.row}>{choices.map(([value, label]) => <Action key={value} secondary={availability !== value} title={label} onPress={() => setAvailability(value)} />)}</View>
    {!!error && <Banner text={error} error />}
    {!!notice && <Banner text={notice} />}
    <Action title={tr('Save product', 'භාණ්ඩය සුරකින්න')} busy={busy} disabled={!name.trim()} onPress={() => {
      if (!/^\d+(\.\d{1,2})?$/.test(price) || !Number.isSafeInteger(Math.round(Number(price) * 100))) { setError(tr('Enter a valid price with at most two decimal places.', 'උපරිම දශම ස්ථාන දෙකක් ඇති නිවැරදි මිලක් ඇතුළත් කරන්න.')); return; }
      if (!editing && (!/^\d+$/.test(initialQuantity) || !Number.isSafeInteger(Number(initialQuantity)) || Number(initialQuantity) > 2147483647)) { setError(tr('Enter a whole starting quantity of zero or more.', 'බිංදුව හෝ ඊට වැඩි පූර්ණ තොග ප්‍රමාණයක් ඇතුළත් කරන්න.')); return; }
      setBusy(true); setError(''); setNotice(''); const body = { name: name.trim(), description, priceMinor: Math.round(Number(price) * 100), currency: editing?.currency || 'LKR', sku: sku.trim() || null, availabilityStatus: availability, customAttributes: editing?.customAttributes || '{}', productUrl: editing?.productUrl || null, ...(!editing ? { initialQuantity: Number(initialQuantity) } : {}) };
      void apiRequest<Product>(editing ? `/catalog/products/${editing.id}` : '/catalog/products', { method: editing ? 'PATCH' : 'POST', body }).then(async product => {
        setEditing(product);
        const queue = [...pendingPhotos];
        for (let i = 0; i < queue.length; i++) {
          try { const uploaded = await uploadProductPhoto(product.id, queue[i]); setPhotos(previous => [...previous, uploaded]); setPendingPhotos(previous => previous.slice(1)); }
          catch { setError(tr('Product and stock saved. A photo could not be uploaded. Check the saved photos before trying again.', 'භාණ්ඩය සහ තොගය සුරැකුණා. ඡායාරූපයක් එකතු කළ නොහැකි වුණා. නැවත උත්සාහ කිරීමට පෙර සුරැකි ඡායාරූප බලන්න.')); await load(); await loadStock(product.id); return; }
        }
        setNotice(tr('Product, stock and photos saved.', 'භාණ්ඩය, තොගය සහ ඡායාරූප සුරැකුණා.'));
        await load(); await loadStock(product.id);
      }).catch(() => setError(tr('Could not save. Reload the catalog to check before trying again.', 'සුරැකීමට නොහැකි වුණා. නැවත උත්සාහ කිරීමට පෙර භාණ්ඩ ලැයිස්තුව පූරණය කර පරීක්ෂා කරන්න.'))).finally(() => setBusy(false));
    }} />
    {!!editing && <View style={ui.card}><Text style={ui.label}>{tr('Base product stock', 'ප්‍රධාන භාණ්ඩයේ තොගය')}</Text><Text style={ui.subtitle}>{stock ? `${tr('Available', 'ලබාගත හැකි')}: ${stock.available} · ${tr('Reserved', 'වෙන්කළ')}: ${stock.reserved}` : tr('No base stock balance recorded.', 'ප්‍රධාන තොග ප්‍රමාණයක් වාර්තා කර නැත.')}</Text>
      <Text style={ui.subtitle}>{tr('Add received units or subtract removed units. Variant quantities are managed separately.', 'ලැබුණු භාණ්ඩ එකතු කරන්න හෝ ඉවත් කළ භාණ්ඩ අඩු කරන්න. Variants සඳහා තොග වෙනම පාලනය වේ.')}</Text>
      <Field label={tr('Stock change, e.g. 5 or -2', 'තොග වෙනස, උදා. 5 හෝ -2')} value={delta} onChangeText={setDelta} keyboardType="numbers-and-punctuation" />
      <Field label={tr('Reason for change', 'වෙනස් කිරීමට හේතුව')} value={reason} onChangeText={setReason} maxLength={100} />
      {uncertainStock && <Banner text={tr('Stock could not be verified. Reload it before attempting an adjustment.', 'තොගය තහවුරු කළ නොහැකි වුණා. වෙනස් කිරීමට පෙර නැවත පූරණය කරන්න.')} error />}
      <Action secondary title={tr('Reload stock', 'තොගය නැවත පූරණය කරන්න')} disabled={busy} onPress={() => { setBusy(true); void loadStock(editing.id).catch(() => setUncertainStock(true)).finally(() => setBusy(false)); }} />
      <Action title={tr('Apply stock change', 'තොග වෙනස යොදන්න')} disabled={uncertainStock || !reason.trim() || !/^-?\d+$/.test(delta) || !Number(delta)} busy={busy} onPress={() => {
        const amount = Number(delta); if (!Number.isSafeInteger(amount) || amount < -2147483648 || amount > 2147483647) return;
        setBusy(true); setError(''); void apiRequest('/inventory/adjust', { method: 'POST', body: { productId: editing.id, delta: amount, reason: reason.trim(), referenceId: `mobile-${Date.now()}-${Math.random().toString(36).slice(2)}` } })
          .then(async () => { setDelta(''); setReason(''); await loadStock(editing.id); })
          .catch(() => { setUncertainStock(true); setError(tr('The result is uncertain or the change was rejected. Reload stock before trying again.', 'ප්‍රතිඵලය අවිනිශ්චිතයි හෝ වෙනස ප්‍රතික්ෂේප වී ඇත. නැවත උත්සාහ කිරීමට පෙර තොගය පූරණය කරන්න.')); }).finally(() => setBusy(false));
      }} />
    </View>}
    <Action secondary title={tr('Done', 'අවසන්')} disabled={busy} onPress={() => setOpen(false)} />
  </ScrollView></SafeAreaView></Modal></View>;
}
