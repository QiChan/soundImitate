import { synthesizeTone } from './WavWriter';

export interface SynthesisResult {
  filePath: string;
  durationMs: number;
  sampleRate: number;
}

export interface SynthesisOptions {
  text: string;
  referenceName: string;
  sampleSteps: number;
  sampleRate?: number;
}

export class Synthesizer {
  async synthesize(outPath: string, opts: SynthesisOptions): Promise<SynthesisResult> {
    // Deterministic placeholder synthesis: readable duration from length,
    // frequency derived from text+name hash so identical inputs sound identical.
    const text = opts.text ?? '';
    const ref = opts.referenceName ?? '';
    let seed = 0;
    const input = text + '|' + ref;
    for (let i = 0; i < input.length; i++) {
      seed = (seed * 31 + input.charCodeAt(i)) | 0;
    }
    const freq = 140.0 + (Math.abs(seed) % 120);
    const durationMs = Math.min(12000, Math.max(1200, 500 + Math.floor(text.length * 110)));
    const sampleRate = opts.sampleRate ?? 24000;
    await synthesizeTone(outPath, sampleRate, durationMs, freq);
    return { filePath: outPath, durationMs, sampleRate };
  }
}
