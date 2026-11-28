import { router } from '@kit.ArkUI';
import { Storage } from '../services/Storage';
import { AppContextHolder } from '../services/AppContextHolder';
import { AudioRecorderService } from '../services/Recorder';
import { makeId, type VoiceEntry } from '../models/VoiceEntry';
import { bg, text, textSec, card, cardBorder, field } from '../constants/Theme';

@Entry
@Component
export struct RecordPage {
  @State private name: string = '';
  @State private transcript: string = '';
  @State private isRecording: boolean = false;
  @State private startedAt: number = 0;
  @State private elapsedMs: number = 0;
  @State private errorMsg: string = '';
  @State private isDark: boolean = true;

  private recorder = new AudioRecorderService();
  private timer: number | null = null;

  startRecording(): void {
    if (this.isRecording) return;
    const ctx = AppContextHolder.current() as any;
    const filePath = `${ctx.filesDir}/recordings/ref_${Date.now()}.aac`;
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
    this.recorder.start(filePath).catch((e) => {
      this.isRecording = false;
      this.errorMsg = e && e.message ? e.message : JSON.stringify(e);
      this.stopTicker();
    });
  }

  stopRecording(): void {
    if (!this.isRecording) return;
    this.recorder.stop().then((finalPath) => {
      this.isRecording = false;
      this.stopTicker();
      // save entry
      const ctx = AppContextHolder.current() as any;
      const entry: VoiceEntry = {
        id: makeId(),
        name: this.name.trim() || '未命名录音',
        category: 'reference',
        transcript: this.transcript.trim(),
        filePath: finalPath,
        sampleRate: 44100,
        durationMs: Date.now() - this.startedAt,
        createdAt: Date.now(),
        speed: 1.0
      };
      Storage.add(ctx, entry).then(() => {
        router.pop().catch(() => {});
      }).catch((e) => {
        this.errorMsg = '保存失败';
      });
    }).catch((e) => {
      this.errorMsg = '停止录音失败';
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
    if (this.isRecording) this.recorder.release?.();
  }

  fmt(ms: number): string {
    const s = Math.floor(ms / 1000);
    const m = Math.floor(s / 60);
    return `${m}:${(s % 60).toString().padStart(2, '0')}`;
  }

  build() {
    Stack() {
      Column({ space: 16 }) {
        Row() {
          Text('录音').fontSize(22).fontWeight(FontWeight.Bold).fontColor(text(this.isDark))
          Spacer()
          Button('✕') { router.pop().catch(() => {}); }.backgroundColor('transparent').fontColor(text(this.isDark))
        }.width('100%').padding({ left: 16, right: 16, top: 24 })

        TextInput({ text: this.name, placeholder: '录音名称 *' }) {
          this.name = $event.value;
        }
        .width('100%').height(48).backgroundColor(field(this.isDark)).borderRadius(12)
        .fontColor(text(this.isDark)).placeholderColor(textSec(this.isDark)).padding(8)

        TextInput({ text: this.transcript, placeholder: '录音转录（必填）', type: InputType.Normal }) {
          this.transcript = $event.value;
        }
        .width('100%').height(110).backgroundColor(field(this.isDark)).borderRadius(12)
        .fontColor(text(this.isDark)).placeholderColor(textSec(this.isDark)).padding(8)
        .maxLines(5).textAlign(TextAlign.Start)

        Column({ space: 8 }) {
          Text(this.fmt(this.elapsedMs)).fontSize(40).fontColor(text(this.isDark)).fontWeight(FontWeight.Bold)
          if (this.errorMsg) {
            Text(this.errorMsg).fontSize(12).fontColor('#FF6B6B')
          }
        }.width('100%').padding(8).margin({ top: 12 })

        Row() {
          Button(this.isRecording ? '停止' : '开始录音') {
            if (this.isRecording) this.stopRecording();
            else this.startRecording();
          }
          .backgroundColor(this.isRecording ? '#FF5252' : '#7C4DFF')
          .width('100%').height(44).borderRadius(22).fontColor('#FFFFFF').fontWeight(FontWeight.Bold)
        }.width('100%').padding({ left: 24, right: 24 })

        Spacer()
      }
      .width('100%').height('100%').justifyContent(FlexAlign.Start).padding({ left: 16, right: 16 })
    }.backgroundColor(bg(this.isDark))
  }
}
