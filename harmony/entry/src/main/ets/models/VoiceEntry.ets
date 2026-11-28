export interface VoiceEntry {
  id: string;
  name: string;
  category: 'reference' | 'cloned';
  transcript: string;
  filePath: string;
  sampleRate: number;
  durationMs: number;
  createdAt: number;
  speed: number;
  status?: 'ready' | 'error';
}

export function makeId(): string {
  return `v_${Date.now()}_${Math.floor(Math.random() * 100000)}`;
}
