import { useState } from 'react';
import { Pressable, StyleSheet, Text, TextInput, View } from 'react-native';
import type { ReactNode } from 'react';
import { useInputFocusScroll } from '@/components/screen';
import { colors, control, radius, spacing, typography } from '@/theme/tokens';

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
  const reveal = useInputFocusScroll();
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
          onFocus={() => {
            setFocused(true);
            reveal?.();
          }}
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
        <Text accessibilityLiveRegion="polite" accessibilityRole="alert" style={styles.error}>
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
    <Text accessibilityLiveRegion="polite" accessibilityRole="alert" style={styles.inlineError}>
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

const styles = StyleSheet.create({
  field: {
    marginTop: spacing.lg,
  },
  label: {
    color: colors.textPrimary,
    fontSize: typography.label,
    marginBottom: spacing.sm,
  },
  inputRow: {
    alignItems: 'center',
    backgroundColor: colors.surface,
    borderColor: colors.border,
    borderRadius: radius.md,
    borderWidth: 1,
    flexDirection: 'row',
    minHeight: control.minHeight,
  },
  input: {
    color: colors.textPrimary,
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
  error: {
    color: colors.error,
    fontSize: typography.body,
    marginTop: spacing.sm,
  },
  hint: {
    color: colors.textSecondary,
    fontSize: typography.body,
    marginTop: spacing.sm,
  },
  inlineError: {
    color: colors.error,
    fontSize: typography.body,
    marginTop: spacing.md,
  },
  note: {
    color: colors.textPrimary,
    fontSize: typography.body,
    marginTop: spacing.md,
  },
});
