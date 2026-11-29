import { Prefs } from './Prefs';

export type Lang = 'zh' | 'en';

export const DEFAULT_LANG: Lang = 'zh';

export function isZh(): boolean {
  return Prefs.get().lang === 'zh';
}

export function getLang(): Lang {
  return Prefs.get().lang;
}

export function setLang(lang: Lang): void {
  Prefs.setLang(lang);
}

export function t(zh: string, en: string): string {
  return Prefs.get().lang === 'zh' ? zh : en;
}
