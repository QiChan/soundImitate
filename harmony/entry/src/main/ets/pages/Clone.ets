import { router } from '@kit.ArkUI';
import fileIo from '@ohos.file.fs';
import { Storage } from '../services/Storage';
import { AppContextHolder } from '../services/AppContextHolder';
import { Synthesizer, type SynthesisOptions } from '../services/Synthesizer';
import { makeId, type VoiceEntry } from '../models/VoiceEntry';
import { bg, text, textSec, card, cardBorder, field } from '../constants/Theme';
import { appTheme, ThemeState } from '../services/ThemeState';

@Entry
@Component
export struct ClonePage {
  @State private references: VoiceEntry[] = [];
  @State private referenceId: string = '';
  @State private cloneName: string = '';
  @State private text: string = '';
  @State private busy: boolean = false;
  @State private progressPct: number = 0;
  @State private errorMsg: string = '';
  @State private successMsg: string = '';
  @State theme: ThemeState = appTheme;

  aboutToAppear(): void {
    this.loadPrefs();
    this.refreshRefs();
  }

  async loadPrefs(): Promise<void> {
    await this.theme.load();
  }

  async refreshRefs(): Promise<void> {
    const ctx = AppContextHolder.current();
    this.references = await Storage.listByCategory(ctx, 'reference');
    if (!this.referenceId && this.references.length) this.referenceId = this.references[0].id;
  }

  async synthesize(): Promise<void> {
    const ctx = AppContextHolder.current();
    const ref = this.references.find((v) => v.id === this.referenceId);
    if (!ref) { this.errorMsg = this.theme.t('请选择参考声音', 'Select a reference voice'); return; }
    if (!this.text.trim()) { this.errorMsg = this.theme.t('请输入要朗读的文本', 'Enter text to synthesize'); return; }
    if (!this.cloneName.trim()) { this.errorMsg = this.theme.t('请输入克隆声音的名称', 'Enter a name for the cloned voice'); return; }
    this.errorMsg = ''; this.successMsg = ''; this.busy = true; this.progressPct = 10;
    try {
      await new Promise<void>((r) => setTimeout(r, 300));
      this.progressPct = 35;
      const outDir = `${ctx.filesDir}/clones`;
      try { await fileIo.mkdir(outDir, true); } catch (e) { void e; }
      const outPath = `${outDir}/clone_${Date.now()}.wav`;
      const synth = new Synthesizer();
      const result = await synth.synthesize(outPath, {
        text: this.text,
        referenceName: ref.name,
        sampleSteps: 32
      });
      this.progressPct = 100;
      const entry: VoiceEntry = {
        id: makeId(),
        name: this.cloneName.trim(),
        category: 'cloned',
        transcript: ref.transcript,
        filePath: result.filePath,
        sampleRate: result.sampleRate,
        durationMs: result.durationMs,
        createdAt: Date.now(),
        speed: 1.0,
        status: 'ready'
      };
      await Storage.add(ctx, entry);
      this.successMsg = this.theme.t(`已合成：${this.cloneName.trim()}`, `Synthesized: ${this.cloneName.trim()}`);
      this.cloneName = ''; this.text = '';
    } catch (e) {
      this.errorMsg = e && e.message ? e.message : JSON.stringify(e);
    } finally {
      this.busy = false;
    }
  }

  build() {
    Column({ space: 12 }) {
        Row() {
          Text(this.theme.t('克隆', 'Clone')).fontSize(22).fontWeight(FontWeight.Bold).fontColor(text(this.theme.isDark)).layoutWeight(1)
          Button('✕').onClick(() => { router.back(); }).backgroundColor('transparent').fontColor(text(this.theme.isDark))
        }.width('100%').padding({ left: 16, right: 16, top: 24 })

        Text(this.theme.t('参考声音', 'Reference voice')).fontSize(13).fontColor(textSec(this.theme.isDark))
        Scroll() {
          Column({ space: 8 }) {
            ForEach(this.references, (v: VoiceEntry) => {
              Row() {
                Text(v.name).fontSize(14).fontColor(text(this.theme.isDark)).flexGrow(1)
                Text(this.referenceId === v.id ? '✓' : '').fontColor('#7C4DFF').fontWeight(FontWeight.Bold)
              }.width('100%').padding(12).backgroundColor(card(this.theme.isDark)).borderRadius(12)
              .onClick(() => { this.referenceId = v.id; })
            }, (v: VoiceEntry) => v.id)
          }.width('100%')
        }.height(140).width('100%')

        TextInput({ placeholder: this.theme.t('克隆声音名称 *', 'Cloned voice name *') })
          .onChange((value: string) => { this.cloneName = value; })
          .width('100%').height(44).backgroundColor(field(this.theme.isDark)).borderRadius(12)
          .fontColor(text(this.theme.isDark)).placeholderColor(textSec(this.theme.isDark)).padding(8)

        TextInput({ placeholder: this.theme.t('要合成的文本 *', 'Text to synthesize *') })
          .onChange((value: string) => { this.text = value; })
          .width('100%').height(120).backgroundColor(field(this.theme.isDark)).borderRadius(12)
          .fontColor(text(this.theme.isDark)).placeholderColor(textSec(this.theme.isDark)).padding(8)
          .maxLines(5).textAlign(TextAlign.Start)

        if (this.busy) {
          Column({ space: 8 }) {
            Progress({ value: this.progressPct, total: 100, type: ProgressType.Linear })
              .width('100%').color('#7C4DFF')
            Text(this.theme.t(`合成中… ${this.progressPct}%`, `Synthesizing… ${this.progressPct}%`)).fontSize(12).fontColor(textSec(this.theme.isDark))
          }.width('100%')
        }
        if (this.errorMsg) Text(this.errorMsg).fontSize(12).fontColor('#FF6B6B')
        if (this.successMsg) Text(this.successMsg).fontSize(13).fontColor('#69DB7C')

        Button(this.busy ? this.theme.t('合成中…', 'Synthesizing…') : this.theme.t('合成声音', 'Synthesize voice')).onClick(() => {
          this.synthesize();
        })
        .backgroundColor('#7C4DFF').width('100%').height(44).borderRadius(22)
        .fontColor('#FFFFFF').fontWeight(FontWeight.Bold)
        .enabled(this.references.length > 0 && !this.busy)
      }
      .width('100%').height('100%').padding({ left: 16, right: 16, top: 0, bottom: 24 })
      .backgroundColor(bg(this.theme.isDark))
      .justifyContent(FlexAlign.Start)
  }
}
