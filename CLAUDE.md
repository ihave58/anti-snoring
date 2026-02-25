# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build Commands

Gradle requires Java 17. Set `JAVA_HOME` before running any Gradle command:

```bash
export JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.18/libexec/openjdk.jdk/Contents/Home
```

```bash
# Build debug APK
./gradlew assembleDebug

# Run all unit tests
./gradlew test

# Run a single test class
./gradlew test --tests "com.ady.antisnoring.audio.FftProcessorTest"

# Run a single test method
./gradlew test --tests "com.ady.antisnoring.audio.FftProcessorTest.zero input produces all zero magnitudes"

# Clean build
./gradlew clean assembleDebug
```

## Architecture

**MVVM + Foreground Service** pattern:

- `MainActivity` hosts the Navigation Component's `NavHostFragment`. There is only one activity.
- Navigation goes `MainFragment → DetailFragment` with SafeArgs passing `recordingId: Long`.
- `AudioRecordingService` (foreground, `foregroundServiceType="microphone"`) owns `AudioRecorder` exclusively. It exposes `RecordingState` (IDLE/RECORDING/PAUSED) via its binder.
- `MainFragment` binds to the service via `RecordingServiceConnection` to read state, and sends `Intent` actions (`ACTION_START/PAUSE/RESUME/STOP`) to control recording.
- On `ACTION_STOP`, the service writes the `Recording` entity to Room via `RecordingRepository` on `Dispatchers.IO`.

**Recording flow:**
1. `MainFragment` sends `startForegroundService(ACTION_START)` → service creates a WAV file via `FileUtil.createWavFile()` and calls `AudioRecorder.start(file)`.
2. `AudioRecorder` runs a loop on a background thread reading from `AudioRecord` and writing PCM chunks to `WavWriter`.
3. Pause = `isPaused` flag set; the record loop continues reading but discards samples (drain to avoid buffer overflow). Duration accumulation stops.
4. Stop = thread joins, `AudioRecord` stopped, `WavWriter.close()` patches the WAV header via `FileChannel.seek()`.

**Detail screen:**
- `DetailViewModel.load(id)` fetches the recording from Room, then reads up to 64K PCM samples from the WAV file (skipping the 44-byte header) and computes FFT via `FftProcessor.process()`.
- FFT result is posted to `fftData: LiveData<FloatArray>` which `SpectrumView` renders as a bar graph.
- Playback uses `MediaPlayer` with `FileInputStream.fd` as data source.

## Build Configuration Notes (AGP 9.x)

- AGP 9.0.1 includes Kotlin support built-in — do **not** add `kotlin-android` plugin manually.
- Use **KSP** (`com.google.devtools.ksp`) for annotation processing, not KAPT.
- `android.disallowKotlinSourceSets=false` in `gradle.properties` is required for KSP to work.
- `compileOptions` and `kotlin { jvmToolchain }` must both target Java 17.
- SafeArgs plugin version must be ≥ 2.9.x to be compatible with AGP 9.x.

## Key Files

| File | Purpose |
|------|---------|
| `audio/AudioRecorder.kt` | Wraps `AudioRecord`; thread-safe start/pause/resume/stop with atomic flags |
| `audio/WavWriter.kt` | Writes PCM to WAV; patches header on close via `FileChannel.seek()` |
| `audio/FftProcessor.kt` | Pure-Kotlin Cooley-Tukey FFT with Hann window; returns N/2 magnitude bins |
| `service/AudioRecordingService.kt` | Foreground service owning the recorder; persists metadata to Room on stop |
| `ui/widget/SpectrumView.kt` | Custom `View` rendering FFT magnitude bars |
| `data/db/AppDatabase.kt` | Room singleton with `Recording` entity and `RecordingDao` |

## Testing

Unit tests live in `app/src/test/`. They cover `FftProcessor`, `WavWriter`, `RecordingRepository` (with Mockito mocks), and `FormatUtil`. No Android framework mocking needed — all test targets are pure Kotlin or use constructor-injected dependencies.

Audio files are stored in `getExternalFilesDir(null)` — no `READ_EXTERNAL_STORAGE` permission needed on API 29+.
