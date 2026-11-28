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

  setCallbacks(cb: RecorderCallbacks): void {
    this.callbacks = cb;
  }

  async start(targetPath: string): Promise<void> {
    if (this.isRecording) return;
    this.recordingFile = targetPath;

    // mirror the file through a temp path for AVRecorder
    const tempPath = `${targetPath}.tmp`;
    this.recordingFile = tempPath;

    try {
      const context = (this as any).context;
      const rec = await media.createAVRecorder();
      this.recorder = rec;

      const config: media.AVRecorderConfig = {
        audioSourceType: media.AudioSourceType.AUDIO_SOURCE_TYPE_MICROPHONE,
        url: `internal://recorder${tempPath}`,
        profile: {
          audioBitrate: 128000,
          audioChannels: 1,
          audioCodec: media.CodecMimeType.AUDIO_AAC,
          fileFormat: media.ContainerFormatType.CFT_MP4,
          audioSampleRate: 44100
        }
      };

      rec.on('stateChange', (state: media.AVRecorderState, reason: media.StateChangeReason) => {
        if (state === media.AVRecorderState.PAUSED || state === media.AVRecorderState.STARTING) return;
        if (state === media.AVRecorderState.STOPPED) {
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
      const msg = e && e.message ? e.message : JSON.stringify(e);
      this.callbacks.onError?.(msg);
      throw e;
    }
  }

  async stop(): Promise<string> {
    if (!this.isRecording || !this.recorder) {
      throw new Error('not recording');
    }
    const rec = this.recorder;
    await new Promise<void>((resolve, reject) => {
      rec.stop((err?: Error) => {
        rec.release(() => {
          if (err) reject(err);
          else resolve();
        });
      });
    }).catch(() => {});

    this.isRecording = false;
    this.recorder = null;

    const finalPath = this.recordingFile;
    if (!finalPath) throw new Error('no recording file');

    // move tmp to final path
    const real = this.recordingFile ? this.recordingFile : '';
    // rename .tmp to the requested path
    try {
      const src = this.recordingFile as string;
      const dst = `${src.slice(0, -4)}`;
      await fileIo.rename(src, dst);
      this.recordingFile = dst;
      this.callbacks.onStop?.();
      return dst;
    } catch (e) {
      throw new Error('cannot finalize recording file');
    }
  }

  getRecordingFile(): string | null {
    return this.recordingFile;
  }

  isRecordingActive(): boolean {
    return this.isRecording;
  }
}
