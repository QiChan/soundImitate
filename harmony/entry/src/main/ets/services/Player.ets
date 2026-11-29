import { media } from '@kit.MediaKit';
import fileIo from '@ohos.file.fs';

export class AudioPlayerService {
  static shared: AudioPlayerService | null = null;
  static instance(): AudioPlayerService {
    if (!AudioPlayerService.shared) {
      AudioPlayerService.shared = new AudioPlayerService();
    }
    return AudioPlayerService.shared;
  }
  private player: media.AVPlayer | null = null;
  private currentPath: string | null = null;

  async play(path: string, speed: number): Promise<void> {
    // Stop any in-progress playback first
    await this.stop();
    const file = await fileIo.open(path, fileIo.OpenMode.READ_ONLY);
    const stat = await fileIo.stat(path);
    const player = await media.createAVPlayer();
    this.player = player;
    this.currentPath = path;
    try {
      const prepared = new Promise<void>((resolve, reject) => {
        player.on('stateChange', (state: media.AVPlayerState) => {
          if (state === 'initialized') {
            player.prepare().then(() => resolve()).catch((e: BusinessError) => reject(new Error(String(e && e.message ? e.message : 'prepare failed'))));
          } else if (state === 'error') {
            reject(new Error('AVPlayer error'));
          }
        });
      });
      const fdSrc: media.AVFileDescriptor = { fd: file.fd, offset: 0, length: stat.size };
      player.fdSrc = fdSrc;
      await prepared;
      if (speed && speed !== 1.0 && speed >= 0.125 && speed <= 8.0) {
        try { player.setPlaybackRate(speed); } catch (_) { }
      }
      await player.play();
    } catch (e) {
      try { await player.release(); } catch (_) { }
      this.player = null;
      this.currentPath = null;
      throw new Error(e && (e as Error).message ? (e as Error).message : 'playback failed');
    }
  }

  async stop(): Promise<void> {
    const player = this.player;
    this.player = null;
    this.currentPath = null;
    if (player) {
      try { await player.stop(); } catch (_) { }
      try { await player.release(); } catch (_) { }
    }
  }

  isPlaying(): boolean {
    return this.player !== null;
  }

  isPlayingPath(path: string): boolean {
    return this.player !== null && this.currentPath === path;
  }
}
