export type Lang = 'zh' | 'en';

export const DEFAULT_LANG: Lang = 'zh';
let currentLang: Lang = DEFAULT_LANG;

export function isZh(): boolean {
  return currentLang === 'zh';
}

export function setLang(lang: Lang): void {
  currentLang = lang;
}

export function getLang(): Lang {
  return currentLang;
}

export function t(zh: string, en: string): string {
  return currentLang === 'zh' ? zh : en;
}
