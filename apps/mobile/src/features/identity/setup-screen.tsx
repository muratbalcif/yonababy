import { useState } from 'react';
import { Pressable, StyleSheet, Switch, Text, View } from 'react-native';
import { router } from 'expo-router';
import {
  defaultContentPreferences,
  formatGestationalAge,
  istanbulToday,
  pregnancyDateMessages,
  pregnancyTimeline,
  selectableBounds,
  type ContentPreferences,
  type PregnancyDateKind,
} from '@yonababy/shared';
import { Screen } from '@/components/screen';
import { colors, control, radius, spacing, typography } from '@/theme/tokens';
import { ActionButton, InlineError, TextLink } from './auth-ui';
import { useAuth } from './auth-context';
import { DatePicker } from './date-picker';
import type { ChosenDate } from './date-picker';

export function SetupScreen({ embedded = false }: { embedded?: boolean }) {
  const auth = useAuth();
  const today = istanbulToday(new Date());
  const [step, setStep] = useState(0);
  const [kind, setKind] = useState<PregnancyDateKind>('lastPeriod');
  const [chosenDate, setChosenDate] = useState<ChosenDate | null>(null);
  const [preferences, setPreferences] = useState<ContentPreferences>(defaultContentPreferences);
  const timeline = chosenDate ? pregnancyTimeline({ kind, date: chosenDate }, today) : null;
  const dateReady = timeline?.ok === true;

  async function finish() {
    if (!chosenDate || !dateReady) {
      return;
    }
    const ok = await auth.saveOnboarding({ kind, date: chosenDate, preferences });
    if (!ok) {
      return;
    }
    if (!embedded) {
      router.replace('/');
    }
  }

  function back() {
    if (step > 0) {
      setStep(step - 1);
      return;
    }
    if (embedded) {
      void auth.signOut();
      return;
    }
    router.back();
  }

  function chooseKind(next: PregnancyDateKind) {
    setKind(next);
    if (chosenDate && !pregnancyTimeline({ kind: next, date: chosenDate }, today).ok) {
      setChosenDate(null);
    }
  }

  return (
    <Screen align="start">
      <TextLink align="start" disabled={auth.busy} label="Geri" onPress={back} />
      <StepDots step={step} />
      {step === 0 ? (
        <DateStep
          date={chosenDate}
          error={timeline && !timeline.ok ? pregnancyDateMessages[timeline.error] : null}
          kind={kind}
          preview={timeline?.ok ? formatGestationalAge(timeline.timeline.week, timeline.timeline.day) : null}
          today={today}
          onDate={setChosenDate}
          onKind={chooseKind}
        />
      ) : null}
      {step === 1 ? (
        <PreferenceStep preferences={preferences} onChange={setPreferences} />
      ) : null}
      {step === 2 ? (
        <DoneStep
          busy={auth.busy}
          guest={auth.user?.status === 'guest'}
          onHome={() => void finish()}
        />
      ) : null}
      {auth.error ? <InlineError>{auth.error}</InlineError> : null}
      {step < 2 ? (
        <ActionButton
          disabled={step === 0 && !dateReady}
          emphasis="primary"
          label="Devam et"
          onPress={() => setStep(step + 1)}
        />
      ) : null}
    </Screen>
  );
}

function StepDots({ step }: { step: number }) {
  return (
    <View accessibilityLabel={`Adım ${step + 1} / 3`} style={styles.dots}>
      {[0, 1, 2].map((item) => (
        <View key={item} style={item === step ? styles.dotOn : styles.dot} />
      ))}
    </View>
  );
}

function DateStep({
  date,
  error,
  kind,
  preview,
  today,
  onDate,
  onKind,
}: {
  date: ChosenDate | null;
  error: string | null;
  kind: PregnancyDateKind;
  preview: string | null;
  today: ChosenDate;
  onDate: (value: ChosenDate) => void;
  onKind: (kind: PregnancyDateKind) => void;
}) {
  const bounds = selectableBounds(kind, today);
  return (
    <View>
      <Text style={styles.title}>Yolculuğunun başlangıcını belirleyelim.</Text>
      <Text style={styles.body}>Bebeğinin gelişimini doğru haftada takip edebilmen için bir tarih seç.</Text>
      <View style={styles.modes}>
        <ModeChip label="Son adet tarihi" onPress={() => onKind('lastPeriod')} selected={kind === 'lastPeriod'} />
        <ModeChip label="Tahmini doğum tarihi" onPress={() => onKind('due')} selected={kind === 'due'} />
      </View>
      <DatePicker earliest={bounds.earliest} latest={bounds.latest} onChange={onDate} value={date} />
      {preview ? <Text style={styles.preview}>{preview}</Text> : null}
      {error ? <InlineError>{error}</InlineError> : null}
    </View>
  );
}

function PreferenceStep({
  preferences,
  onChange,
}: {
  preferences: ContentPreferences;
  onChange: (value: ContentPreferences) => void;
}) {
  function set<Key extends keyof ContentPreferences>(key: Key, value: boolean) {
    onChange({ ...preferences, [key]: value });
  }
  return (
    <View>
      <Text style={styles.title}>Sana neler eşlik etsin?</Text>
      <Text style={styles.body}>İstediğini kapatabilirsin. Bildirim izni istenmez.</Text>
      <Choice label="Gebelik gelişimi" body="Haftalık takip." onChange={(value) => set('growth', value)} value={preferences.growth} />
      <Choice label="Manevi içerikler" body="İsteğe bağlı." onChange={(value) => set('spirit', value)} value={preferences.spirit} />
      <Choice label="Sağlıklı yaşam önerileri" body="Kaynaklı notlar sonraki aşamada." onChange={(value) => set('care', value)} value={preferences.care} />
      <Choice label="Anı defteri hatırlatmaları" body="Kayıt tutulur. Bildirim gönderilmez." onChange={(value) => set('journal', value)} value={preferences.journal} />
    </View>
  );
}

function DoneStep({
  busy,
  guest,
  onHome,
}: {
  busy: boolean;
  guest: boolean;
  onHome: () => void;
}) {
  return (
    <View>
      <View style={styles.plant}>
        <View style={styles.stem} />
        <View style={styles.sprout} />
      </View>
      <Text style={styles.title}>Her şey hazır.</Text>
      <Text style={styles.body}>Gebelik yolculuğunu birlikte keşfetmeye başlayabilirsin.</Text>
      {guest ? (
        <Text style={styles.body}>Dilersen daha sonra hesap oluşturarak bilgilerini güvenle saklayabilirsin.</Text>
      ) : null}
      <ActionButton busy={busy} emphasis="primary" label="Ana sayfaya git" onPress={onHome} />
    </View>
  );
}

function ModeChip({
  label,
  selected,
  onPress,
}: {
  label: string;
  selected: boolean;
  onPress: () => void;
}) {
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityState={{ selected }}
      onPress={onPress}
      style={[styles.chip, selected ? styles.chipOn : null]}
    >
      <Text style={styles.chipLabel}>{label}</Text>
    </Pressable>
  );
}

function Choice({
  label,
  body,
  value,
  onChange,
}: {
  label: string;
  body: string;
  value: boolean;
  onChange: (value: boolean) => void;
}) {
  return (
    <View style={styles.choice}>
      <View style={styles.choiceCopy}>
        <Text style={styles.rowTitle}>{label}</Text>
        <Text style={styles.choiceBody}>{body}</Text>
      </View>
      <Switch
        accessibilityLabel={label}
        onValueChange={onChange}
        thumbColor={colors.surface}
        trackColor={{ false: colors.border, true: colors.primary }}
        value={value}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  dots: {
    flexDirection: 'row',
    gap: spacing.sm,
    marginTop: spacing.lg,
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
  title: {
    color: colors.textPrimary,
    fontSize: typography.title,
    fontWeight: '600',
    lineHeight: typography.titleLine,
    marginTop: spacing.lg,
  },
  body: {
    color: colors.textSecondary,
    fontSize: typography.body,
    lineHeight: typography.bodyLine,
    marginTop: spacing.md,
  },
  preview: {
    color: colors.accentInk,
    fontSize: typography.body,
    fontWeight: '600',
    marginTop: spacing.md,
  },
  modes: {
    flexDirection: 'row',
    gap: spacing.sm,
    marginTop: spacing.lg,
  },
  chip: {
    alignItems: 'center',
    backgroundColor: colors.surface,
    borderRadius: radius.lg,
    flex: 1,
    justifyContent: 'center',
    minHeight: control.minHeight,
    paddingHorizontal: spacing.sm,
  },
  chipOn: {
    backgroundColor: colors.primarySoft,
  },
  chipLabel: {
    color: colors.textPrimary,
    fontSize: typography.body,
    fontWeight: '600',
    textAlign: 'center',
  },
  rowTitle: {
    color: colors.textPrimary,
    fontSize: typography.body,
    fontWeight: '600',
  },
  choice: {
    alignItems: 'center',
    flexDirection: 'row',
    gap: spacing.md,
    marginTop: spacing.lg,
    minHeight: control.minHeight,
  },
  choiceCopy: {
    flex: 1,
  },
  choiceBody: {
    color: colors.textSecondary,
    fontSize: typography.helper,
    lineHeight: typography.helperLine,
    marginTop: spacing.xs,
  },
  plant: {
    alignItems: 'center',
    alignSelf: 'center',
    backgroundColor: colors.leafSoft,
    borderRadius: 80,
    height: 160,
    justifyContent: 'center',
    marginTop: spacing.xl,
    width: 160,
  },
  stem: {
    backgroundColor: colors.leaf,
    borderRadius: 4,
    height: 36,
    width: 6,
  },
  sprout: {
    backgroundColor: colors.leaf,
    borderRadius: 12,
    height: 28,
    marginBottom: -8,
    transform: [{ rotate: '-20deg' }],
    width: 16,
  },
});
