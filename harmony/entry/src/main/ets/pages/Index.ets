import { router } from '@kit.ArkUI';
import { Context } from '@kit.AbilityKit';
import { Storage } from '../services/Storage';
import { AppContextHolder } from '../services/AppContextHolder';
import type { VoiceEntry } from '../models/VoiceEntry';
import { bg, text, textSec, card } from '../constants/Theme';

@Entry
@Component
export struct Index {
  @State private voices: VoiceEntry[] = [];
  @State private query: string = '';
  @State private category: 'reference' | 'cloned' = 'reference';
  @State private isDark: boolean = true;
  @State private loaded: boolean = false;

  aboutToAppear(): void {
    this.refresh();
  }

  async refresh(): Promise<void> {
    this.voices = await Storage.load(this.ctx());
    this.loaded = true;
  }

  ctx(): Context {
    return AppContextHolder.current();
  }

  filtered(): VoiceEntry[] {
    const q = this.query.trim().toLowerCase();
    return this.voices
      .filter((v) => v.category === this.category)
      .filter((v) => !q || v.name.toLowerCase().includes(q) || v.transcript.toLowerCase().includes(q));
  }

  private deleteVoice(v: VoiceEntry): void {
    Storage.deleteFile(this.ctx(), v);
    Storage.remove(this.ctx(), v.id).then(() => this.refresh());
  }

  openSettings(): void {
    router.push({ url: 'pages/Settings' });
  }

  openRecord(): void {
    router.push({ url: 'pages/Record' });
  }

  build() {
    Stack() {
      Column({ space: 12 }) {
        Row() {
          Column() {
            Text(this.category === 'reference' ? '我的声音' : '克隆的声音')
              .fontSize(20).fontWeight(FontWeight.Bold)
              .fontColor(text(this.isDark))
            Text(this.category === 'reference' ? '我的录音' : '克隆出来的声音')
              .fontSize(11)
              .fontColor(textSec(this.isDark))
          }.alignItems(HorizontalAlign.Start)
          Button('⚙')
            .backgroundColor(card(this.isDark))
            .borderRadius(10)
            .width(40).height(40)
            .fontColor(text(this.isDark))
            .onClick(() => { this.openSettings(); })
        }
        .width('100%').padding({ left: 16, right: 16, top: 24, bottom: 4 })
        .justifyContent(FlexAlign.SpaceBetween)

        Row({ space: 8 }) {
          Button('我的声音')
            .backgroundColor(this.category === 'reference' ? '#7C4DFF' : card(this.isDark))
            .fontColor(this.category === 'reference' ? '#FFFFFF' : text(this.isDark))
            .borderRadius(14).height(32)
            .onClick(() => { if (this.category !== 'reference') this.category = 'reference'; })
          Button('克隆的声音')
            .backgroundColor(this.category === 'cloned' ? '#7C4DFF' : card(this.isDark))
            .fontColor(this.category === 'cloned' ? '#FFFFFF' : text(this.isDark))
            .borderRadius(14).height(32)
            .onClick(() => { if (this.category !== 'cloned') this.category = 'cloned'; })
        }.width('100%').justifyContent(FlexAlign.Center)

        TextInput({ placeholder: '搜索' })
          .type(InputType.Normal)
          .width('100%')
          .height(44)
          .backgroundColor(card(this.isDark))
          .borderRadius(12)
          .fontColor(text(this.isDark))
          .placeholderColor(textSec(this.isDark))
          .padding(8)
          .onChange((value: string) => { this.query = value; })

        Scroll() {
          Column({ space: 10 }) {
            if (!this.loaded) {
              Text('加载中…').fontColor(textSec(this.isDark)).fontSize(14).padding({ top: 48 })
            } else if (this.filtered().length === 0) {
              Column({ space: 6 }) {
                Text(this.category === 'reference' ? '还没有录音' : '还没有克隆声音')
                  .fontSize(18).fontColor(text(this.isDark)).fontWeight(FontWeight.Bold)
                Text(this.category === 'reference' ? '点击 + 克隆一个声音' : '去录音开始克隆')
                  .fontSize(12).fontColor(textSec(this.isDark))
              }.width('100%').padding({ top: 64 })
            } else {
              ForEach(this.filtered(), (v: VoiceEntry) => {
                Row() {
                  Column({ space: 2 }) {
                    Text(v.name).fontSize(16).fontWeight(FontWeight.Medium).fontColor(text(this.isDark))
                    Text(this.fmtDuration(v.durationMs) + ' · ' + v.sampleRate + ' Hz')
                      .fontSize(11).fontColor(textSec(this.isDark))
                  }.alignItems(HorizontalAlign.Start).flexGrow(1)
                  Button('✕')
                    .backgroundColor('transparent').fontColor(textSec(this.isDark))
                    .onClick(() => { this.deleteVoice(v); })
                }
                .width('100%')
                .padding(12)
                .backgroundColor(card(this.isDark))
                .borderRadius(14)
              }, (v: VoiceEntry) => v.id)
            }
          }.padding({ left: 16, right: 16, top: 12, bottom: 100 })
        }.layoutWeight(1)
      }
      .width('100%').height('100%')

      Button('+')
        .position({ x: 8, y: 8 })
        .animation({ duration: 200 })
        .fontSize(28).fontColor('#FFFFFF')
        .width(56).height(56).borderRadius(28)
        .backgroundColor('#7C4DFF')
        .margin({ right: 24, bottom: 32 })
        .onClick(() => { this.openRecord(); })
    }
    .backgroundColor(bg(this.isDark))
  }

  fmtDuration(ms: number): string {
    const s = Math.floor(ms / 1000);
    const m = Math.floor(s / 60);
    const sec = s % 60;
    return `${m}:${sec.toString().padStart(2, '0')}`;
  }
}
