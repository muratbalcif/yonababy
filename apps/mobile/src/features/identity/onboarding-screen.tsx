import { useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { router } from 'expo-router';
import { Screen } from '@/components/screen';
import { HomeMark } from '@/features/home/home-mark';
import { colors, control, radius, spacing, typography } from '@/theme/tokens';
import { TextLink } from './auth-ui';
import { introDestination } from './identity-rules';

const slides = [
  {
    title: 'Hafta hafta bebeğinin gelişimini takip et',
    body: 'Bebeğinin büyüme sürecini anlaşılır ve güvenilir bilgilerle keşfet.',
  },
  {
    title: 'Manevi yolculuğuna eşlik eden içerikler',
    body: 'İsteğe bağlı manevi içerik, bu yolculukta yanında durabilir.',
  },
  {
    title: 'Güzel anlarını biriktir',
    body: 'Anı defterinde bu yolculuğun senin için değerli anlarını saklayabilirsin.',
  },
] as const;

export function OnboardingScreen() {
  const [index, setIndex] = useState(0);
  const slide = slides[index];

  function finish() {
    router.push(introDestination.finish);
  }

  function next() {
    if (index === slides.length - 1) {
      finish();
      return;
    }
    setIndex(index + 1);
  }

  return (
    <Screen align="start">
      <View style={styles.layout}>
        <View style={styles.top}>
          <TextLink label="Atla" onPress={() => router.push(introDestination.skip)} />
        </View>
        <View style={styles.art}>
          {index === 0 ? <HomeMark size={220} /> : null}
          {index === 1 ? <BookMark /> : null}
          {index === 2 ? <JournalMark /> : null}
        </View>
        <View>
          <Text style={styles.title}>{slide.title}</Text>
          <Text style={styles.body}>{slide.body}</Text>
          <View style={styles.footer}>
            <View style={styles.dots}>
              {slides.map((item, dot) => (
                <View key={item.title} style={dot === index ? styles.dotOn : styles.dot} />
              ))}
            </View>
            <Pressable
              accessibilityRole="button"
              accessibilityLabel="İleri"
              onPress={next}
              style={styles.next}
            >
              <View style={styles.arrow} />
            </Pressable>
          </View>
          <TextLink label="Hesap oluştur" onPress={() => router.push(introDestination.account)} />
        </View>
      </View>
    </Screen>
  );
}

function BookMark() {
  return (
    <View accessibilityElementsHidden importantForAccessibility="no-hide-descendants" style={styles.book}>
      <View style={styles.page} />
      <View style={styles.pageRight} />
      <View style={styles.moon} />
    </View>
  );
}

function JournalMark() {
  return (
    <View accessibilityElementsHidden importantForAccessibility="no-hide-descendants" style={styles.book}>
      <View style={styles.page} />
      <View style={styles.leaf} />
    </View>
  );
}

const styles = StyleSheet.create({
  layout: {
    flexGrow: 1,
    justifyContent: 'space-between',
  },
  top: {
    alignItems: 'flex-end',
  },
  art: {
    alignItems: 'center',
    marginVertical: spacing.lg,
  },
  title: {
    color: colors.textPrimary,
    fontSize: typography.title,
    fontWeight: '600',
    lineHeight: typography.titleLine,
    textAlign: 'center',
  },
  body: {
    color: colors.textSecondary,
    fontSize: typography.body,
    lineHeight: typography.bodyLine,
    marginTop: spacing.md,
    textAlign: 'center',
  },
  footer: {
    alignItems: 'center',
    flexDirection: 'row',
    justifyContent: 'space-between',
    marginTop: spacing.xl,
  },
  dots: {
    flexDirection: 'row',
    gap: spacing.sm,
  },
  dot: {
    backgroundColor: colors.primarySoft,
    borderRadius: 4,
    height: 8,
    width: 8,
  },
  dotOn: {
    backgroundColor: colors.primary,
    borderRadius: 4,
    height: 8,
    width: 22,
  },
  next: {
    alignItems: 'center',
    backgroundColor: colors.primary,
    borderRadius: control.minHeight / 2,
    height: control.minHeight,
    justifyContent: 'center',
    width: control.minHeight,
  },
  arrow: {
    borderRightColor: colors.onAccent,
    borderRightWidth: 2,
    borderTopColor: colors.onAccent,
    borderTopWidth: 2,
    height: 12,
    transform: [{ rotate: '45deg' }],
    width: 12,
  },
  book: {
    alignItems: 'center',
    height: 180,
    justifyContent: 'center',
    width: 220,
  },
  page: {
    backgroundColor: colors.surface,
    borderRadius: radius.lg,
    height: 120,
    width: 150,
  },
  pageRight: {
    backgroundColor: colors.primarySoft,
    borderRadius: radius.md,
    height: 90,
    position: 'absolute',
    right: 28,
    top: 50,
    width: 70,
  },
  moon: {
    backgroundColor: colors.primary,
    borderRadius: 16,
    height: 32,
    position: 'absolute',
    right: 36,
    top: 24,
    width: 32,
  },
  leaf: {
    backgroundColor: colors.leaf,
    borderRadius: 12,
    height: 42,
    position: 'absolute',
    right: 48,
    top: 36,
    transform: [{ rotate: '-30deg' }],
    width: 18,
  },
});
