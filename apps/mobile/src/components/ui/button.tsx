import { ActivityIndicator, Pressable, StyleSheet, Text, View } from 'react-native';
import type { ReactNode } from 'react';
import { colors, control, radius, spacing, typography } from '@/theme/tokens';

export type ButtonVariant = 'primary' | 'secondary' | 'tertiary' | 'destructive';

export function Button({
  label,
  onPress,
  variant = 'secondary',
  disabled,
  loading,
  icon,
}: {
  label: string;
  onPress: () => void;
  variant?: ButtonVariant;
  disabled?: boolean;
  loading?: boolean;
  icon?: ReactNode;
}) {
  const blocked = Boolean(disabled || loading);
  const quiet = disabled && !loading;

  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={label}
      accessibilityState={{ disabled: blocked, busy: Boolean(loading) }}
      disabled={blocked}
      onPress={onPress}
      style={({ pressed }) => [
        styles.button,
        variant === 'primary' ? styles.primary : null,
        variant === 'tertiary' ? styles.tertiary : null,
        variant === 'destructive' ? styles.destructive : null,
        pressed && !blocked && variant === 'primary' ? styles.primaryPressed : null,
        pressed && !blocked && variant !== 'primary' ? styles.pressed : null,
        quiet ? styles.disabled : null,
        quiet && variant === 'tertiary' ? styles.tertiaryDisabled : null,
      ]}
    >
      <View style={styles.row}>
        {loading ? (
          <ActivityIndicator color={variant === 'primary' ? colors.onAccent : colors.textPrimary} />
        ) : (
          icon
        )}
        <Text
          style={[
            styles.label,
            variant === 'tertiary' ? styles.tertiaryLabel : null,
            variant === 'destructive' ? styles.destructiveLabel : null,
            quiet ? styles.disabledLabel : null,
          ]}
        >
          {label}
        </Text>
      </View>
    </Pressable>
  );
}

const styles = StyleSheet.create({
  button: {
    backgroundColor: colors.surface,
    borderColor: colors.accentInk,
    borderRadius: radius.md,
    borderWidth: 1,
    justifyContent: 'center',
    marginTop: spacing.md,
    minHeight: control.minHeight,
    paddingHorizontal: spacing.md,
    paddingVertical: spacing.sm,
  },
  primary: {
    backgroundColor: colors.primary,
    borderColor: colors.primary,
  },
  primaryPressed: {
    backgroundColor: colors.primaryPressed,
    borderColor: colors.primaryPressed,
  },
  tertiary: {
    backgroundColor: 'transparent',
    borderWidth: 0,
  },
  destructive: {
    borderColor: colors.error,
  },
  pressed: {
    backgroundColor: colors.primarySoft,
  },
  disabled: {
    backgroundColor: colors.surface,
    borderColor: colors.border,
  },
  tertiaryDisabled: {
    backgroundColor: 'transparent',
    borderWidth: 0,
  },
  row: {
    alignItems: 'center',
    flexDirection: 'row',
    gap: control.iconGap,
    justifyContent: 'center',
  },
  label: {
    color: colors.textPrimary,
    flexShrink: 1,
    fontSize: typography.body,
    textAlign: 'center',
  },
  tertiaryLabel: {
    color: colors.accentInk,
  },
  destructiveLabel: {
    color: colors.error,
  },
  disabledLabel: {
    color: colors.textSecondary,
  },
});
