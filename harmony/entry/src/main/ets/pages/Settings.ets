import { router } from '@kit.ArkUI';
import { bg, text, textSec, card } from '../constants/Theme';
import { appTheme, ThemeState } from '../services/ThemeState';

@Entry
@Component
export struct SettingsPage {
  @State theme: ThemeState = appTheme;

  aboutToAppear(): void {
    this.theme.load();
  }

  private tr(zh: string, en: string): string {
    return this.theme.t(zh, en);
  }

  private selectLang(l: string): void {
    this.theme.setLang(l);
  }

  build() {
    Scroll() {
      Column({ space: 20 }) {
        Row() {
          Button('←').onClick(() => { router.back(); }).backgroundColor('transparent').fontColor(text(this.theme.isDark))
          Text(this.tr('设置', 'Settings')).fontSize(22).fontWeight(FontWeight.Bold).fontColor(text(this.theme.isDark)).flexGrow(1).textAlign(TextAlign.Center)
          Blank().width(40)
        }.width('100%').padding({ left: 8, right: 8, top: 24 })

        // appearance
        Text(this.tr('外观', 'Appearance')).fontSize(13).fontColor(textSec(this.theme.isDark))
        Row() {
          Text(this.tr('深色模式', 'Dark mode')).fontColor(text(this.theme.isDark)).flexGrow(1)
          Toggle({ type: ToggleType.Switch, isOn: this.theme.isDark })
            .onChange((isOn: boolean) => {
              this.theme.setDark(isOn);
            })
          .selectedColor('#7C4DFF')
        }.width('100%').padding(14).backgroundColor(card(this.theme.isDark)).borderRadius(16)

        // 语言
        Text(this.tr('界面语言', 'Language')).fontSize(13).fontColor(textSec(this.theme.isDark))
        Row({ space: 12 }) {
          Button(this.tr('中文', 'Chinese')).onClick(() => { this.selectLang('zh'); })
            .backgroundColor(this.theme.lang === 'zh' ? '#7C4DFF' : card(this.theme.isDark))
            .fontColor(this.theme.lang === 'zh' ? '#FFFFFF' : text(this.theme.isDark)).borderRadius(14)
          Button('English').onClick(() => { this.selectLang('en'); })
            .backgroundColor(this.theme.lang === 'en' ? '#7C4DFF' : card(this.theme.isDark))
            .fontColor(this.theme.lang === 'en' ? '#FFFFFF' : text(this.theme.isDark)).borderRadius(14)
        }.width('100%').justifyContent(FlexAlign.Center)

        // 采样步数
        Text(this.tr('采样步数', 'Sample steps')).fontSize(13).fontColor(textSec(this.theme.isDark))
        Row({ space: 10 }) {
          ForEach([16, 24, 32], (n: number) => {
            Button(String(n)).onClick(() => { this.theme.setSteps(n); })
              .backgroundColor(this.theme.steps === n ? '#7C4DFF' : card(this.theme.isDark))
              .fontColor(this.theme.steps === n ? '#FFFFFF' : text(this.theme.isDark))
              .width(64).height(36).borderRadius(18)
          }, (n: number) => String(n))
        }.width('100%').justifyContent(FlexAlign.Center)

        // 音质（仅显示）
        Text(this.tr('音质', 'Quality')).fontSize(13).fontColor(textSec(this.theme.isDark))
        Row({ space: 10 }) {
          ForEach(['low', 'standard', 'high'], (q: string) => {
            Button(q === 'low' ? '8 kHz' : q === 'standard' ? '16 kHz' : '24 kHz').onClick(() => {
              this.theme.setQuality(q);
            })
            .backgroundColor(this.theme.quality === q ? '#7C4DFF' : card(this.theme.isDark))
            .fontColor(this.theme.quality === q ? '#FFFFFF' : text(this.theme.isDark))
            .width(76).height(36).borderRadius(18)
          }, (q: string) => q)
        }.width('100%').justifyContent(FlexAlign.Center)
        Text(this.tr('仅显示，尚未接入引擎参数', 'Display only, not yet wired to engine')).fontSize(10).fontColor(textSec(this.theme.isDark))

        // 模型
        Text('OmniVoice ' + this.tr('模型', 'model')).fontSize(13).fontColor(textSec(this.theme.isDark))
        Column({ space: 8 }) {
          Text(this.tr('CC-BY-NC-4.0 非商用许可证', 'CC-BY-NC-4.0 non-commercial license')).fontColor(textSec(this.theme.isDark)).fontSize(11)
          Text(this.tr('模型下载功能待接入。', 'Model download not yet wired.')).fontColor(textSec(this.theme.isDark)).fontSize(11)
          Button(this.tr('接受许可证', 'Accept license')).onClick(() => { })
            .width('100%').height(40).backgroundColor('#7C4DFF').fontColor('#FFFFFF').borderRadius(20)
        }.width('100%').padding(14).backgroundColor(card(this.theme.isDark)).borderRadius(16)

      }
    }
    .width('100%')
    .height('100%')
    .backgroundColor(bg(this.theme.isDark))
    .padding({ left: 16, right: 16 })
  }
}
