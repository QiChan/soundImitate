# OmniVoice native runtime (libvs_omni.so)

On-device text-to-speech for SoundImitate, built from the pinned upstream source
of [ServeurpersoCom/omnivoice.cpp](https://github.com/ServeurpersoCom/omnivoice.cpp)
(see `build.sh` for the exact commit).

## Licence (important)

- OmniVoice engine source (`omnivoice.cpp` + ggml): MIT
- Model weights (`Serveurperso/OmniVoice-GGUF`): **CC-BY-NC-4.0 — NonCommercial**
  and, where used, the audio tokenizer / Llama 3 terms. Do NOT ship in a commercial app
  without re-checking all component terms.

## Building

Requires: Android SDK 36, NDK 27.1.12297006, CMake + Ninja (or system Make-based build).

```sh
ANDROID_HOME=~/Library/Android/sdk bash native/omnivoice/build.sh
```

Output: `app/src/main/jniLibs/{arm64-v8a,x86_64}/libvs_omni.so` (+ `libc++_shared.so`).

The build does **not** download model weights. Models are fetched at runtime by
`core/local/.../ModelDownloader.kt` into the app's external files dir. The pack
`omnivoice-base-Q4_K_M.gguf` (~650 MB) is required on-device.

## JNI API

`com.soundimitate.local.NativeBridge` (Kotlin) declares:

- `cloneAudio(model, codec, text, referenceText, reference: FloatArray, control: NativeControl): FloatArray?`
- `designAudio(model, codec, text, instruction, seed, control: NativeControl): FloatArray?`

Reference audio must be 24 kHz mono floats, 1..720000 samples, and the reference
transcript must be non-blank. The engine returns 24 kHz mono floats (0 <= samples <= 1).
