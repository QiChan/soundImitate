import { Context } from '@kit.AbilityKit';
import fileIo from '@ohos.file.fs';
import type { VoiceEntry } from '../models/VoiceEntry';

export class Storage {
  static async ensureDir(ctx: Context, dirName: string): Promise<void> {
    const dir = ctx.filesDir + '/' + dirName;
    try {
      await fileIo.mkdir(dir, true);
    } catch (e) {
      void e;
    }
  }

  static async load(ctx: Context): Promise<VoiceEntry[]> {
    const p = ctx.filesDir + '/voices.json';
    try {
      const text = await fileIo.readText(p);
      const arr: VoiceEntry[] = JSON.parse(text) as VoiceEntry[];
      return Array.isArray(arr) ? arr : [];
    } catch (e) {
      void e;
      return [];
    }
  }

  static async save(ctx: Context, entries: VoiceEntry[]): Promise<void> {
    const p = ctx.filesDir + '/voices.json';
    const file = await fileIo.open(p, fileIo.OpenMode.CREATE | fileIo.OpenMode.READ_WRITE | fileIo.OpenMode.TRUNC);
    await fileIo.write(file.fd, JSON.stringify(entries));
    await fileIo.close(file);
  }

  static async add(ctx: Context, entry: VoiceEntry): Promise<void> {
    const list = await Storage.load(ctx);
    list.unshift(entry);
    await Storage.save(ctx, list);
  }

  static async remove(ctx: Context, id: string): Promise<void> {
    const list = await Storage.load(ctx);
    const kept = list.filter((v) => v.id !== id);
    await Storage.save(ctx, kept);
  }

  static async findById(ctx: Context, id: string): Promise<VoiceEntry | undefined> {
    const list = await Storage.load(ctx);
    return list.find((v) => v.id === id);
  }

  static async listByCategory(ctx: Context, category: 'reference' | 'cloned'): Promise<VoiceEntry[]> {
    const list = await Storage.load(ctx);
    return list.filter((v) => v.category === category);
  }

  static async recordingFilePath(ctx: Context, filename: string): Promise<string> {
    await Storage.ensureDir(ctx, 'recordings');
    return ctx.filesDir + '/recordings/' + filename;
  }

  static async deleteFile(ctx: Context, entry: VoiceEntry): Promise<void> {
    if (!entry.filePath) return;
    try {
      await fileIo.unlink(entry.filePath);
    } catch (e) {
      void e;
    }
  }
}
