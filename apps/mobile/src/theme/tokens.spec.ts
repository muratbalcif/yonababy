import { describe, expect, it } from 'vitest';
import { colors } from './tokens';

function channel(value: number) {
  const srgb = value / 255;
  return srgb <= 0.04045 ? srgb / 12.92 : ((srgb + 0.055) / 1.055) ** 2.4;
}

function luminance(hex: string) {
  const red = Number.parseInt(hex.slice(1, 3), 16);
  const green = Number.parseInt(hex.slice(3, 5), 16);
  const blue = Number.parseInt(hex.slice(5, 7), 16);
  return 0.2126 * channel(red) + 0.7152 * channel(green) + 0.0722 * channel(blue);
}

function contrast(foreground: string, background: string) {
  const lighter = Math.max(luminance(foreground), luminance(background));
  const darker = Math.min(luminance(foreground), luminance(background));
  return (lighter + 0.05) / (darker + 0.05);
}

describe('fuchsia and white palette', () => {
  it('keeps body, muted, spiritual and selected text readable on white', () => {
    for (const background of [colors.background, colors.surface]) {
      expect(contrast(colors.text, background)).toBeGreaterThanOrEqual(4.5);
      expect(contrast(colors.muted, background)).toBeGreaterThanOrEqual(4.5);
      expect(contrast(colors.spiritual, background)).toBeGreaterThanOrEqual(4.5);
      expect(contrast(colors.accentInk, background)).toBeGreaterThanOrEqual(4.5);
    }
    expect(contrast(colors.textPrimary, colors.primarySoft)).toBeGreaterThanOrEqual(4.5);
  });

  it('uses the specified fuchsia and white values', () => {
    expect(colors.background).toBe('#FFFFFF');
    expect(colors.surface).toBe('#FFFFFF');
    expect(colors.text).toBe('#30252D');
    expect(colors.muted).toBe('#756A72');
    expect(colors.accent).toBe('#D946A8');
    expect(colors.accentInk).toBe('#B8328D');
    expect(colors.accentPressed).toBe('#E96BC0');
    expect(colors.accentWash).toBe('#FCE7F5');
    expect(colors.border).toBe('#F0DDE8');
    expect(colors.onAccent).toBe('#FFFFFF');
    expect(colors.error).toBe('#C75A6A');
    expect(colors.warning).toBe('#C58A45');
    expect(colors.success).toBe('#78966B');
    expect(colors.spiritual).toBe('#7C4D8A');
  });

  it('keeps the semantic aliases on the same values', () => {
    expect(colors.primary).toBe(colors.accent);
    expect(colors.primaryPressed).toBe(colors.accentPressed);
    expect(colors.primarySoft).toBe(colors.accentWash);
    expect(colors.textPrimary).toBe(colors.text);
    expect(colors.textSecondary).toBe(colors.muted);
  });
});
