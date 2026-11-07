import React from 'react';
import { ActivityIndicator, Alert, Platform, Pressable, StyleSheet, Text, TextInput, TextInputProps, View } from 'react-native';

export const palette = { primary: '#087f72', ink: '#123634', muted: '#536d68', background: '#f3f7f5', line: '#d7e5df', danger: '#a12b35' };
export function confirmAction(title: string, message: string, confirm: string, cancel: string, action: () => void) {
  if (Platform.OS === 'web') { if (window.confirm(`${title}\n${message}`)) action(); return; }
  Alert.alert(title, message, [{ text: cancel, style: 'cancel' }, { text: confirm, onPress: action }]);
}
export function Action({ title, onPress, disabled, busy, secondary = false }: { title: string; onPress: () => void; disabled?: boolean; busy?: boolean; secondary?: boolean }) {
  return <Pressable accessibilityRole="button" accessibilityLabel={title} disabled={disabled || busy} onPress={onPress}
    style={({ pressed }) => [ui.action, secondary && ui.secondary, (disabled || busy) && { opacity: 0.5 }, pressed && { opacity: 0.75 }]}>
    {busy ? <ActivityIndicator color={secondary ? palette.primary : '#fff'} /> : <Text style={[ui.actionText, secondary && { color: palette.primary }]}>{title}</Text>}
  </Pressable>;
}
export function Field({ label, ...props }: TextInputProps & { label: string }) {
  return <View style={{ gap: 7, marginVertical: 8 }}><Text style={ui.label}>{label}</Text>
    <TextInput accessibilityLabel={label} placeholderTextColor="#7b8e88" {...props} style={[ui.input, props.multiline && { minHeight: 100, textAlignVertical: 'top' }, props.style]} />
  </View>;
}
export function Banner({ text, error = false }: { text: string; error?: boolean }) {
  return <Text accessibilityRole={error ? 'alert' : undefined} style={[ui.banner, error && { backgroundColor: '#fff0f0', color: palette.danger }]}>{text}</Text>;
}
export const ui = StyleSheet.create({
  page: { flex: 1, backgroundColor: palette.background }, content: { padding: 16, paddingBottom: 28, gap: 12 },
  card: { backgroundColor: '#fff', padding: 16, borderWidth: 1, borderColor: palette.line, borderRadius: 18, gap: 10 },
  title: { fontSize: 25, fontWeight: '800', color: palette.ink, lineHeight: 35 }, subtitle: { fontSize: 15, lineHeight: 24, color: palette.muted },
  label: { color: palette.ink, fontWeight: '600', fontSize: 15 }, input: { backgroundColor: '#fff', borderWidth: 1, borderColor: palette.line, padding: 13, borderRadius: 12, fontSize: 16, color: palette.ink, minHeight: 48 },
  action: { minHeight: 48, borderRadius: 13, backgroundColor: palette.primary, paddingHorizontal: 16, paddingVertical: 13, alignItems: 'center', justifyContent: 'center' },
  actionText: { color: '#fff', fontSize: 15, fontWeight: '700', textAlign: 'center', lineHeight: 23 },
  secondary: { backgroundColor: '#e4f2ed', borderWidth: 1, borderColor: palette.line },
  banner: { backgroundColor: '#e7f3ed', borderRadius: 12, padding: 12, color: '#285b4d', fontSize: 13, lineHeight: 21 },
  row: { flexDirection: 'row', flexWrap: 'wrap', gap: 8, alignItems: 'center' },
});
