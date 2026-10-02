import { StyleSheet, View } from 'react-native';
import { colors } from '@/theme/tokens';

export function HomeMark({ size = 148 }: { size?: number }) {
  const scale = size / 148;

  return (
    <View
      accessibilityElementsHidden
      importantForAccessibility="no-hide-descendants"
      style={{ height: size, width: size }}
    >
      <View
        style={[
          styles.halo,
          {
            borderRadius: 62 * scale,
            height: 124 * scale,
            left: 12 * scale,
            top: 12 * scale,
            width: 124 * scale,
          },
        ]}
      />
      <View
        style={[
          styles.moon,
          {
            borderRadius: 36 * scale,
            height: 72 * scale,
            left: 34 * scale,
            top: 38 * scale,
            width: 72 * scale,
          },
        ]}
      />
      <View
        style={[
          styles.cut,
          {
            borderRadius: 28 * scale,
            height: 56 * scale,
            left: 56 * scale,
            top: 46 * scale,
            width: 56 * scale,
          },
        ]}
      />
      <View
        style={[
          styles.leaf,
          {
            borderRadius: 12 * scale,
            height: 36 * scale,
            left: 96 * scale,
            top: 22 * scale,
            width: 16 * scale,
          },
        ]}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  halo: {
    backgroundColor: colors.primarySoft,
    position: 'absolute',
  },
  moon: {
    backgroundColor: colors.primary,
    position: 'absolute',
  },
  cut: {
    backgroundColor: colors.primarySoft,
    position: 'absolute',
  },
  leaf: {
    backgroundColor: colors.leaf,
    position: 'absolute',
    transform: [{ rotate: '-36deg' }],
  },
});
