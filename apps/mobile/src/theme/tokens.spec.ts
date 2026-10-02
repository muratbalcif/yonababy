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

describe('NUR-DS-001 contrast', () => {
  it('keeps body text and status colors at WCAG AA on cream and white', () => {
    for (const background of [colors.background, colors.surface]) {
      expect(contrast(colors.text, background)).toBeGreaterThanOrEqual(4.5);
      expect(contrast(colors.muted, background)).toBeGreaterThanOrEqual(4.5);
      expect(contrast(colors.error, background)).toBeGreaterThanOrEqual(4.5);
      expect(contrast(colors.warning, background)).toBeGreaterThanOrEqual(4.5);
      expect(contrast(colors.success, background)).toBeGreaterThanOrEqual(4.5);
      expect(contrast(colors.spiritual, background)).toBeGreaterThanOrEqual(4.5);
      expect(contrast(colors.accentInk, background)).toBeGreaterThanOrEqual(3);
    }
  });

  it('uses clay as a fill with dark text, not as small text on cream', () => {
    expect(contrast(colors.onAccent, colors.accent)).toBeGreaterThanOrEqual(4.5);
    expect(contrast(colors.onAccent, colors.accentPressed)).toBeGreaterThanOrEqual(4.5);
    expect(contrast(colors.accent, colors.background)).toBeLessThan(3);
  });

  it('keeps the semantic names on the same Soft Clay values', () => {
    expect(colors.primary).toBe(colors.accent);
    expect(colors.primaryPressed).toBe(colors.accentPressed);
    expect(colors.primarySoft).toBe(colors.accentWash);
    expect(colors.textPrimary).toBe(colors.text);
    expect(colors.textSecondary).toBe(colors.muted);
    expect(colors.border).toBe(colors.muted);
    expect(contrast(colors.textPrimary, colors.primarySoft)).toBeGreaterThanOrEqual(4.5);
    expect(contrast(colors.textSecondary, colors.primarySoft)).toBeGreaterThanOrEqual(4.5);
  });
});
