const cream = '#FAF5F1';
const white = '#FFFFFF';
const ink = '#302B2A';
const mutedInk = '#71635F';
const clay = '#C78370';
const clayInk = '#A36B5C';
const clayPressed = '#CE9281';
const clayWash = '#F3E6E1';
const leafGreen = '#A9B59A';
const errorRed = '#8C2F2F';
const warningBrown = '#7A4B12';
const successGreen = '#215C45';
const spiritualPlum = '#6E4C6A';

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
  onAccent: ink,
  accentPressed: clayPressed,
  primaryPressed: clayPressed,
  accentWash: clayWash,
  primarySoft: clayWash,
  border: mutedInk,
  leaf: leafGreen,
  leafSoft: '#F0F2ED',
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
