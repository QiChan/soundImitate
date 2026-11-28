# SoundImitate — HarmonyOS Port

Android 版 SoundImitate（Kotlin + Compose）的 HarmonyOS NEXT（Stage model, API 26）移植版本。

**构建状态**：`hvigor assembleApp` 编译通过（未签名）。

## 源文件
- `harmony/entry/src/main/ets/`：ArkTS 源码
  - `EntryAbility.ets` — UIAbility 入口
  - `pages/` — Index（声音库）/ Record（录音）/ Clone（克隆）/ Settings（设置）
  - `services/` — Storage（本地 JSON 持久化）/ Recorder（AVRecorder）/ Synthesizer（占位合成）/ I18n（中英文）/ WavWriter / AppContextHolder
  - `constants/Theme.ets` — 紫色主题
  - `models/VoiceEntry.ets` — 数据模型

## 已知限制（未实现）
- **录音**：AVRecorder 链路已搭建但未在真机验证
- **合成**：Synthesizer 是占位的确定性正弦波，**不是真实 OmniVoice 推理**。HarmonyOS 上需要移植原生 C++ 引擎（libvs_omni）和 GGUF 模型，尚未实现
- **无签名**：未配置 signingConfigs，产物为 unsigned .app，需签名后方可发布

## 构建命令
```bash
cd harmony
/Applications/DevEco-Studio.app/Contents/tools/hvigor/hvigor/bin/hvigor.js --no-daemon assembleApp
```
产物：`entry/build/default/outputs/default/app/entry-default.hap`
