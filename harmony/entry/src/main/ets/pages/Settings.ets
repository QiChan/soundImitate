import { router } from '@kit.ArkUI';
import { bg, text, textSec, card, cardBorder, field } from '../constants/Theme';

@Entry
@Component
export struct SettingsPage {
  @State private isDark: boolean = true;
  @State private lang: 'zh' | 'en' = 'zh';
  @State private steps: number = 32;
  @State private quality: 'low' | 'standard' | 'high' = 'high';

  build() {
    Stack() {
      Column({ space: 20 }) {
        Row() {
          Button('←').onClick(() => { router.back(); }).backgroundColor('transparent').fontColor(text(this.isDark))
          Text('设置').fontSize(22).fontWeight(FontWeight.Bold).fontColor(text(this.isDark)).flexGrow(1).textAlign(TextAlign.Center)
          Blank().width(40)
        }.width('100%').padding({ left: 8, right: 8, top: 24 })

        // appearance
        Text('外观').fontSize(13).fontColor(textSec(this.isDark))
        Row() {
          Text('深色模式').fontColor(text(this.isDark)).flexGrow(1)
          Toggle({ type: ToggleType.Switch, isOn: this.isDark })
            .onChange((isOn: boolean) => { this.isDark = isOn; })
          .selectedColor('#7C4DFF')
        }.width('100%').padding(14).backgroundColor(card(this.isDark)).borderRadius(16)

        // 语言
        Text('界面语言').fontSize(13).fontColor(textSec(this.isDark))
        Row({ space: 12 }) {
          Button('中文').onClick(() => { this.lang = 'zh'; })
            .backgroundColor(this.lang === 'zh' ? '#7C4DFF' : card(this.isDark))
            .fontColor(this.lang === 'zh' ? '#FFFFFF' : text(this.isDark)).borderRadius(14)
          Button('English').onClick(() => { this.lang = 'en'; })
            .backgroundColor(this.lang === 'en' ? '#7C4DFF' : card(this.isDark))
            .fontColor(this.lang === 'en' ? '#FFFFFF' : text(this.isDark)).borderRadius(14)
        }.width('100%').justifyContent(FlexAlign.Center)

        // 采样步数
        Text('采样步数').fontSize(13).fontColor(textSec(this.isDark))
        Row({ space: 10 }) {
          ForEach([16, 24, 32], (n: number) => {
            Button(String(n)).onClick(() => { this.steps = n; })
              .backgroundColor(this.steps === n ? '#7C4DFF' : card(this.isDark))
              .fontColor(this.steps === n ? '#FFFFFF' : text(this.isDark))
              .width(64).height(36).borderRadius(18)
          }, (n: number) => String(n))
        }.width('100%').justifyContent(FlexAlign.Center)

        // 音质（仅显示）
        Text('音质').fontSize(13).fontColor(textSec(this.isDark))
        Row({ space: 10 }) {
          ForEach(['low', 'standard', 'high'], (q: string) => {
            Button(q === 'low' ? '8 kHz' : q === 'standard' ? '16 kHz' : '24 kHz').onClick(() => {
              this.quality = q as 'low' | 'standard' | 'high';
            })
            .backgroundColor(this.quality === q ? '#7C4DFF' : card(this.isDark))
            .fontColor(this.quality === q ? '#FFFFFF' : text(this.isDark))
            .width(76).height(36).borderRadius(18)
          }, (q: string) => q)
        }.width('100%').justifyContent(FlexAlign.Center)
        Text('仅显示，尚未接入引擎参数').fontSize(10).fontColor(textSec(this.isDark))

        // 模型
        Text('OmniVoice 模型').fontSize(13).fontColor(textSec(this.isDark))
        Column({ space: 8 }) {
          Text('CC-BY-NC-4.0 非商用许可证').fontColor(textSec(this.isDark)).fontSize(11)
          Text('模型下载功能待接入。').fontColor(textSec(this.isDark)).fontSize(11)
          Button('接受许可证').onClick(() => {
            // TODO: wire licensing persistence
          }).width('100%').height(40).backgroundColor('#7C4DFF').fontColor('#FFFFFF').borderRadius(20)
        }.width('100%').padding(14).backgroundColor(card(this.isDark)).borderRadius(16)

      }.width('100%').height('100%').padding({ left: 16, right: 16 }).justifyContent(FlexAlign.Start)
    }.backgroundColor(bg(this.isDark))
  }
}
