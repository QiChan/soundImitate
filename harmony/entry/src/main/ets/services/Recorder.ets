import { media } from '@kit.MediaKit';
import fileIo from '@ohos.file.fs';

export interface RecorderCallbacks {
  onStart?: () => void;
  onStop?: () => void;
  onError?: (err: string) => void;
}

export class AudioRecorderService {
  private recorder: media.AVRecorder | null = null;
  private recordingFile: string | null = null;
  private isRecording = false;
  private callbacks: RecorderCallbacks = {};
  private fd: number | null = null;

  setCallbacks(cb: RecorderCallbacks): void {
    this.callbacks = cb;
  }

  async start(targetPath: string): Promise<void> {
    if (this.isRecording) return;
    this.recordingFile = targetPath;
    try {
      await fileIo.mkdir(targetPath.substring(0, targetPath.lastIndexOf('/')), true);
    } catch (_) { /* dir may exist */ }

    const file = await fileIo.open(targetPath, fileIo.OpenMode.CREATE | fileIo.OpenMode.WRITE_ONLY | fileIo.OpenMode.TRUNC);
    this.fd = file.fd;
    try {
      const rec = await media.createAVRecorder();
      this.recorder = rec;

      const config: media.AVRecorderConfig = {
        audioSourceType: media.AudioSourceType.AUDIO_SOURCE_TYPE_MIC,
        url: `fd://${this.fd}`,
        profile: {
          audioBitrate: 128000,
          audioChannels: 1,
          audioCodec: media.CodecMimeType.AUDIO_AAC,
          fileFormat: media.ContainerFormatType.CFT_MPEG_4,
          audioSampleRate: 44100
        }
      };

      rec.on('stateChange', (state: media.AVRecorderState, _reason: media.StateChangeReason) => {
        if (state === 'stopped' || state === 'released') {
          this.isRecording = false;
          this.callbacks.onStop?.();
        }
      });

      await rec.prepare(config);
      await rec.start();
      this.isRecording = true;
      this.callbacks.onStart?.();
    } catch (e) {
      this.isRecording = false;
      const err = e as Error;
      try { fileIo.close(file.fd); } catch (_) { }
      this.fd = null;
      const msg = err?.message ?? '录音失败';
      this.callbacks.onError?.(msg);
      throw err;
    }
  }

  async stop(): Promise<string> {
    if (!this.isRecording || !this.recorder) {
      throw new Error('not recording');
    }
    const rec = this.recorder;
    const finalPath = this.recordingFile;
    this.isRecording = false;
    this.recorder = null;

    await new Promise<void>((resolve) => {
      rec.stop(() => {
        rec.release(() => resolve());
      });
    });

    if (this.fd !== null) {
      try { fileIo.close(this.fd); } catch (_) { }
      this.fd = null;
    }

    if (!finalPath) throw new Error('no recording file');
    this.callbacks.onStop?.();
    return finalPath;
  }

  getRecordingFile(): string | null {
    return this.recordingFile;
  }

  isRecordingActive(): boolean {
    return this.isRecording;
  }

  release(): void {
    if (this.recorder) {
      try { this.recorder.release(() => {}); } catch (e) { const _err = e as Error; void _err; }
      this.recorder = null;
    }
    this.isRecording = false;
  }
}
