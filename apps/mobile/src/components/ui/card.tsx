import { StyleSheet, View } from 'react-native';
import type { ReactNode } from 'react';
import { colors, elevation, icon, radius, spacing } from '@/theme/tokens';

export type CardVariant = 'standard' | 'info' | 'emphasized';

export function Card({
  children,
  variant = 'standard',
  icon: mark,
}: {
  children: ReactNode;
  variant?: CardVariant;
  icon?: ReactNode;
}) {
  return (
    <View
      style={[
        styles.card,
        variant === 'info' ? styles.info : null,
        variant === 'emphasized' ? styles.emphasized : null,
      ]}
    >
      {mark ? <View style={styles.icon}>{mark}</View> : null}
      <View style={styles.body}>{children}</View>
    </View>
  );
}

const styles = StyleSheet.create({
  card: {
    backgroundColor: colors.surface,
    borderRadius: radius.lg,
    flexDirection: 'row',
    gap: spacing.md,
    padding: spacing.lg,
  },
  info: {
    backgroundColor: colors.primarySoft,
  },
  emphasized: {
    ...elevation.soft,
  },
  icon: {
    alignItems: 'center',
    height: icon.md,
    justifyContent: 'center',
    width: icon.md,
  },
  body: {
    flex: 1,
  },
});
