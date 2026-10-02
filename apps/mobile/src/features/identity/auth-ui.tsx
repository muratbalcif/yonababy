import { useState } from 'react';
import {
  ActivityIndicator,
  Pressable,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import type { ReactNode } from 'react';
import { APP_NAME } from '@yonababy/shared';
import { colors, control, radius, spacing, typography } from '@/theme/tokens';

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
  const blocked = Boolean(disabled || busy);
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={label}
      accessibilityState={{ disabled: blocked, busy: Boolean(busy) }}
      disabled={blocked}
      onPress={onPress}
      style={({ pressed }) => [
        styles.button,
        emphasis === 'primary' ? styles.primary : null,
        emphasis === 'danger' ? styles.danger : null,
        pressed && !blocked && emphasis === 'primary' ? styles.primaryPressed : null,
        pressed && !blocked && emphasis !== 'primary' ? styles.pressed : null,
        disabled && !busy ? styles.disabled : null,
      ]}
    >
      <View style={styles.buttonRow}>
        {busy ? (
          <ActivityIndicator
            color={emphasis === 'primary' ? colors.onAccent : colors.text}
          />
        ) : null}
        <Text
          style={[
            styles.buttonText,
            emphasis === 'danger' ? styles.dangerText : null,
            disabled && !busy ? styles.disabledText : null,
          ]}
        >
          {label}
        </Text>
      </View>
    </Pressable>
  );
}

export function Field({
  label,
  value,
  onChangeText,
  secureTextEntry,
  error,
  hint,
  keyboardType,
  autoComplete,
  textContentType,
}: {
  label: string;
  value: string;
  onChangeText: (value: string) => void;
  secureTextEntry?: boolean;
  error?: string | null;
  hint?: string;
  keyboardType?: 'email-address' | 'default';
  autoComplete?: 'email' | 'password' | 'new-password' | 'off';
  textContentType?: 'emailAddress' | 'password' | 'newPassword' | 'none';
}) {
  const [focused, setFocused] = useState(false);
  const [revealed, setRevealed] = useState(false);
  const hidden = Boolean(secureTextEntry) && !revealed;

  return (
    <View style={styles.field}>
      <Text style={styles.label}>{label}</Text>
      <View style={[styles.inputRow, focused ? styles.inputFocused : null, error ? styles.inputError : null]}>
        <TextInput
          accessibilityLabel={label}
          autoCapitalize="none"
          autoComplete={autoComplete}
          autoCorrect={false}
          keyboardType={keyboardType ?? 'default'}
          onBlur={() => setFocused(false)}
          onChangeText={onChangeText}
          onFocus={() => setFocused(true)}
          secureTextEntry={hidden}
          style={styles.input}
          textContentType={textContentType}
          value={value}
        />
        {secureTextEntry ? (
          <Pressable
            accessibilityRole="button"
            accessibilityLabel={revealed ? 'Parolayı gizle' : 'Parolayı göster'}
            onPress={() => setRevealed((current) => !current)}
            style={styles.reveal}
          >
            <Text style={styles.revealText}>{revealed ? 'Gizle' : 'Göster'}</Text>
          </Pressable>
        ) : null}
      </View>
      {error ? (
        <Text accessibilityLiveRegion="polite" accessibilityRole="alert" style={styles.fieldError}>
          {error}
        </Text>
      ) : hint ? (
        <Text style={styles.hint}>{hint}</Text>
      ) : null}
    </View>
  );
}

export function InlineError({ children }: { children: ReactNode }) {
  return (
    <Text accessibilityLiveRegion="polite" accessibilityRole="alert" style={styles.error}>
      {children}
    </Text>
  );
}

export function InlineNote({ children }: { children: ReactNode }) {
  return (
    <Text accessibilityLiveRegion="polite" style={styles.note}>
      {children}
    </Text>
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
  button: {
    backgroundColor: colors.surface,
    borderColor: colors.accentInk,
    borderRadius: radius.md,
    borderWidth: 1,
    marginTop: spacing.md,
    minHeight: control.minHeight,
    justifyContent: 'center',
    paddingHorizontal: spacing.md,
    paddingVertical: spacing.md / 2,
  },
  primary: {
    backgroundColor: colors.accent,
    borderColor: colors.accent,
  },
  primaryPressed: {
    backgroundColor: colors.accentPressed,
    borderColor: colors.accentPressed,
  },
  danger: {
    borderColor: colors.error,
  },
  pressed: {
    backgroundColor: colors.accentWash,
  },
  disabled: {
    backgroundColor: colors.surface,
    borderColor: colors.muted,
  },
  buttonRow: {
    alignItems: 'center',
    flexDirection: 'row',
    gap: spacing.md / 2,
    justifyContent: 'center',
  },
  buttonText: {
    color: colors.text,
    flexShrink: 1,
    fontSize: typography.body,
    textAlign: 'center',
  },
  dangerText: {
    color: colors.error,
  },
  disabledText: {
    color: colors.muted,
  },
  field: {
    marginTop: spacing.lg,
  },
  label: {
    color: colors.text,
    fontSize: typography.body,
    marginBottom: spacing.md / 2,
  },
  inputRow: {
    alignItems: 'center',
    backgroundColor: colors.surface,
    borderColor: colors.muted,
    borderRadius: radius.md,
    borderWidth: 1,
    flexDirection: 'row',
    minHeight: control.minHeight,
  },
  input: {
    color: colors.text,
    flex: 1,
    fontSize: typography.body,
    minHeight: control.minHeight,
    paddingHorizontal: spacing.md,
  },
  inputFocused: {
    borderColor: colors.accentInk,
  },
  inputError: {
    borderColor: colors.error,
  },
  reveal: {
    justifyContent: 'center',
    minHeight: control.minHeight,
    paddingHorizontal: spacing.md,
  },
  revealText: {
    color: colors.accentInk,
    fontSize: typography.body,
  },
  fieldError: {
    color: colors.error,
    fontSize: typography.body,
    marginTop: spacing.md / 2,
  },
  hint: {
    color: colors.muted,
    fontSize: typography.body,
    marginTop: spacing.md / 2,
  },
  error: {
    color: colors.error,
    fontSize: typography.body,
    marginTop: spacing.md,
  },
  note: {
    color: colors.text,
    fontSize: typography.body,
    marginTop: spacing.md,
  },
  brand: {
    color: colors.text,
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
  footer: {
    alignItems: 'center',
    marginTop: spacing.lg,
  },
  footerPrompt: {
    color: colors.muted,
    fontSize: typography.body,
    textAlign: 'center',
  },
});
