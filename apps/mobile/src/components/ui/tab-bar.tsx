import { Pressable, StyleSheet, Text, View } from 'react-native';
import type { ReactNode } from 'react';
import { colors, control, icon, radius, spacing, typography } from '@/theme/tokens';

export type TabItem = {
  key: string;
  label: string;
  icon?: ReactNode;
  active?: boolean;
  disabled?: boolean;
};

export function TabBar({
  items,
  onChange,
  dock = false,
}: {
  items: readonly TabItem[];
  onChange?: (key: string) => void;
  dock?: boolean;
}) {
  return (
    <View accessibilityRole="tablist" style={dock ? styles.dock : styles.bar}>
      {items.map((item) => {
        const active = Boolean(item.active);
        const disabled = Boolean(item.disabled) || !onChange;
        return (
          <Pressable
            accessibilityRole="tab"
            accessibilityLabel={item.label}
            accessibilityState={{ selected: active, disabled }}
            disabled={disabled}
            key={item.key}
            onPress={() => onChange?.(item.key)}
            style={styles.tab}
          >
            {item.icon ? <View style={styles.icon}>{item.icon}</View> : null}
            <Text style={active ? styles.labelActive : styles.label}>{item.label}</Text>
            {dock ? null : <View style={active ? styles.mark : styles.markIdle} />}
          </Pressable>
        );
      })}
    </View>
  );
}

const styles = StyleSheet.create({
  bar: {
    backgroundColor: colors.surface,
    borderRadius: radius.lg,
    flexDirection: 'row',
    padding: spacing.xs,
  },
  dock: {
    backgroundColor: colors.surface,
    flexDirection: 'row',
    paddingHorizontal: spacing.xs,
    paddingTop: spacing.sm,
  },
  tab: {
    alignItems: 'center',
    flex: 1,
    justifyContent: 'center',
    minHeight: control.minHeight,
    paddingHorizontal: spacing.sm,
    paddingVertical: spacing.sm,
  },
  icon: {
    alignItems: 'center',
    height: icon.md,
    justifyContent: 'center',
    marginBottom: spacing.xs,
    width: icon.md,
  },
  label: {
    color: colors.textSecondary,
    fontSize: typography.helper,
    textAlign: 'center',
  },
  labelActive: {
    color: colors.textPrimary,
    fontSize: typography.helper,
    fontWeight: '600',
    textAlign: 'center',
  },
  mark: {
    backgroundColor: colors.primary,
    borderRadius: radius.sm,
    height: 3,
    marginTop: spacing.xs,
    width: icon.md,
  },
  markIdle: {
    backgroundColor: 'transparent',
    height: 3,
    marginTop: spacing.xs,
    width: icon.md,
  },
});
