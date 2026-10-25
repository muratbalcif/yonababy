import { StyleSheet, Text } from 'react-native';
import type { ReactNode } from 'react';
import type { StyleProp, TextStyle } from 'react-native';
import { colors, typography } from '@/theme/tokens';

type TextProps = {
  children: ReactNode;
  style?: StyleProp<TextStyle>;
};

export function Heading({ children, style }: TextProps) {
  return <Text style={[styles.heading, style]}>{children}</Text>;
}

export function Subtitle({ children, style }: TextProps) {
  return <Text style={[styles.subtitle, style]}>{children}</Text>;
}

export function Body({ children, style }: TextProps) {
  return <Text style={[styles.body, style]}>{children}</Text>;
}

export function Helper({ children, style }: TextProps) {
  return <Text style={[styles.helper, style]}>{children}</Text>;
}

export function Label({ children, style }: TextProps) {
  return <Text style={[styles.label, style]}>{children}</Text>;
}

const styles = StyleSheet.create({
  heading: {
    color: colors.textPrimary,
    fontSize: typography.title,
    fontWeight: '600',
    lineHeight: typography.titleLine,
  },
  subtitle: {
    color: colors.textPrimary,
    fontSize: typography.subtitle,
    fontWeight: '600',
    lineHeight: typography.subtitleLine,
  },
  body: {
    color: colors.textPrimary,
    fontSize: typography.body,
    lineHeight: typography.bodyLine,
  },
  helper: {
    color: colors.textSecondary,
    fontSize: typography.helper,
    lineHeight: typography.helperLine,
  },
  label: {
    color: colors.textPrimary,
    fontSize: typography.label,
    fontWeight: '600',
    lineHeight: typography.bodyLine,
  },
});
