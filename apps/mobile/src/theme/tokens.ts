const cream = '#FFFFFF';
const white = '#FFFFFF';
const ink = '#30252D';
const mutedInk = '#756A72';
const clay = '#D946A8';
const clayInk = '#B8328D';
const clayPressed = '#E96BC0';
const clayWash = '#FCE7F5';
const leafGreen = '#A9B59A';
const errorRed = '#C75A6A';
const warningBrown = '#C58A45';
const successGreen = '#78966B';
const spiritualPlum = '#7C4D8A';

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
  border: '#F0DDE8',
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
