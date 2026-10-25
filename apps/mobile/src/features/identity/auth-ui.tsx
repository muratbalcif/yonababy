import { Pressable, StyleSheet, Text, View } from 'react-native';
import { APP_NAME } from '@yonababy/shared';
import { Button } from '@/components/ui/button';
import { colors, control, spacing, typography } from '@/theme/tokens';

export { Field, InlineError, InlineNote } from '@/components/ui/field';

type Emphasis = 'primary' | 'secondary' | 'danger';

export function ActionButton({
  label,
  onPress,
  disabled,
  busy,
  emphasis = 'secondary',
}: {
  label: string;
  onPress: () => void;
  disabled?: boolean;
  busy?: boolean;
  emphasis?: Emphasis;
}) {
  return (
    <Button
      disabled={disabled}
      label={label}
      loading={busy}
      onPress={onPress}
      variant={emphasis === 'danger' ? 'destructive' : emphasis}
    />
  );
}

export function BrandMark({ compact }: { compact?: boolean }) {
  return (
    <Text accessibilityRole="header" style={compact ? styles.brandCompact : styles.brand}>
      {APP_NAME}
    </Text>
  );
}

export function TextLink({
  label,
  onPress,
  disabled,
  align = 'center',
}: {
  label: string;
  onPress: () => void;
  disabled?: boolean;
  align?: 'center' | 'start';
}) {
  return (
    <Pressable
      accessibilityRole="link"
      accessibilityState={{ disabled: Boolean(disabled) }}
      disabled={disabled}
      onPress={onPress}
      style={[styles.linkHit, align === 'start' ? styles.linkStart : null]}
    >
      <Text
        style={[
          styles.linkText,
          align === 'start' ? styles.linkTextStart : null,
          disabled ? styles.disabledText : null,
        ]}
      >
        {label}
      </Text>
    </Pressable>
  );
}

export function AuthFooter({
  prompt,
  actionLabel,
  onPress,
  disabled,
}: {
  prompt: string;
  actionLabel: string;
  onPress: () => void;
  disabled?: boolean;
}) {
  return (
    <View style={styles.footer}>
      <Text style={styles.footerPrompt}>{prompt}</Text>
      <TextLink disabled={disabled} label={actionLabel} onPress={onPress} />
    </View>
  );
}

const styles = StyleSheet.create({
  brand: {
    color: colors.textPrimary,
    fontSize: typography.title,
    fontWeight: '600',
  },
  brandCompact: {
    color: colors.accentInk,
    fontSize: typography.body,
    fontWeight: '600',
  },
  linkHit: {
    justifyContent: 'center',
    minHeight: control.minHeight,
  },
  linkStart: {
    alignSelf: 'flex-start',
  },
  linkText: {
    color: colors.accentInk,
    fontSize: typography.body,
    textAlign: 'center',
  },
  linkTextStart: {
    textAlign: 'left',
  },
  disabledText: {
    color: colors.textSecondary,
  },
  footer: {
    alignItems: 'center',
    marginTop: spacing.lg,
  },
  footerPrompt: {
    color: colors.textSecondary,
    fontSize: typography.body,
    textAlign: 'center',
  },
});
