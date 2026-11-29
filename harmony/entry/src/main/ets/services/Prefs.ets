import { Context } from '@kit.AbilityKit';
import fileIo from '@ohos.file.fs';

export interface AppPrefs {
  lang: 'zh' | 'en';
  isDark: boolean;
  steps: number;
  quality: 'low' | 'standard' | 'high';
}

export const DEFAULT_PREFS: AppPrefs = {
  lang: 'zh',
  isDark: true,
  steps: 32,
  quality: 'high'
};

const PREFS_FILE = 'prefs.json';

let cache: AppPrefs | null = null;

export class Prefs {
  static async load(ctx: Context): Promise<AppPrefs> {
    if (cache) return cache;
    try {
      const text = await fileIo.readText(ctx.filesDir + '/' + PREFS_FILE);
      const parsed = JSON.parse(text) as AppPrefs;
      cache = {
        lang: parsed.lang === 'en' ? 'en' : 'zh',
        isDark: parsed.isDark !== false,
        steps: parsed.steps === 16 || parsed.steps === 24 || parsed.steps === 32 ? parsed.steps : 32,
        quality: parsed.quality === 'low' || parsed.quality === 'standard' || parsed.quality === 'high' ? parsed.quality : 'high'
      };
    } catch (_) {
      cache = {
        lang: 'zh',
        isDark: true,
        steps: 32,
        quality: 'high'
      };
    }
    return cache;
  }

  static async save(ctx: Context, prefs: AppPrefs): Promise<void> {
    cache = prefs;
    const p = ctx.filesDir + '/' + PREFS_FILE;
    const file = await fileIo.open(p, fileIo.OpenMode.CREATE | fileIo.OpenMode.READ_WRITE | fileIo.OpenMode.TRUNC);
    try {
      await fileIo.write(file.fd, JSON.stringify(prefs));
    } finally {
      await fileIo.close(file);
    }
  }

  static get(): AppPrefs {
    return cache ?? {
      lang: 'zh',
      isDark: true,
      steps: 32,
      quality: 'high'
    };
  }

  static setLang(lang: 'zh' | 'en'): void {
    const p = Prefs.get();
    p.lang = lang;
    cache = p;
  }
}
