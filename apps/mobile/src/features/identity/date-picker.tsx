import { useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { colors, control, radius, spacing, typography } from '@/theme/tokens';
import { daysInMonth, formatChosenDate, isAfterDate, mondayOffset } from './date-format';
import type { ChosenDate } from './date-format';

export type { ChosenDate } from './date-format';

const weekdays = ['Pt', 'Sa', 'Ça', 'Pe', 'Cu', 'Ct', 'Pz'] as const;
const months = [
  'Ocak',
  'Şubat',
  'Mart',
  'Nisan',
  'Mayıs',
  'Haziran',
  'Temmuz',
  'Ağustos',
  'Eylül',
  'Ekim',
  'Kasım',
  'Aralık',
] as const;

export function DatePicker({
  value,
  onChange,
  earliest,
  latest,
}: {
  value: ChosenDate | null;
  onChange: (value: ChosenDate) => void;
  earliest: ChosenDate;
  latest: ChosenDate;
}) {
  const [open, setOpen] = useState(false);
  const [cursor, setCursor] = useState(() => ({
    year: value?.year ?? latest.year,
    month: value?.month ?? latest.month,
  }));
  const nextBlocked = monthIndex(cursor) >= monthIndex(latest);
  const previousBlocked = monthIndex(cursor) <= monthIndex(earliest);

  function shift(delta: number) {
    if ((delta > 0 && nextBlocked) || (delta < 0 && previousBlocked)) {
      return;
    }
    const next = new Date(cursor.year, cursor.month - 1 + delta, 1);
    setCursor({ year: next.getFullYear(), month: next.getMonth() + 1 });
  }

  const days = daysInMonth(cursor.year, cursor.month);
  const offset = mondayOffset(cursor.year, cursor.month);
  const cells = [...Array<number | null>(offset).fill(null), ...Array.from({ length: days }, (_, index) => index + 1)];

  return (
    <View>
      <Pressable
        accessibilityRole="button"
        accessibilityLabel={value ? formatChosenDate(value) : 'Tarih seç'}
        onPress={() => setOpen((current) => !current)}
        style={styles.dateRow}
      >
        <Text style={styles.rowTitle}>{value ? formatChosenDate(value) : 'Tarih seç'}</Text>
      </Pressable>
      {open ? (
        <View style={styles.calendar}>
          <View style={styles.monthRow}>
            <Pressable
              accessibilityLabel="Önceki ay"
              accessibilityState={{ disabled: previousBlocked }}
              disabled={previousBlocked}
              onPress={() => shift(-1)}
              style={styles.shift}
            >
              <Text style={[styles.shiftLabel, previousBlocked ? styles.dayMuted : null]}>‹</Text>
            </Pressable>
            <Text style={styles.monthLabel}>
              {months[cursor.month - 1]} {cursor.year}
            </Text>
            <Pressable
              accessibilityLabel="Sonraki ay"
              accessibilityState={{ disabled: nextBlocked }}
              disabled={nextBlocked}
              onPress={() => shift(1)}
              style={styles.shift}
            >
              <Text style={[styles.shiftLabel, nextBlocked ? styles.dayMuted : null]}>›</Text>
            </Pressable>
          </View>
          <View style={styles.grid}>
            {weekdays.map((day) => (
              <Text key={day} style={styles.weekday}>
                {day}
              </Text>
            ))}
            {cells.map((day, index) => {
              const chosen = day ? { year: cursor.year, month: cursor.month, day } : null;
              const blocked = Boolean(
                chosen && (isAfterDate(chosen, latest) || isAfterDate(earliest, chosen)),
              );
              const selected = Boolean(
                chosen &&
                  value &&
                  value.year === chosen.year &&
                  value.month === chosen.month &&
                  value.day === chosen.day,
              );
              return (
                <Pressable
                  accessibilityLabel={day ? `${day} ${months[cursor.month - 1]} ${cursor.year}` : undefined}
                  accessibilityRole="button"
                  accessibilityState={{ selected, disabled: !day || blocked }}
                  disabled={!day || blocked}
                  key={`${cursor.year}-${cursor.month}-${index}`}
                  onPress={() => {
                    if (!chosen || blocked) {
                      return;
                    }
                    onChange(chosen);
                    setOpen(false);
                  }}
                  style={[styles.day, selected ? styles.dayOn : null]}
                >
                  <Text style={[styles.dayLabel, blocked ? styles.dayMuted : null]}>{day ?? ''}</Text>
                </Pressable>
              );
            })}
          </View>
        </View>
      ) : null}
    </View>
  );
}

function monthIndex(date: { year: number; month: number }) {
  return date.year * 12 + date.month;
}

const styles = StyleSheet.create({
  dateRow: {
    backgroundColor: colors.surface,
    borderRadius: radius.lg,
    justifyContent: 'center',
    marginTop: spacing.md,
    minHeight: control.minHeight,
    paddingHorizontal: spacing.md,
  },
  rowTitle: {
    color: colors.textPrimary,
    fontSize: typography.body,
    fontWeight: '600',
  },
  calendar: {
    backgroundColor: colors.surface,
    borderRadius: radius.lg,
    marginTop: spacing.sm,
    padding: spacing.md,
  },
  monthRow: {
    alignItems: 'center',
    flexDirection: 'row',
    justifyContent: 'space-between',
  },
  monthLabel: {
    color: colors.textPrimary,
    fontSize: typography.body,
    fontWeight: '600',
  },
  shift: {
    alignItems: 'center',
    height: control.minHeight,
    justifyContent: 'center',
    width: control.minHeight,
  },
  shiftLabel: {
    color: colors.accentInk,
    fontSize: typography.title,
  },
  grid: {
    flexDirection: 'row',
    flexWrap: 'wrap',
  },
  weekday: {
    color: colors.textSecondary,
    fontSize: typography.helper,
    textAlign: 'center',
    width: '14.28%',
  },
  day: {
    alignItems: 'center',
    height: 44,
    justifyContent: 'center',
    width: '14.28%',
  },
  dayOn: {
    backgroundColor: colors.primarySoft,
    borderRadius: radius.md,
  },
  dayLabel: {
    color: colors.textPrimary,
    fontSize: typography.body,
  },
  dayMuted: {
    color: colors.textSecondary,
  },
});
