import fileIo from '@ohos.file.fs';

function crc32(buf: Uint8Array): number {
  let crc = 0xFFFFFFFF;
  for (let i = 0; i < buf.length; i++) {
    crc ^= buf[i];
    for (let k = 0; k < 8; k++) {
      crc = (crc & 1) ? (crc >>> 1) ^ 0xEDB88320 : crc >>> 1;
    }
  }
  return (crc ^ 0xFFFFFFFF) >>> 0;
}

export async function writeWav(path: string, samples: Float32Array, sampleRate: number): Promise<void> {
  // interleaved mono float PCM -> 16-bit PCM
  const dataSize = samples.length * 2;
  const bytes = new Uint8Array(44 + dataSize);
  const view = new DataView(bytes.buffer);
  const writeAscii = (off: number, s: string) => { for (let i = 0; i < s.length; i++) bytes[off + i] = s.charCodeAt(i); };
  writeAscii(0, 'RIFF');
  view.setUint32(4, 36 + dataSize, true);
  writeAscii(8, 'WAVE');
  writeAscii(12, 'fmt ');
  view.setUint32(16, 16, true);
  view.setUint16(20, 1, true);   // PCM
  view.setUint16(22, 1, true);   // mono
  view.setUint32(24, sampleRate, true);
  view.setUint32(28, sampleRate * 2, true);
  view.setUint16(32, 2, true);
  view.setUint16(34, 16, true);
  writeAscii(36, 'data');
  view.setUint32(40, dataSize, true);
  for (let i = 0; i < samples.length; i++) {
    const s = Math.max(-1, Math.min(1, samples[i]));
    view.setInt16(44 + i * 2, Math.round(s * 32767), true);
  }
  const file = await fileIo.open(path, fileIo.OpenMode.CREATE | fileIo.OpenMode.READ_WRITE | fileIo.OpenMode.TRUNC);
  try {
    await fileIo.write(file.fd, bytes.buffer);
  } finally {
    await fileIo.close(file);
  }
}

export async function synthesizeTone(path: string, sampleRate: number, durationMs: number, frequencyHz: number): Promise<void> {
  const outLen = Math.floor(sampleRate * durationMs / 1000);
  const samples = new Float32Array(outLen);
  for (let i = 0; i < outLen; i++) {
    const t = i / sampleRate;
    samples[i] = 0.35 * Math.sin(2 * Math.PI * frequencyHz * t);
  }
  await writeWav(path, samples, sampleRate);
}
