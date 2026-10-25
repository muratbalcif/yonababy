import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react';
import {
  Dimensions,
  Keyboard,
  KeyboardAvoidingView,
  Platform,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
} from 'react-native';
import type { ReactNode } from 'react';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { colors, spacing, typography } from '@/theme/tokens';

type ScreenProps = {
  children: ReactNode;
  align?: 'center' | 'start';
};

const InputFocusContext = createContext<(() => void) | null>(null);

export function useInputFocusScroll() {
  return useContext(InputFocusContext);
}

type Measurable = {
  measureInWindow: (
    callback: (x: number, y: number, width: number, height: number) => void,
  ) => void;
};

function focusedInput() {
  const current = TextInput.State.currentlyFocusedInput() as Measurable | null;
  if (current && typeof current.measureInWindow === 'function') {
    return current;
  }
  return null;
}

export function Screen({ children, align = 'center' }: ScreenProps) {
  const insets = useSafeAreaInsets();
  const scrollRef = useRef<ScrollView>(null);
  const offsetY = useRef(0);
  const keyboardTop = useRef(0);
  const [keyboardHeight, setKeyboardHeight] = useState(0);

  const revealFocused = useCallback(() => {
    const input = focusedInput();
    const limit = keyboardTop.current;
    if (!input || limit <= 0) {
      return;
    }
    input.measureInWindow((_x, y, _width, height) => {
      const fieldBottom = y + height + spacing.xl;
      if (fieldBottom > limit) {
        scrollRef.current?.scrollTo({
          animated: true,
          y: offsetY.current + (fieldBottom - limit),
        });
      }
    });
  }, []);

  useEffect(() => {
    const showEvent = Platform.OS === 'ios' ? 'keyboardWillShow' : 'keyboardDidShow';
    const hideEvent = Platform.OS === 'ios' ? 'keyboardWillHide' : 'keyboardDidHide';
    const show = Keyboard.addListener(showEvent, (event) => {
      const top = event.endCoordinates.screenY;
      keyboardTop.current =
        top > 0 ? top : Dimensions.get('window').height - event.endCoordinates.height;
      setKeyboardHeight(event.endCoordinates.height);
    });
    const hide = Keyboard.addListener(hideEvent, () => {
      keyboardTop.current = 0;
      setKeyboardHeight(0);
    });
    return () => {
      show.remove();
      hide.remove();
    };
  }, []);

  useEffect(() => {
    if (keyboardHeight === 0) {
      return;
    }
    const timer = setTimeout(revealFocused, 60);
    return () => clearTimeout(timer);
  }, [keyboardHeight, revealFocused]);

  return (
    <KeyboardAvoidingView
      behavior={Platform.OS === 'ios' ? 'padding' : undefined}
      style={styles.screen}
    >
      <InputFocusContext.Provider value={revealFocused}>
        <ScrollView
          ref={scrollRef}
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
          onScroll={(event) => {
            offsetY.current = event.nativeEvent.contentOffset.y;
          }}
          scrollEventThrottle={16}
        >
          {children}
        </ScrollView>
      </InputFocusContext.Provider>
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
