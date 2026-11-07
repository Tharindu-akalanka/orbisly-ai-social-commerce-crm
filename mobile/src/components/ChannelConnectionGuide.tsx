import React, { useState } from 'react';
import { Pressable, ScrollView, Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { Ionicons } from '@expo/vector-icons';
import { useLanguage } from '../context/LanguageContext';
import { Action, Banner, palette, ui } from './MobileUI';

export function ChannelConnectionGuide() {
  const { tr } = useLanguage(); const [channel, setChannel] = useState<'WhatsApp' | 'Messenger' | null>(null); const [step, setStep] = useState(0);
  const steps = channel === 'WhatsApp' ? [
    [tr('Have your business number ready', 'ව්‍යාපාර අංකය සූදානම් කරගන්න'), tr('Use the phone number you want customers to message. Make sure you can receive a verification code if Meta asks for one.', 'පාරිභෝගිකයන් පණිවිඩ එවිය යුතු අංකය භාවිත කරන්න. Meta ඉල්ලුවොත් verification code එක ලබාගත හැකි බව තහවුරු කරගන්න.')],
    [tr('Sign in and choose your business', 'ඇතුළු වී ඔබේ ව්‍යාපාරය තෝරන්න'), tr('The official Meta window will guide you to sign in, choose your business and select or add your WhatsApp number. Follow any verification steps shown there.', 'නිල Meta කවුළුවෙන් ඇතුළු වී ව්‍යාපාරය තෝරා WhatsApp අංකය තෝරන්න හෝ එකතු කරන්න. පෙන්වන තහවුරු කිරීමේ පියවර අනුගමනය කරන්න.')],
    [tr('Allow access and check the connection', 'අවසර දී සම්බන්ධතාවය පරීක්ෂා කරන්න'), tr('Review the requested message permissions, allow access and return to Orbisly. Orbisly will show Connected only after it verifies that the channel works.', 'පණිවිඩ සඳහා ඉල්ලන අවසර පරීක්ෂා කර අවසර දෙන්න. Orbisly වෙත ආපසු එන්න. සම්බන්ධතාවය වැඩ කරන බව පරීක්ෂා කළ පසු පමණක් Connected ලෙස පෙන්වයි.')],
  ] : [
    [tr('Have access to your Facebook Page', 'Facebook Page එකට අවසර තිබිය යුතුයි'), tr('Use the Meta account that manages the Facebook Page customers message. Make sure the Page is available in that account.', 'පාරිභෝගිකයන් පණිවිඩ එවන Facebook Page එක කළමනාකරණය කරන Meta ගිණුම භාවිත කරන්න. එම ගිණුමෙන් Page එකට පිවිසිය හැකි බව බලන්න.')],
    [tr('Sign in and choose your Page', 'ඇතුළු වී Page එක තෝරන්න'), tr('In the official Meta window, sign in and choose the Facebook Page you want to connect to Orbisly.', 'නිල Meta කවුළුවෙන් ඇතුළු වී Orbislyට සම්බන්ධ කිරීමට අවශ්‍ය Facebook Page එක තෝරන්න.')],
    [tr('Allow message access and return', 'පණිවිඩ සඳහා අවසර දී ආපසු එන්න'), tr('Review the permissions, allow Orbisly to manage the Page messages and return here. Orbisly will verify the connection before showing Connected.', 'අවසර පරීක්ෂා කර Page messages කළමනාකරණයට Orbislyට අවසර දෙන්න. මෙතැනට ආපසු එන්න. Connected පෙන්වීමට පෙර සම්බන්ධතාවය පරීක්ෂා කරයි.')],
  ];
  return <SafeAreaView edges={['bottom']} style={ui.page}><ScrollView contentContainerStyle={ui.content}>
    {!channel ? <>
      <Text style={ui.title}>{tr('Where do your customers message you?', 'පාරිභෝගිකයන් පණිවිඩ එවන්නේ කොහෙන්ද?')}</Text>
      <Text style={ui.subtitle}>{tr('Choose a channel to see exactly what you will need to do.', 'ඔබ කළ යුතු දේ පියවරෙන් පියවර බැලීමට මාධ්‍යයක් තෝරන්න.')}</Text>
      {(['WhatsApp', 'Messenger'] as const).map(value => <Pressable key={value} accessibilityRole="button" accessibilityLabel={`${tr('Set up', 'සකසන්න')} ${value}`} onPress={() => { setChannel(value); setStep(0); }} style={ui.card}>
        <View style={ui.row}><Ionicons name={value === 'WhatsApp' ? 'logo-whatsapp' : 'chatbubble-ellipses-outline'} size={30} color={palette.primary} /><Text style={ui.title}>{value}</Text></View>
        <Text style={ui.subtitle}>{value === 'WhatsApp' ? tr('Connect your business phone number.', 'ඔබේ ව්‍යාපාර දුරකථන අංකය සම්බන්ධ කරන්න.') : tr('Connect messages from your Facebook Page.', 'ඔබේ Facebook Page එකේ පණිවිඩ සම්බන්ධ කරන්න.')}</Text>
        <Text style={{ fontWeight: '700', color: palette.primary }}>{tr('View the 3-step guide →', 'පියවර 3ක මාර්ගෝපදේශය බලන්න →')}</Text>
      </Pressable>)}
      <Banner text={tr('Channel connections are not available yet. You can explore the setup guide while the connection service is being prepared.', 'මාධ්‍ය සම්බන්ධ කිරීම තවම ලබාගත නොහැකියි. එම සේවාව සූදානම් කරන අතරතුර සැකසුම් මාර්ගෝපදේශය බලන්න පුළුවන්.')} />
    </> : <>
      <Text style={{ color: palette.primary, fontWeight: '700' }}>{channel} · {tr('Connection guide', 'සම්බන්ධ කිරීමේ මාර්ගෝපදේශය')}</Text>
      <Text style={ui.title}>{tr(`Step ${step + 1} of 3`, `පියවර 3න් ${step + 1}`)}</Text>
      <View style={ui.row}>{[0, 1, 2].map(index => <View key={index} style={{ flex: 1, height: 5, borderRadius: 3, backgroundColor: index === step ? palette.primary : '#d5e6de' }} />)}</View>
      <View style={ui.card}><Text style={[ui.title, { fontSize: 22 }]}>{steps[step][0]}</Text><Text style={ui.subtitle}>{steps[step][1]}</Text></View>
      <Banner text={tr('This is a walkthrough. The live connection action is not enabled yet.', 'මෙය පියවර පැහැදිලි කිරීමකි. සැබෑ සම්බන්ධ කිරීමේ ක්‍රියාව තවම සක්‍රීය නැත.')} />
      {step < 2 && <Action title={tr('Next step', 'ඊළඟ පියවර')} onPress={() => setStep(step + 1)} />}
      {step > 0 && <Action secondary title={tr('Previous step', 'පෙර පියවර')} onPress={() => setStep(step - 1)} />}
      <Action secondary title={tr('Choose another channel', 'වෙනත් මාධ්‍යයක් තෝරන්න')} onPress={() => setChannel(null)} />
    </>}
  </ScrollView></SafeAreaView>;
}
