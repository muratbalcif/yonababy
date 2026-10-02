import { useState } from 'react';
import { Pressable, StyleSheet, Switch, Text, View } from 'react-native';
import { router } from 'expo-router';
import { Screen } from '@/components/screen';
import { colors, control, radius, spacing, typography } from '@/theme/tokens';
import { ActionButton, TextLink } from './auth-ui';

export function SetupScreen() {
  const [step, setStep] = useState(0);
  const [dueMode, setDueMode] = useState(false);
  const [growth, setGrowth] = useState(true);
  const [spirit, setSpirit] = useState(true);
  const [care, setCare] = useState(true);
  const [daily, setDaily] = useState(true);
  const [weekly, setWeekly] = useState(true);
  const [spiritReminder, setSpiritReminder] = useState(true);
  const [personal, setPersonal] = useState(false);

  function home() {
    router.replace('/');
  }

  function back() {
    if (step === 0) {
      router.back();
      return;
    }
    setStep(step - 1);
  }

  return (
    <Screen align="start">
      {step < 3 ? (
        <TextLink align="start" label="Geri" onPress={back} />
      ) : null}
      {step === 0 ? (
        <DateStep dueMode={dueMode} onDueMode={setDueMode} />
      ) : null}
      {step === 1 ? (
        <PrefStep
          care={care}
          growth={growth}
          onCare={setCare}
          onGrowth={setGrowth}
          onSpirit={setSpirit}
          spirit={spirit}
        />
      ) : null}
      {step === 2 ? (
        <ReminderStep
          daily={daily}
          onDaily={setDaily}
          onPersonal={setPersonal}
          onSpirit={setSpiritReminder}
          onWeekly={setWeekly}
          personal={personal}
          spirit={spiritReminder}
          weekly={weekly}
        />
      ) : null}
      {step === 3 ? <DoneStep onHome={home} /> : null}
      {step < 3 ? (
        <ActionButton
          emphasis="primary"
          label="Devam et"
          onPress={() => setStep(step + 1)}
        />
      ) : null}
    </Screen>
  );
}

function DateStep({
  dueMode,
  onDueMode,
}: {
  dueMode: boolean;
  onDueMode: (value: boolean) => void;
}) {
  return (
    <View>
      <Text style={styles.title}>Gebelik başlangıç tarihini seç</Text>
      <Text style={styles.body}>
        Hafta hesabı bu adımda yapılmaz. Tarih, gebelik takibi bağlandığında kullanılacak.
      </Text>
      <View style={styles.modes}>
        <ModeChip label="Son adet tarihi" onPress={() => onDueMode(false)} selected={!dueMode} />
        <ModeChip label="Tahmini doğum" onPress={() => onDueMode(true)} selected={dueMode} />
      </View>
      <View style={styles.dateRow}>
        <Text style={styles.rowTitle}>Tarih seçilmedi</Text>
      </View>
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
      <Text style={styles.rowTitle}>{label}</Text>
    </Pressable>
  );
}

function PrefStep(props: {
  growth: boolean;
  spirit: boolean;
  care: boolean;
  onGrowth: (value: boolean) => void;
  onSpirit: (value: boolean) => void;
  onCare: (value: boolean) => void;
}) {
  return (
    <View>
      <Text style={styles.title}>Günlük içerik tercihlerin</Text>
      <Text style={styles.body}>Bu seçimler henüz kaydedilmez.</Text>
      <Choice label="Gebelik gelişim bilgileri" body="Haftalık not, tarih girilince." onChange={props.onGrowth} value={props.growth} />
      <Choice label="Manevi içerikler" body="İsteğe bağlı." onChange={props.onSpirit} value={props.spirit} />
      <Choice label="Sağlık ve yaşam önerileri" body="Kaynaklı notlar sonraki aşamada." onChange={props.onCare} value={props.care} />
    </View>
  );
}

function ReminderStep(props: {
  daily: boolean;
  weekly: boolean;
  spirit: boolean;
  personal: boolean;
  onDaily: (value: boolean) => void;
  onWeekly: (value: boolean) => void;
  onSpirit: (value: boolean) => void;
  onPersonal: (value: boolean) => void;
}) {
  return (
    <View>
      <Text style={styles.title}>Hatırlatmalar</Text>
      <Text style={styles.body}>Bildirim kurulmaz ve saat seçilmez.</Text>
      <Choice label="Günlük içerik hatırlatması" body="Tasarım örneği: sabah." onChange={props.onDaily} value={props.daily} />
      <Choice label="Haftalık gelişim özeti" body="Haftada bir." onChange={props.onWeekly} value={props.weekly} />
      <Choice label="Manevi içerik hatırlatması" body="İsteğe bağlı." onChange={props.onSpirit} value={props.spirit} />
      <Choice label="Kişisel hatırlatmalar" body="Özel günler ve notlar." onChange={props.onPersonal} value={props.personal} />
    </View>
  );
}

function DoneStep({ onHome }: { onHome: () => void }) {
  return (
    <View>
      <View style={styles.plant}>
        <View style={styles.stem} />
        <View style={styles.sprout} />
      </View>
      <Text style={styles.title}>Kurulum tamam</Text>
      <Text style={styles.body}>
        Tercihler saklanmadı. Ana sayfada gebelik haftası, tarih eklenene kadar boş kalır.
      </Text>
      <ActionButton emphasis="primary" label="Ana sayfaya git" onPress={onHome} />
      <ActionButton label="Daha sonra" onPress={onHome} />
    </View>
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
  title: {
    color: colors.textPrimary,
    fontSize: typography.title,
    fontWeight: '600',
    lineHeight: typography.titleLine,
    marginTop: spacing.md,
  },
  body: {
    color: colors.textSecondary,
    fontSize: typography.body,
    lineHeight: typography.bodyLine,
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
