export const PurpleDeep = '#6200EE';
export const PurpleBright = '#7C4DFF';
export const PurpleDark = '#4A00C2';

export const TextDark = '#FFFFFF';
export const TextDarkSecondary = '#CCCCCC';
export const TextLight = '#1A1A1A';
export const TextLightSecondary = '#555555';
export const SurfaceDark = '#2A1B45';
export const SurfaceDarkCard = 'rgba(124, 77, 255, 0.18)';
export const SurfaceLight = '#F5F0FF';
export const SurfaceLightCard = '#FFFFFF';
export const BorderDark = 'rgba(255, 255, 255, 0.18)';
export const BorderLight = 'rgba(98, 0, 238, 0.20)';

export function bg(isDark: boolean): string {
  return isDark ? 'linear-gradient(160deg, #4A00C2 0%, #6200EE 50%, #7C4DFF 100%)' : 'linear-gradient(160deg, #EFE9FF 0%, #E4D9FF 100%)';
}
export function text(isDark: boolean): string { return isDark ? TextDark : TextLight; }
export function textSec(isDark: boolean): string { return isDark ? TextDarkSecondary : TextLightSecondary; }
export function card(isDark: boolean): string { return isDark ? SurfaceDarkCard : SurfaceLightCard; }
export function cardBorder(isDark: boolean): string { return isDark ? BorderDark : BorderLight; }
export function field(isDark: boolean): string { return isDark ? 'rgba(0,0,0,0.25)' : '#FFFFFF'; }
