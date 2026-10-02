import { useEffect, useState } from 'react';
import {
  Keyboard,
  KeyboardAvoidingView,
  Platform,
  ScrollView,
  StyleSheet,
  Text,
} from 'react-native';
import type { ReactNode } from 'react';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { colors, spacing, typography } from '@/theme/tokens';

type ScreenProps = {
  children: ReactNode;
  align?: 'center' | 'start';
};

export function Screen({ children, align = 'center' }: ScreenProps) {
  const insets = useSafeAreaInsets();
  const [keyboardHeight, setKeyboardHeight] = useState(0);

  useEffect(() => {
    const showEvent = Platform.OS === 'ios' ? 'keyboardWillShow' : 'keyboardDidShow';
    const hideEvent = Platform.OS === 'ios' ? 'keyboardWillHide' : 'keyboardDidHide';
    const show = Keyboard.addListener(showEvent, (event) => {
      setKeyboardHeight(event.endCoordinates.height);
    });
    const hide = Keyboard.addListener(hideEvent, () => {
      setKeyboardHeight(0);
    });
    return () => {
      show.remove();
      hide.remove();
    };
  }, []);

  return (
    <KeyboardAvoidingView
      behavior={Platform.OS === 'ios' ? 'padding' : undefined}
      style={styles.screen}
    >
      <ScrollView
        contentContainerStyle={[
          styles.content,
          align === 'start'
            ? { justifyContent: 'flex-start', paddingTop: insets.top + spacing.lg }
            : null,
          keyboardHeight > 0
            ? {
                justifyContent: 'flex-start',
                paddingBottom: spacing.xl + keyboardHeight,
              }
            : align === 'start'
              ? { paddingBottom: spacing.xl + insets.bottom }
              : null,
        ]}
        keyboardShouldPersistTaps="handled"
      >
        {children}
      </ScrollView>
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  screen: {
    flex: 1,
    backgroundColor: colors.background,
  },
  content: {
    flexGrow: 1,
    justifyContent: 'center',
    padding: spacing.xl,
  },
});

export function Title({ children }: { children: ReactNode }) {
  return <Text style={stylesTitle.title}>{children}</Text>;
}

const stylesTitle = StyleSheet.create({
  title: {
    fontSize: typography.title,
    color: colors.text,
    marginBottom: spacing.md,
  },
});
