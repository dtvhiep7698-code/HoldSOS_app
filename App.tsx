import { useEffect, useState } from 'react';
import {
  PermissionsAndroid,
  Platform,
  Pressable,
  ScrollView,
  Share,
  StatusBar as NativeStatusBar,
  StyleSheet,
  Switch,
  Text,
  TextInput,
  View,
} from 'react-native';
import { StatusBar } from 'expo-status-bar';
import CallSpeaker, { type SessionSnapshot, type SpeechUsage } from './modules/call-speaker';
import { TEST_SPEECH } from './src/config';
import { vi } from './src/i18n/vi';
import { isPracticeNumber, resolvePracticeNumber } from './src/safety/practiceNumber';

const USAGES: { value: SpeechUsage; label: string }[] = [
  { value: 'alarm', label: vi.usageAlarm },
  { value: 'media', label: vi.usageMedia },
  { value: 'voice', label: vi.usageVoice },
];

export default function App() {
  const [number, setNumber] = useState('');
  const [usage, setUsage] = useState<SpeechUsage>('alarm');
  const [autoSpeaker, setAutoSpeaker] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [session, setSession] = useState<SessionSnapshot>(() => CallSpeaker.getSnapshot());

  useEffect(() => {
    const subscription = CallSpeaker.addListener('onChange', setSession);
    if (Platform.OS === 'android' && Number(Platform.Version) >= 33) {
      PermissionsAndroid.request(PermissionsAndroid.PERMISSIONS.POST_NOTIFICATIONS).catch(() => undefined);
    }
    return () => subscription.remove();
  }, []);

  const valid = isPracticeNumber(number);

  const run = async (action: () => Promise<void>, message: string) => {
    setError(null);
    try {
      await action();
    } catch (cause) {
      setError(`${message}: ${cause instanceof Error ? cause.message : String(cause)}`);
    }
  };

  const call = () =>
    run(
      async () => CallSpeaker.startCall(resolvePracticeNumber(number), TEST_SPEECH, usage, autoSpeaker),
      vi.callFailed,
    );

  return (
    <View style={styles.screen}>
      <StatusBar style="light" />
      <ScrollView contentContainerStyle={styles.content} keyboardShouldPersistTaps="handled">
        <Text style={styles.title}>{vi.title}</Text>
        <Text style={styles.hint}>{vi.safety}</Text>

        <Text style={styles.label}>{vi.numberLabel}</Text>
        <TextInput
          style={styles.input}
          value={number}
          onChangeText={setNumber}
          placeholder={vi.numberPlaceholder}
          placeholderTextColor="#5B6B7D"
          keyboardType="phone-pad"
          accessibilityLabel={vi.numberLabel}
        />
        {number.length > 0 && !valid && <Text style={styles.error}>{vi.numberRejected}</Text>}

        <Text style={styles.label}>{vi.usageLabel}</Text>
        <View style={styles.row}>
          {USAGES.map((item) => (
            <Pressable
              key={item.value}
              onPress={() => setUsage(item.value)}
              accessibilityRole="radio"
              accessibilityState={{ checked: usage === item.value }}
              style={[styles.option, usage === item.value && styles.optionSelected]}
            >
              <Text style={[styles.optionText, usage === item.value && styles.optionTextSelected]}>
                {item.label}
              </Text>
            </Pressable>
          ))}
        </View>

        <View style={styles.switchRow}>
          <Text style={styles.body}>{vi.autoSpeaker}</Text>
          <Switch
            value={autoSpeaker}
            onValueChange={setAutoSpeaker}
            accessibilityLabel={vi.autoSpeaker}
          />
        </View>

        <Pressable
          onPress={call}
          disabled={!valid}
          accessibilityRole="button"
          accessibilityState={{ disabled: !valid }}
          style={[styles.call, !valid && styles.disabled]}
        >
          <Text style={styles.callText}>{vi.call}</Text>
        </Pressable>

        <View style={styles.row}>
          <Pressable
            onPress={() => run(() => CallSpeaker.speakNow(TEST_SPEECH, usage), vi.speakFailed)}
            accessibilityRole="button"
            style={styles.option}
          >
            <Text style={styles.optionText}>{vi.speak}</Text>
          </Pressable>
          <Pressable
            onPress={() => run(() => CallSpeaker.stopSpeaking(), vi.speakFailed)}
            accessibilityRole="button"
            style={styles.option}
          >
            <Text style={styles.optionText}>{vi.stop}</Text>
          </Pressable>
        </View>

        {error && <Text style={styles.error}>{error}</Text>}

        <Text style={styles.label}>{vi.logTitle}</Text>
        <Text selectable style={styles.log}>
          {session.log.length > 0 ? session.log.join('\n') : vi.logEmpty}
        </Text>
        <Pressable
          onPress={() => Share.share({ message: session.log.join('\n') }).catch(() => undefined)}
          disabled={session.log.length === 0}
          accessibilityRole="button"
          style={[styles.option, session.log.length === 0 && styles.disabled]}
        >
          <Text style={styles.optionText}>{vi.shareLog}</Text>
        </Pressable>
      </ScrollView>
    </View>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: '#010204' },
  content: {
    padding: 20,
    paddingTop: (NativeStatusBar.currentHeight ?? 24) + 16,
    paddingBottom: 64,
    gap: 12,
  },
  title: { color: '#00C2FF', fontSize: 24, fontWeight: '700' },
  hint: { color: '#D6E2F0', fontSize: 14 },
  label: { color: '#D6E2F0', fontSize: 14, marginTop: 8 },
  body: { color: '#FFFFFF', fontSize: 16, flexShrink: 1 },
  input: {
    minHeight: 56,
    borderWidth: 1,
    borderColor: '#00C2FF',
    color: '#FFFFFF',
    fontSize: 22,
    paddingHorizontal: 16,
  },
  row: { flexDirection: 'row', gap: 8 },
  switchRow: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 12 },
  option: {
    flexGrow: 1,
    minHeight: 48,
    alignItems: 'center',
    justifyContent: 'center',
    paddingHorizontal: 12,
    borderWidth: 1,
    borderColor: '#1C4A66',
    backgroundColor: '#030B14',
  },
  optionSelected: { backgroundColor: '#00C2FF', borderColor: '#00C2FF' },
  optionText: { color: '#FFFFFF', fontSize: 16, fontWeight: '600' },
  optionTextSelected: { color: '#010204' },
  call: { minHeight: 72, alignItems: 'center', justifyContent: 'center', backgroundColor: '#00C2FF' },
  callText: { color: '#010204', fontSize: 24, fontWeight: '700' },
  disabled: { opacity: 0.35 },
  error: { color: '#FF4560', fontSize: 15 },
  log: { color: '#D6E2F0', fontSize: 12, fontFamily: 'monospace' },
});
