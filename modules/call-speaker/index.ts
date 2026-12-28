import { NativeModule, requireNativeModule } from 'expo';

export type SpeechUsage = 'alarm' | 'media' | 'voice';

export type SessionSnapshot = {
  log: string[];
};

type CallSpeakerEvents = {
  onChange: (snapshot: SessionSnapshot) => void;
};

declare class CallSpeakerModule extends NativeModule<CallSpeakerEvents> {
  startCall(number: string, text: string, usage: SpeechUsage, autoSpeaker: boolean): Promise<void>;
  speakNow(text: string, usage: SpeechUsage): Promise<void>;
  stopSpeaking(): Promise<void>;
  getSnapshot(): SessionSnapshot;
}

export default requireNativeModule<CallSpeakerModule>('CallSpeaker');
