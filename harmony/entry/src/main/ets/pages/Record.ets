import { router } from '@kit.ArkUI';
import abilityAccessCtrl, { Context as AtContext, PermissionRequestResult } from '@ohos.abilityAccessCtrl';
import { Storage } from '../services/Storage';
import { AudioRecorderService } from '../services/Recorder';
import { makeId, type VoiceEntry } from '../models/VoiceEntry';
import { bg, text, textSec, card, cardBorder, field } from '../constants/Theme';
import { AppContextHolder } from '../services/AppContextHolder';
import { appTheme, ThemeState } from '../services/ThemeState';

@Entry
@Component
export struct RecordPage {
  @State private name: string = '';
  @State private transcript: string = '';
  @State private isRecording: boolean = false;
  @State private startedAt: number = 0;
  @State private elapsedMs: number = 0;
  @State private errorMsg: string = '';
  @State theme: ThemeState = appTheme;

  private recorder = new AudioRecorderService();
  private timer: number | null = null;

  aboutToAppear(): void {
    this.loadPrefs();
  }

  async loadPrefs(): Promise<void> {
    await this.theme.load();
  }

  startRecording(): void {
    if (this.isRecording) return;
    const ctx = AppContextHolder.current();
    const filePath = `${ctx.filesDir}/recordings/ref_${Date.now()}.aac`;
    interface AtManagerLike {
      requestPermissionsFromUser: (c: AtContext, p: Array<string>) => Promise<PermissionRequestResult>;
    }
    const atManager = abilityAccessCtrl.createAtManager() as AtManagerLike;
    atManager.requestPermissionsFromUser(ctx as AtContext, ['ohos.permission.MICROPHONE']).then((result: PermissionRequestResult) => {
      if (result.authResults.length && result.authResults[0] !== 0) {
        this.errorMsg = this.theme.t('需要麦克风权限', 'Microphone permission required');
        return;
      }
      this.beginRecord(filePath);
    }).catch(() => {
      this.errorMsg = this.theme.t('权限请求失败', 'Permission request failed');
    });
  }

  beginRecord(filePath: string): void {
    this.recorder.setCallbacks({
      onStart: () => {
        this.isRecording = true;
        this.startedAt = Date.now();
        this.elapsedMs = 0;
        this.startTicker();
      },
      onStop: () => {
        this.isRecording = false;
        this.stopTicker();
      },
      onError: (msg: string) => {
        this.isRecording = false;
        this.errorMsg = msg;
        this.stopTicker();
      }
    });
    this.recorder.start(filePath).catch((e: Error) => {
      this.isRecording = false;
      this.errorMsg = (e as Error)?.message ?? this.theme.t('录音失败', 'Recording failed');
      this.stopTicker();
    });
  }

  stopRecording(): void {
    if (!this.isRecording) return;
    this.recorder.stop().then((finalPath) => {
      this.isRecording = false;
      this.stopTicker();
      // save entry
      const ctx = AppContextHolder.current();
      const entry: VoiceEntry = {
        id: makeId(),
        name: this.name.trim() || this.theme.t('未命名录音', 'Untitled recording'),
        category: 'reference',
        transcript: this.transcript.trim(),
        filePath: finalPath,
        sampleRate: 44100,
        durationMs: Date.now() - this.startedAt,
        createdAt: Date.now(),
        speed: 1.0
      };
      Storage.add(ctx, entry).then(() => {
        router.back();
      }).catch((_e: Error) => {
        this.errorMsg = this.theme.t('保存失败', 'Save failed');
      });
    }).catch((_e: Error) => {
      this.errorMsg = this.theme.t('停止录音失败', 'Stop failed');
    });
  }

  private startTicker(): void {
    this.timer = setInterval(() => {
      this.elapsedMs = Date.now() - this.startedAt;
    }, 200);
  }

  private stopTicker(): void {
    if (this.timer) { clearInterval(this.timer); }
    this.timer = null;
  }

  aboutToDisappear(): void {
    this.stopTicker();
    if (this.isRecording) this.recorder.release();
  }

  fmt(ms: number): string {
    const s = Math.floor(ms / 1000);
    const m = Math.floor(s / 60);
    return `${m}:${(s % 60).toString().padStart(2, '0')}`;
  }

  build() {
    Column({ space: 16 }) {
        Row() {
          Text(this.theme.t('录音', 'Record')).fontSize(22).fontWeight(FontWeight.Bold).fontColor(text(this.theme.isDark)).layoutWeight(1)
          Button('✕').onClick(() => { router.back(); }).backgroundColor('transparent').fontColor(text(this.theme.isDark))
        }.width('100%').padding({ left: 16, right: 16, top: 24 })

        TextInput({ placeholder: this.theme.t('录音名称 *', 'Recording name *') })
          .onChange((value: string) => { this.name = value; })
          .width('100%').height(48).backgroundColor(field(this.theme.isDark)).borderRadius(12)
          .fontColor(text(this.theme.isDark)).placeholderColor(textSec(this.theme.isDark)).padding(8)

        TextInput({ placeholder: this.theme.t('录音转录（必填）', 'Transcript (required)') })
          .onChange((value: string) => { this.transcript = value; })
          .width('100%').height(110).backgroundColor(field(this.theme.isDark)).borderRadius(12)
          .fontColor(text(this.theme.isDark)).placeholderColor(textSec(this.theme.isDark)).padding(8)
          .maxLines(5).textAlign(TextAlign.Start)

        Column({ space: 8 }) {
          Text(this.fmt(this.elapsedMs)).fontSize(40).fontColor(text(this.theme.isDark)).fontWeight(FontWeight.Bold)
          if (this.errorMsg) {
            Text(this.errorMsg).fontSize(12).fontColor('#FF6B6B')
          }
        }.width('100%').padding(8).margin({ top: 12 })

        Row() {
          Button(this.isRecording ? this.theme.t('停止', 'Stop') : this.theme.t('开始录音', 'Start recording')).onClick(() => {
            if (this.isRecording) this.stopRecording();
            else this.startRecording();
          })
          .backgroundColor(this.isRecording ? '#FF5252' : '#7C4DFF')
          .width('100%').height(44).borderRadius(22).fontColor('#FFFFFF').fontWeight(FontWeight.Bold)
        }.width('100%').padding({ left: 24, right: 24 })

      }
      .width('100%').height('100%').justifyContent(FlexAlign.Start).padding({ left: 16, right: 16 })
      .backgroundColor(bg(this.theme.isDark))
  }
}
