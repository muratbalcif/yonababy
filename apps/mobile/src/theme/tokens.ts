const cream = '#FFFFFF';
const white = '#FFFFFF';
const ink = '#30262E';
const mutedInk = '#746A71';
const clay = '#8C306D';
const clayInk = '#702457';
const clayPressed = '#A84A89';
const clayWash = '#F5E8F1';
const leafGreen = '#A9B59A';
const errorRed = '#B95768';
const warningBrown = '#C58A45';
const successGreen = '#78966B';
const spiritualPlum = '#704A6B';

export const colors = {
  background: cream,
  surface: white,
  text: ink,
  textPrimary: ink,
  muted: mutedInk,
  textSecondary: mutedInk,
  accent: clay,
  primary: clay,
  accentInk: clayInk,
  onAccent: white,
  accentPressed: clayPressed,
  primaryPressed: clayPressed,
  accentWash: clayWash,
  primarySoft: clayWash,
  border: '#E9DDE5',
  leaf: leafGreen,
  leafSoft: '#EEF2EB',
  error: errorRed,
  warning: warningBrown,
  success: successGreen,
  pregnancy: clayInk,
  spiritual: spiritualPlum,
};

export const spacing = {
  xs: 4,
  sm: 8,
  md: 16,
  lg: 24,
  xl: 32,
  xxl: 48,
};

export const radius = {
  sm: 8,
  md: 12,
  lg: 20,
};

export const control = {
  minHeight: 48,
  iconGap: 8,
};

export const icon = {
  sm: 20,
  md: 24,
};

export const typography = {
  title: 28,
  subtitle: 22,
  body: 16,
  label: 16,
  helper: 14,
  titleLine: 36,
  subtitleLine: 28,
  bodyLine: 24,
  helperLine: 20,
};

export const elevation = {
  none: {
    elevation: 0,
    shadowOpacity: 0,
  },
  soft: {
    elevation: 2,
    shadowColor: ink,
    shadowOffset: { width: 0, height: 4 },
    shadowOpacity: 0.08,
    shadowRadius: 12,
  },
} as const;

export const layout = {
  compactHeight: 780,
};
