import { Prefs, type AppPrefs } from './Prefs';
import { AppContextHolder } from './AppContextHolder';

@Observed
export class ThemeState {
  isDark: boolean = true;
  lang: string = 'zh';
  steps: number = 32;
  quality: string = 'high';

  async load(): Promise<void> {
    const context = AppContextHolder.current();
    const p: AppPrefs = await Prefs.load(context);
    this.isDark = p.isDark;
    this.lang = p.lang;
    this.steps = p.steps;
    this.quality = p.quality;
  }

  private async persist(): Promise<void> {
    const context = AppContextHolder.current();
    const prefs = await Prefs.load(context);
    const updated: AppPrefs = {
      lang: (this.lang === 'en' ? 'en' : 'zh') as 'zh' | 'en',
      isDark: this.isDark,
      steps: this.steps,
      quality: (this.quality === 'low' || this.quality === 'standard' ? this.quality as 'low' | 'standard' : 'high') as 'low' | 'standard' | 'high'
    };
    await Prefs.save(context, updated);
  }

  setDark(on: boolean): void { this.isDark = on; this.persist(); }
  setLang(lang: string): void { this.lang = lang; this.persist(); }
  setSteps(s: number): void { this.steps = s; this.persist(); }
  setQuality(q: string): void { this.quality = q; this.persist(); }

  isZh(): boolean { return this.lang === 'zh'; }

  t(zh: string, en: string): string { return this.isZh() ? zh : en; }
}

export const appTheme: ThemeState = new ThemeState();
