# HoldSOS

HoldSOS will show your location and open a call to 911 with as few steps as possible. The full plan is in [EMERGENCY_CALL_SPEC.md](EMERGENCY_CALL_SPEC.md) (Vietnamese).

**Status: Phase 0, Android only.** This is a technical test app, not an emergency app. It cannot open 911 or any other emergency number.

## What Phase 0 does

1. You type the number of someone you know.
2. The app starts a foreground service and opens the Phone app with that number. You press the call button yourself.
3. Six seconds after the phone enters a call, the app reads a fixed test sentence aloud. It repeats after 12 seconds of silence, up to 4 times.
4. A notification has buttons to read now and to stop. Reading ends when the call ends.

Timings are in `modules/call-speaker/android/src/main/java/expo/modules/callspeaker/SpeakerConfig.kt`.

The test steps and the results table are in [docs/phase-0-test.md](docs/phase-0-test.md).

## Safety

Emergency numbers are rejected twice, in `src/safety/practiceNumber.ts` and again in `PhoneGuard.kt`. Both have unit tests. There is no build setting that turns this off.

## Build

You need Node.js, JDK 17 and the Android SDK. On Windows, use a short folder path without spaces.

```
npm ci
npm test
npm run typecheck
npx expo prebuild --platform android
cd android
./gradlew :call-speaker:testDebugUnitTest
./gradlew assembleRelease -PreactNativeArchitectures=arm64-v8a
```

The release APK is signed with the public debug key, so it is for testing only.
