import { router } from '@kit.ArkUI';
import { Context } from '@kit.AbilityKit';
import { Storage } from '../services/Storage';
import { AudioPlayerService } from '../services/Player';
import { AppContextHolder } from '../services/AppContextHolder';
import { appTheme, ThemeState } from '../services/ThemeState';
import type { VoiceEntry } from '../models/VoiceEntry';
import { bg, text, textSec, card } from '../constants/Theme';

@Entry
@Component
export struct Index {
  @State private voices: VoiceEntry[] = [];
  @State private query: string = '';
  @State private category: 'reference' | 'cloned' = 'reference';
  @State theme: ThemeState = appTheme;
  @State private loaded: boolean = false;
  @State private playingPath: string = '';
  @State private playError: string = '';

  aboutToAppear(): void {
    this.theme.load();
    this.refresh();
  }

  async refresh(): Promise<void> {
    const ctx = AppContextHolder.current();
    this.voices = await Storage.load(ctx);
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

  private async togglePlay(v: VoiceEntry): Promise<void> {
    const player = AudioPlayerService.instance();
    if (player.isPlayingPath(v.filePath)) {
      await player.stop();
      this.playingPath = '';
      return;
    }
    this.playError = '';
    this.playingPath = v.filePath;
    try {
      await player.play(v.filePath, v.speed && v.speed > 0 ? v.speed : 1.0);
    } catch (e) {
      this.playingPath = '';
      this.playError = e instanceof Error ? e.message : String(e);
      return;
    }
    // stop indicator when playback actually ends
    setTimeout(() => { if (this.playingPath === v.filePath) this.playingPath = ''; }, v.durationMs + 200);
  }

  openSettings(): void {
    router.push({ url: 'pages/Settings' });
  }

  openRecord(): void {
    router.push({ url: 'pages/Record' });
  }

  openClone(): void {
    router.push({ url: 'pages/Clone' });
  }

  build() {
    Stack() {
      Column({ space: 12 }) {
        Row() {
          Column() {
            Text(this.category === 'reference' ? this.theme.t('我的声音', 'My Voices') : this.theme.t('克隆的声音', 'Cloned Voices'))
              .fontSize(20)
              .fontWeight(FontWeight.Bold)
              .fontColor(text(this.theme.isDark))
            Text(this.category === 'reference' ? this.theme.t('我的录音', 'My recordings') : this.theme.t('克隆出来的声音', 'Cloned voices'))
              .fontSize(11)
              .fontColor(textSec(this.theme.isDark))
          }.alignItems(HorizontalAlign.Start)
          Row({ space: 8 }) {
            Button(this.theme.t('记录', 'Record'))
              .backgroundColor('#7C4DFF')
              .borderRadius(14)
              .height(40)
              .fontColor('#FFFFFF')
              .fontSize(16)
              .onClick(() => { this.openRecord(); })
            Button(this.theme.t('设置', 'Settings'))
              .backgroundColor(card(this.theme.isDark))
              .borderRadius(14)
              .height(40)
              .fontColor(text(this.theme.isDark))
              .fontSize(16)
              .onClick(() => { this.openSettings(); })
          }
        }
        .width('100%')
        .justifyContent(FlexAlign.SpaceBetween)
        .padding({ top: 24, bottom: 4 })

        Row({ space: 8 }) {
          Button(this.theme.t('我的声音', 'My Voices'))
            .backgroundColor(this.category === 'reference' ? '#7C4DFF' : card(this.theme.isDark))
            .fontColor(this.category === 'reference' ? '#FFFFFF' : text(this.theme.isDark))
            .borderRadius(14)
            .height(32)
            .onClick(() => { if (this.category !== 'reference') this.category = 'reference'; })
          Button(this.theme.t('克隆的声音', 'Cloned'))
            .backgroundColor(this.category === 'cloned' ? '#7C4DFF' : card(this.theme.isDark))
            .fontColor(this.category === 'cloned' ? '#FFFFFF' : text(this.theme.isDark))
            .borderRadius(14)
            .height(32)
            .onClick(() => { if (this.category !== 'cloned') this.category = 'cloned'; })
        }
        .width('100%')
        .justifyContent(FlexAlign.Center)

        TextInput({ placeholder: this.theme.t('搜索', 'Search') })
          .type(InputType.Normal)
          .width('100%')
          .height(44)
          .backgroundColor(card(this.theme.isDark))
          .borderRadius(12)
          .fontColor(text(this.theme.isDark))
          .placeholderColor(textSec(this.theme.isDark))
          .padding(8)
          .onChange((value: string) => { this.query = value; })

        if (this.playError) {
          Text(this.playError)
            .fontSize(11)
            .fontColor('#FFCDD2')
        }

        if (!this.loaded) {
          Text(this.theme.t('加载中…', 'Loading…')).fontColor(textSec(this.theme.isDark)).fontSize(14).layoutWeight(1).textAlign(TextAlign.Center)
        } else if (this.filtered().length === 0) {
          Column({ space: 6 }) {
            Text(this.category === 'reference' ? this.theme.t('还没有录音', 'No recordings yet') : this.theme.t('还没有克隆声音', 'No clones yet'))
              .fontSize(18)
              .fontColor(text(this.theme.isDark))
              .fontWeight(FontWeight.Bold)
            Text(this.category === 'reference' ? this.theme.t('点击＋克隆一个声音', 'Tap + to clone a voice') : this.theme.t('去录音开始克隆', 'Record first, then clone'))
              .fontSize(12)
              .fontColor(textSec(this.theme.isDark))
          }
          .width('100%')
          .layoutWeight(1)
          .justifyContent(FlexAlign.Center)
        } else {
          Scroll() {
            Column({ space: 10 }) {
              ForEach(this.filtered(), (v: VoiceEntry) => {
                Row() {
                  Column({ space: 2 }) {
                    Text(v.name).fontSize(16).fontWeight(FontWeight.Medium).fontColor(text(this.theme.isDark))
                    Text(this.fmtDuration(v.durationMs) + ' · ' + v.sampleRate + ' Hz')
                      .fontSize(11).fontColor(textSec(this.theme.isDark))
                  }.alignItems(HorizontalAlign.Start).flexGrow(1)
                  Button(this.playingPath === v.filePath ? this.theme.t('⏸', '⏸') : this.theme.t('▶', '▶'))
                    .backgroundColor('#7C4DFF')
                    .borderRadius(20)
                    .height(36)
                    .width(60)
                    .fontColor('#FFFFFF')
                    .fontSize(16)
                    .onClick(() => { this.togglePlay(v); })
                  Button('✕')
                    .backgroundColor('transparent')
                    .fontColor(textSec(this.theme.isDark))
                    .onClick(() => { this.deleteVoice(v); })
                }
                .width('100%')
                .padding(12)
                .backgroundColor(card(this.theme.isDark))
                .borderRadius(14)
              }, (v: VoiceEntry) => v.id)
            }.padding({ top: 12, bottom: 120 })
          }.layoutWeight(1)
        }
      }
      .padding({ left: 16, right: 16 })
      .backgroundColor(bg(this.theme.isDark))
      Button('🎙️')
        .width(56).height(56)
        .backgroundColor('#7C4DFF').borderRadius(28)
        .fontSize(24).fontColor('#FFFFFF')
        .position({ x: '85%', y: '85%' })
        .onClick(() => { this.openClone(); })
    }.width('100%').height('100%')
  }

  fmtDuration(ms: number): string {
    const s = Math.floor(ms / 1000);
    const m = Math.floor(s / 60);
    const sec = s % 60;
    return `${m}:${sec.toString().padStart(2, '0')}`;
  }
}
