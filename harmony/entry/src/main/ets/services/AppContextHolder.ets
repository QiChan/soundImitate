import { Context } from '@kit.AbilityKit';

export class AppContextHolder {
  static context: Context | null = null;

  static set(c: Context): void {
    AppContextHolder.context = c;
  }

  static current(): Context {
    if (!AppContextHolder.context) {
      throw new Error('AppContext not initialized');
    }
    return AppContextHolder.context;
  }
}
