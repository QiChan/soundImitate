# SoundImitate

Offline voice cloning and text-to-speech (TTS) for Android, built on the
native **OmniVoice** engine (C++/ggml, via JNI). All synthesis runs on-device —
no network access is required after the model is downloaded once.

## Features

- **Voice cloning** from microphone recordings (wav), fully offline
- **Real-time PCM playback** of cloned output
- **Voice design + TTS** via the bundled native engine
- **Voice management**: recordings vs clones, list filtering
- **Light/Dark themes**, Chinese (default) and English UI
- **Model download flow** with CC-BY-NC-4.0 licence acceptance
- **Sample-step control** (16/24/32) and quality options in Settings

## Screenshots / 截图

<p align="center">
  <img src="screenshots/01-recordings.jpg" width="31%" alt="Recordings list">
  <img src="screenshots/02-clones.jpg" width="31%" alt="Cloned voices list">
  <img src="screenshots/03-record.jpg" width="31%" alt="Record voice">
</p>

<p align="center">
  <img src="screenshots/04-clone-step1.jpg" width="31%" alt="Clone step 1">
  <img src="screenshots/05-clone-step2.jpg" width="31%" alt="Clone step 2 (synthesis)">
  <img src="screenshots/06-settings-dark.jpg" width="31%" alt="Settings (dark)">
</p>

<p align="center">
  <img src="screenshots/07-settings-light.jpg" width="48%" alt="Settings (light)">
</p>

<table>
  <tr>
    <td align="center"><b>Recordings</b><br/>录音列表</td>
    <td align="center"><b>Cloned voices</b><br/>克隆音频列表</td>
    <td align="center"><b>Record</b><br/>录音</td>
  </tr>
  <tr>
    <td align="center"><b>Clone step 1</b><br/>选择参考声音、命名</td>
    <td align="center"><b>Clone step 2</b><br/>合成进度</td>
    <td align="center"><b>Settings (dark)</b><br/>设置</td>
  </tr>
</table>

## Tech Stack

- **Kotlin** + **Jetpack Compose** + **Material 3**
- **MVVM** + **Clean Architecture** (features / core / app modules)
- **JSON persistence** (`JsonVoiceProfileDao`) for voices and audio jobs
- **Jetpack Navigation Compose** for routing
- **Native engine**: OmniVoice (ggml) built by NDK in `native/omnivoice/`
- **Async**: Kotlin Coroutines & Flow
- **Media**: Android `AudioRecord`/`AudioTrack` + `MediaPlayer`

## Project Structure

```
├── app/                        # Main application module
│   └── src/main/jniLibs/       # Native .so (arm64-v8a, x86_64), committed
├── core/
│   ├── data/                  # Models, JSON DAO, repositories, preferences
│   ├── designsystem/          # Glassmorphism theme (light/dark), components
│   ├── local/                 # OmniVoice engine binding, audio utils, downloader
│   ├── ui/                    # Locale helper
│   └── viewmodel/             # ViewModels + ViewModelFactory
├── features/
│   ├── voices/                # Voice list + FAB + category dropdown
│   ├── record/                # Microphone recording (transcript required)
│   ├── clone/                 # 3-step synthesis flow + success screen
│   ├── settings/              # Language, theme, steps, model download
│   ├── editor/                # (placeholder)
│   ├── player/                # (placeholder)
│   └── navigation/            # NavHost + viewModel factory provider
└── native/
    └── omnivoice/             # OmniVoice C++/ggml source, JNI layer
```
## Getting Started

### Prerequisites

- Android Studio or command-line Gradle (JDK 17 recommended)
- Android SDK (API 26+)
- **For native builds**: NDK 27.1.12297006 (r27b layout) + CMake 3.22.1+
  (the repo's `build.sh` falls back to the system CMake when needed)

### Build

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
./gradlew assembleDebug
# → app/build/outputs/apk/debug/app-debug.apk
```

### Build the native engine (optional — .so files are committed)

```bash
cd native/omnivoice
./build.sh   # fetches OmniVoice pins, builds arm64-v8a + x86_64, copies .so
```

### First-run flow

1. Install the APK
2. Open **Settings** → accept **CC-BY-NC-4.0** licence → **Download model**
   (~650 MB, from HuggingFace or `hf-mirror.com`)
3. **Record** → enter name + transcript (required) → save
4. **Synthesize**: pick reference + write text → Done

## License

- Source code: **MIT** (see LICENSE)
- Native engine (ServeurpersoCom/omnivoice.cpp): **MIT**
- ggml: **MIT**
- Model weights (runtime download): **CC-BY-NC-4.0** — **non-commercial
  use only**. The app must not be used for commercial purposes with these
  weights. Attribution required.

## Roadmap

- [x] Voice recording with transcript (required)
- [x] Native OmniVoice engine via JNI (arm64-v8a + x86_64)
- [x] 4-step synthesis flow (record → name → synthesize → success)
- [x] Light/Dark themes + Chinese/English UI (default zh)
- [x] Historical recordings persisted via JSON DAO
- [x] Model download flow with licence acceptance
- [ ] Live streaming / real-time voice output
- [ ] Hilt dependency injection
- [ ] Unit tests for ViewModel logic
