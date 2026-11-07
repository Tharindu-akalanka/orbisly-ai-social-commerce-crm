import React, { useState } from 'react';
import { KeyboardAvoidingView, Platform, ScrollView, Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { Action, Banner, Field, palette, ui } from '../components/MobileUI';
import { useAuth } from '../context/AuthContext';
import { useLanguage } from '../context/LanguageContext';

export default function Login() {
  const { tr, language, choose } = useLanguage(); const { login, register, baseUrl, updateBaseUrl } = useAuth();
  const [creating, setCreating] = useState(false); const [email, setEmail] = useState(''); const [password, setPassword] = useState('');
  const [name, setName] = useState(''); const [business, setBusiness] = useState(''); const [busy, setBusy] = useState(false); const [error, setError] = useState('');
  const [serverOpen, setServerOpen] = useState(false); const [server, setServer] = useState(baseUrl);
  const submit = async () => {
    if (!email.trim() || !password || creating && (!name.trim() || !business.trim() || password.length < 12)) {
      setError(tr('Fill in the required details. New passwords need at least 12 characters.', 'අවශ්‍ය විස්තර පුරවන්න. අලුත් මුරපදයට අවම අක්ෂර 12ක් අවශ්‍යයි.')); return;
    }
    setBusy(true); setError('');
    try {
      if (creating) await register({ businessName: business.trim(), ownerName: name.trim(), ownerEmail: email.trim(), password });
      else await login(email.trim(), password);
    } catch { setError(tr('Could not sign in or create this account. Check your details and connection.', 'ගිණුමට ඇතුළු වීමට හෝ ගිණුම සෑදීමට නොහැකි වුණා. විස්තර සහ සම්බන්ධතාවය පරීක්ෂා කරන්න.')); }
    finally { setBusy(false); }
  };
  return <SafeAreaView style={ui.page}><KeyboardAvoidingView style={{ flex: 1 }} behavior={Platform.OS === 'ios' ? 'padding' : undefined}>
    <ScrollView keyboardShouldPersistTaps="handled" contentContainerStyle={[ui.content, { flexGrow: 1, justifyContent: 'center', padding: 24 }]}>
      <Text style={{ fontSize: 24, fontWeight: '900', color: palette.primary }}>◉ Orbisly</Text><Text style={[ui.title, { fontSize: 32, lineHeight: 44 }]}>{tr('Your business.\nA little more effortless.', 'ඔබේ ව්‍යාපාරයට\nදක්ෂ සහායකයෙක්.')}</Text>
      <Text style={ui.subtitle}>{tr('Conversations, orders and your AI assistant — together on your phone.', 'කතාබස්, ඇණවුම් සහ ඔබේ AI සහායකයා — ඔබේ දුරකථනයෙන්ම.')}</Text>
      <View style={ui.card}><Text style={ui.label}>{creating ? tr('Create your business', 'ඔබේ ව්‍යාපාර ගිණුම සාදන්න') : tr('Welcome back', 'නැවත සාදරයෙන් පිළිගනිමු')}</Text>
        {creating && <><Field label={tr('Business name', 'ව්‍යාපාරයේ නම')} value={business} onChangeText={setBusiness} maxLength={160} />
          <Field label={tr('Your name', 'ඔබේ නම')} value={name} onChangeText={setName} maxLength={120} /></>}
        <Field label={tr('Email', 'ඊමේල්')} value={email} onChangeText={setEmail} autoCapitalize="none" autoCorrect={false} keyboardType="email-address" textContentType="emailAddress" />
        <Field label={tr('Password', 'මුරපදය')} value={password} onChangeText={setPassword} secureTextEntry textContentType={creating ? 'newPassword' : 'password'} />
        {!!error && <Banner text={error} error />}
        {creating && <Banner text={tr('Test mode: registration invoices are simulated. No card or real payment is requested.', 'පරීක්ෂණ මාදිලිය: ලියාපදිංචි බිල්පත් අනුකරණ පමණයි. සැබෑ ගෙවීමක් හෝ කාඩ්පතක් ඉල්ලන්නේ නැත.')} />}
        <Action title={creating ? tr('Create business account', 'ව්‍යාපාර ගිණුම සාදන්න') : tr('Sign in', 'ඇතුළු වන්න')} busy={busy} onPress={() => { void submit(); }} />
        <Action secondary title={creating ? tr('I already have an account', 'මට දැනටමත් ගිණුමක් තියෙනවා') : tr('New here? Create an account', 'අලුත්ද? ගිණුමක් සාදන්න')} disabled={busy} onPress={() => { setCreating(!creating); setError(''); }} />
      </View><Action secondary title={language === 'si' ? 'Switch to English' : 'සිංහල භාවිත කරන්න'} onPress={() => { void choose(language === 'si' ? 'en' : 'si'); }} />
      {__DEV__ && <><Action secondary title={tr('Development server settings', 'Development server සැකසුම්')} onPress={() => setServerOpen(!serverOpen)} />
        {serverOpen && <View style={ui.card}><Field label="API address" value={server} onChangeText={setServer} autoCapitalize="none" /><Action title="Save server" onPress={() => { void updateBaseUrl(server.trim()).then(() => setServerOpen(false)); }} /></View>}</>}
    </ScrollView>
  </KeyboardAvoidingView></SafeAreaView>;
}
